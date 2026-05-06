package com.llqa;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.*;

import java.io.FileInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.*;
import java.util.*;

/**
 * 从本地路径导入 Excel 到 excel_import_data 表，并提取内嵌图片到 uploads/excel_import/。
 * 大文件易 OOM，请加大 JVM 堆再运行，例如：
 *   mvn compile exec:java -Dexec.mainClass="com.llqa.ExcelImportFromFile" -Dexec.args="D:\归档\分析结果.xlsx" -Dexec.jvmArgs="-Xmx2g"
 * 或：
 *   java -Xmx2g -cp "target/classes;%USERPROFILE%\.m2\repository\..." com.llqa.ExcelImportFromFile "D:\归档\分析结果.xlsx"
 */
public class ExcelImportFromFile {

    private static final String JDBC_URL = "jdbc:mysql://localhost:3306/linguistic_landscape?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true";
    private static final String JDBC_USER = "root";
    private static final String JDBC_PASSWORD = "123";
    private static final String UPLOAD_DIR = "./uploads";
    private static final String INSERT_SQL = "INSERT INTO excel_import_data (image_name, content, placement, symbol_combination_function, engraving_detail, has_font, contains_taoist_culture, contains_red_culture, image_path) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";

    public static void main(String[] args) {
        String filePath = (args != null && args.length > 0 && args[0] != null && !args[0].isBlank())
                ? args[0].trim()
                : "D:\\归档\\分析结果.xlsx";
        System.out.println("[本地导入] 文件: " + filePath);
        Path path = Paths.get(filePath);
        if (!Files.isRegularFile(path)) {
            System.err.println("[本地导入] 文件不存在或不可读: " + filePath);
            System.exit(1);
        }
        int imported = 0;
        try {
            imported = runImport(path);
            System.out.println("[本地导入] 完成，共导入 " + imported + " 条");
        } catch (Throwable e) {
            System.err.println("[本地导入] 失败: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }

    private static int runImport(Path filePath) throws Exception {
        Map<String, String> rowImagePaths = new HashMap<>();
        try (FileInputStream fis = new FileInputStream(filePath.toFile());
             Workbook workbook = WorkbookFactory.create(fis)) {
            if (workbook instanceof XSSFWorkbook) {
                rowImagePaths = extractImages((XSSFWorkbook) workbook);
                System.out.println("[本地导入] 已提取 " + rowImagePaths.size() + " 张内嵌图片");
            }
            DataFormatter formatter = new DataFormatter();
            int count = 0;
            try (Connection conn = DriverManager.getConnection(JDBC_URL, JDBC_USER, JDBC_PASSWORD)) {
                for (int s = 0; s < workbook.getNumberOfSheets(); s++) {
                    Sheet sheet = workbook.getSheetAt(s);
                    if (sheet == null) continue;
                    Row headerRow = sheet.getRow(0);
                    if (headerRow == null) continue;
                    List<String> headers = new ArrayList<>();
                    for (Cell cell : headerRow) {
                        String v = formatter.formatCellValue(cell);
                        headers.add(v != null ? v : "");
                    }
                    if (headers.isEmpty()) continue;
                    for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                        Row row = sheet.getRow(i);
                        if (row == null) continue;
                        List<String> vals = new ArrayList<>();
                        for (int j = 0; j < headers.size(); j++) {
                            Cell cell = row.getCell(j);
                            vals.add(cell != null ? formatter.formatCellValue(cell) : "");
                        }
                        while (vals.size() < headers.size()) vals.add("");
                        RowData rd = mapToRowData(headers, vals);
                        String rowKey = s + "_" + i;
                        if (rowImagePaths.containsKey(rowKey)) {
                            rd.imagePath = rowImagePaths.get(rowKey);
                        }
                        if (rd.imageName == null && rowImagePaths.containsKey(rowKey)) {
                            rd.imageName = "sheet" + s + "_row" + i;
                        }
                        if (rd.imageName == null || rd.imageName.isBlank()) continue;
                        try (PreparedStatement ps = conn.prepareStatement(INSERT_SQL)) {
                            ps.setString(1, rd.imageName);
                            ps.setString(2, rd.content);
                            ps.setString(3, rd.placement);
                            ps.setString(4, rd.symbolCombinationFunction);
                            ps.setString(5, rd.engravingDetail);
                            ps.setObject(6, rd.hasFont);
                            ps.setObject(7, rd.containsTaoistCulture);
                            ps.setObject(8, rd.containsRedCulture);
                            ps.setString(9, rd.imagePath);
                            ps.executeUpdate();
                            count++;
                        }
                    }
                }
                return count;
            }
        }
    }

    private static Map<String, String> extractImages(XSSFWorkbook workbook) {
        Map<String, String> out = new HashMap<>();
        Path base = Paths.get(UPLOAD_DIR).toAbsolutePath().normalize();
        Path dir = base.resolve("excel_import");
        try {
            Files.createDirectories(dir);
        } catch (Exception e) {
            System.err.println("[本地导入] 创建图片目录失败: " + e.getMessage());
            return out;
        }
        for (int s = 0; s < workbook.getNumberOfSheets(); s++) {
            XSSFSheet sheet = workbook.getSheetAt(s);
            if (sheet == null) continue;
            XSSFDrawing drawing = sheet.getDrawingPatriarch();
            if (drawing == null) continue;
            int picIndex = 0;
            for (XSSFShape shape : drawing.getShapes()) {
                if (!(shape instanceof XSSFPicture)) continue;
                XSSFPicture picture = (XSSFPicture) shape;
                ClientAnchor anchor = picture.getClientAnchor();
                int row = anchor.getRow1();
                PictureData pd = picture.getPictureData();
                if (pd == null) continue;
                String ext = ext(pd.getPictureType());
                String fileName = "sheet" + s + "_row" + row + "_" + picIndex + ext;
                try {
                    Files.write(dir.resolve(fileName), pd.getData());
                    out.put(s + "_" + row, "/uploads/excel_import/" + fileName);
                    picIndex++;
                } catch (Exception e) {
                    System.err.println("[本地导入] 写图片失败 " + fileName + ": " + e.getMessage());
                }
            }
        }
        return out;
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

    private static class RowData {
        String imageName, content, placement, symbolCombinationFunction, engravingDetail, imagePath;
        Boolean hasFont, containsTaoistCulture, containsRedCulture;
    }

    private static RowData mapToRowData(List<String> headers, List<String> vals) {
        RowData r = new RowData();
        for (int i = 0; i < headers.size() && i < vals.size(); i++) {
            String h = headers.get(i).trim();
            String v = vals.get(i);
            if (v == null) v = "";
            if (h.contains("图片名称") || h.contains("图片") || h.contains("文件名") || "名称".equals(h) || h.equalsIgnoreCase("image_name") || h.equalsIgnoreCase("image_path")) {
                r.imageName = v;
                r.imagePath = (v.startsWith("/") || v.contains("\\")) ? v : "/uploads/" + v;
            } else if (h.contains("内容")) r.content = v;
            else if (h.contains("置放")) r.placement = v;
            else if (h.contains("语符组合功能")) r.symbolCombinationFunction = v;
            else if (h.contains("字刻")) r.engravingDetail = v;
            else if (h.contains("是否存在字体")) r.hasFont = parseBool(v);
            else if (h.contains("道教文化") && !h.contains("红色")) r.containsTaoistCulture = parseBool(v);
            else if (h.contains("红色文化")) r.containsRedCulture = parseBool(v);
            else if (h.contains("道教") && h.contains("红色")) {
                r.containsTaoistCulture = v.contains("道教");
                r.containsRedCulture = v.contains("红色");
            } else if (r.imageName == null && i == 0 && !v.isBlank() && !v.matches("^\\d+$")) {
                r.imageName = v;
                r.imagePath = (v.startsWith("/") || v.contains("\\")) ? v : "/uploads/" + v;
            }
        }
        return r;
    }

    private static Boolean parseBool(String v) {
        if (v == null) return null;
        String s = v.trim();
        if (s.isEmpty()) return null;
        return "是".equals(s) || "true".equalsIgnoreCase(s) || "1".equals(s) || "yes".equalsIgnoreCase(s);
    }
}
