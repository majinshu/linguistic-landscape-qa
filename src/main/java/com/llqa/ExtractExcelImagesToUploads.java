package com.llqa;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.*;

import java.io.FileInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;

/**
 * 从 Excel「图片名称」列提取内嵌图片，按行顺序保存为 uploads/row_1.png, row_2.png, ... 使 /uploads/row_N 路径生效。
 * 运行：mvn compile exec:java -Dexec.mainClass="com.llqa.ExtractExcelImagesToUploads" -Dexec.args="D:\归档\分析结果.xlsx" -Dexec.jvmArgs="-Xmx1g"
 */
public class ExtractExcelImagesToUploads {

    private static final String UPLOAD_DIR = "uploads";

    public static void main(String[] args) {
        String excelPath = (args != null && args.length > 0 && args[0] != null && !args[0].isBlank())
                ? args[0].trim()
                : "D:\\归档\\分析结果.xlsx";
        System.out.println("[提取图片] Excel: " + excelPath);
        Path path = Paths.get(excelPath);
        if (!Files.isRegularFile(path)) {
            System.err.println("[提取图片] 文件不存在: " + excelPath);
            System.exit(1);
        }
        try {
            int count = extract(excelPath);
            System.out.println("[提取图片] 完成，共保存 " + count + " 张到 " + UPLOAD_DIR + "/");
        } catch (Throwable e) {
            System.err.println("[提取图片] 失败: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }

    /** 只存 (sheet, row)，用于排序得到输出顺序，避免先存全部图片字节导致 OOM */
    static class SheetRow {
        int sheetIndex, row;
        SheetRow(int s, int r) { sheetIndex = s; row = r; }
    }

    private static int extract(String excelPath) throws Exception {
        Path outDir = Paths.get(UPLOAD_DIR).toAbsolutePath().normalize();
        Files.createDirectories(outDir);

        List<SheetRow> order = new ArrayList<>();
        try (FileInputStream fis = new FileInputStream(excelPath);
             Workbook workbook = WorkbookFactory.create(fis)) {
            if (!(workbook instanceof XSSFWorkbook)) {
                System.err.println("[提取图片] 仅支持 .xlsx 格式");
                return 0;
            }
            XSSFWorkbook wb = (XSSFWorkbook) workbook;
            for (int s = 0; s < wb.getNumberOfSheets(); s++) {
                XSSFSheet sheet = wb.getSheetAt(s);
                if (sheet == null) continue;
                XSSFDrawing drawing = sheet.getDrawingPatriarch();
                if (drawing == null) continue;
                for (XSSFShape shape : drawing.getShapes()) {
                    if (!(shape instanceof XSSFPicture)) continue;
                    XSSFPicture picture = (XSSFPicture) shape;
                    ClientAnchor anchor = picture.getClientAnchor();
                    order.add(new SheetRow(s, anchor.getRow1()));
                }
            }
        }
        order.sort(Comparator.comparingInt((SheetRow i) -> i.sheetIndex).thenComparingInt(i -> i.row));

        // (sheet, row) -> 该位置对应的输出序号列表 [row_1, row_2, ...]
        Map<String, Queue<Integer>> outputIndices = new HashMap<>();
        for (int i = 0; i < order.size(); i++) {
            SheetRow sr = order.get(i);
            String key = sr.sheetIndex + "_" + sr.row;
            outputIndices.computeIfAbsent(key, k -> new ArrayDeque<>()).add(i + 1);
        }

        int written = 0;
        try (FileInputStream fis = new FileInputStream(excelPath);
             Workbook workbook = WorkbookFactory.create(fis)) {
            XSSFWorkbook wb = (XSSFWorkbook) workbook;
            for (int s = 0; s < wb.getNumberOfSheets(); s++) {
                XSSFSheet sheet = wb.getSheetAt(s);
                if (sheet == null) continue;
                XSSFDrawing drawing = sheet.getDrawingPatriarch();
                if (drawing == null) continue;
                for (XSSFShape shape : drawing.getShapes()) {
                    if (!(shape instanceof XSSFPicture)) continue;
                    XSSFPicture picture = (XSSFPicture) shape;
                    ClientAnchor anchor = picture.getClientAnchor();
                    String key = s + "_" + anchor.getRow1();
                    Queue<Integer> indices = outputIndices.get(key);
                    if (indices == null || indices.isEmpty()) continue;
                    int outIdx = indices.poll();
                    PictureData pd = picture.getPictureData();
                    if (pd == null) continue;
                    String ext = ext(pd.getPictureType());
                    String fileName = "row_" + outIdx + ext;
                    Files.write(outDir.resolve(fileName), pd.getData());
                    System.out.println("  保存: " + UPLOAD_DIR + "/" + fileName);
                    written++;
                }
            }
        }
        return written;
    }

    private static String ext(int pictureType) {
        switch (pictureType) {
            case Workbook.PICTURE_TYPE_PNG: return ".png";
            case Workbook.PICTURE_TYPE_JPEG: return ".jpg";
            case Workbook.PICTURE_TYPE_DIB: return ".bmp";
            case Workbook.PICTURE_TYPE_EMF: return ".emf";
            case Workbook.PICTURE_TYPE_WMF: return ".wmf";
            default: return ".png";
        }
    }
}
