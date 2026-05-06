package com.llqa;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.*;

import java.io.FileInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;

/**
 * 一次性将三个 Excel 导出为前端静态资源：JSON + 图片。
 * 输出目录：src/main/resources/static/culture/
 * 运行示例（在项目根目录）：
 *   mvn compile exec:java -Dexec.mainClass="com.llqa.ExportCultureToStatic" -Dexec.jvmArgs="-Xmx512m"
 */
public class ExportCultureToStatic {

    private static final String OUT_BASE = "src/main/resources/static/culture";

    private static final class SectionConfig {
        final String id;
        final String excelPath;
        final String title;
        final String intro;

        SectionConfig(String id, String excelPath, String title, String intro) {
            this.id = id;
            this.excelPath = excelPath;
            this.title = title;
            this.intro = intro;
        }
    }

    private static final List<SectionConfig> SECTIONS = Arrays.asList(
        new SectionConfig("stele",
            "D:\\微信数据\\xwechat_files\\wxid_5x5ms067ybnu12_a322\\msg\\file\\2026-03\\书镌文化(1).xlsx",
            "武当碑铭 · 石上文化",
            "武当山众多古碑、匾额，皆以笔墨为魂、刀凿为工，既存历代名家书法之神韵，又显传统雕刻技艺之精湛，是武当山历史文脉与艺术价值的重要载体。"),
        new SectionConfig("daoism",
            "D:\\微信数据\\xwechat_files\\wxid_5x5ms067ybnu12_a322\\msg\\file\\2026-03\\道家文化_分析结果.xlsx",
            "道韵武当 · 仙山文脉",
            "武当山，以仙山为境、道脉为根。秉承道法自然、天人合一的思想，是中华道教圣地，尽显道家玄韵与东方智慧。"),
        new SectionConfig("red",
            "D:\\微信数据\\xwechat_files\\wxid_5x5ms067ybnu12_a322\\msg\\file\\2026-03\\副本红色文化.xlsx",
            "红色武当 · 初心印记",
            "武当山，以革命旧址为基、红色故事为脉，存有鄂西北根据地的斗争史迹，传承红军军民同心的奋斗精神，是红色基因与山水胜景相融的红色教育重要阵地。")
    );

    public static void main(String[] args) {
        Path base = Paths.get(OUT_BASE).toAbsolutePath().normalize();
        System.out.println("[文化导出] 输出目录: " + base);
        try {
            Files.createDirectories(base);
            List<Map<String, Object>> sectionsOut = new ArrayList<>();
            for (SectionConfig sec : SECTIONS) {
                Path excelPath = Paths.get(sec.excelPath);
                if (!Files.isRegularFile(excelPath)) {
                    System.err.println("[文化导出] 跳过（文件不存在）: " + sec.excelPath);
                    sectionsOut.add(sectionFallback(sec));
                    continue;
                }
                Map<String, Object> section = exportOne(sec, base);
                sectionsOut.add(section);
            }
            Path jsonPath = base.resolve("data.json");
            String json = simpleJson(sectionsOut);
            Files.write(jsonPath, json.getBytes(StandardCharsets.UTF_8));
            System.out.println("[文化导出] 已写入 " + jsonPath);
        } catch (Throwable e) {
            e.printStackTrace();
            System.exit(1);
        }
    }

    private static Map<String, Object> sectionFallback(SectionConfig sec) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", sec.id);
        m.put("title", sec.title);
        m.put("intro", sec.intro);
        m.put("items", Collections.emptyList());
        return m;
    }

    private static Map<String, Object> exportOne(SectionConfig sec, Path base) throws Exception {
        Path sectionDir = base.resolve(sec.id);
        Files.createDirectories(sectionDir);
        List<Map<String, String>> items = new ArrayList<>();
        DataFormatter formatter = new DataFormatter();

        try (FileInputStream fis = new FileInputStream(sec.excelPath);
             Workbook workbook = WorkbookFactory.create(fis)) {
            if (!(workbook instanceof XSSFWorkbook)) {
                System.err.println("[文化导出] 仅支持 .xlsx: " + sec.excelPath);
                return sectionFallback(sec);
            }
            XSSFWorkbook xwb = (XSSFWorkbook) workbook;
            Sheet sh = xwb.getSheetAt(0);
            if (sh == null) {
                return sectionFallback(sec);
            }
            Row headerRow = sh.getRow(0);
            int cols = headerRow != null ? headerRow.getLastCellNum() : 0;
            int lastRow = sh.getLastRowNum();

            Map<Integer, byte[]> rowToImage = new LinkedHashMap<>();
            Map<Integer, String> rowToExt = new LinkedHashMap<>();
            int numSheets = xwb.getNumberOfSheets();
            for (int s = 0; s < numSheets; s++) {
                XSSFSheet xsheet = xwb.getSheetAt(s);
                if (xsheet == null) continue;
                XSSFDrawing drawing = xsheet.getDrawingPatriarch();
                if (drawing == null) continue;
                for (XSSFShape shape : drawing.getShapes()) {
                    if (!(shape instanceof XSSFPicture)) continue;
                    XSSFPicture pic = (XSSFPicture) shape;
                    ClientAnchor anchor = pic.getClientAnchor();
                    int row = anchor.getRow1();
                    if (rowToImage.containsKey(row)) continue;
                    PictureData pd = pic.getPictureData();
                    if (pd == null) continue;
                    rowToImage.put(row, pd.getData());
                    rowToExt.put(row, pictureExt(pd.getPictureType()));
                }
            }
            int imgSeq = 0;
            for (int r = 1; r <= lastRow; r++) {
                Row row = sh.getRow(r);
                StringBuilder text = new StringBuilder();
                if (row != null) {
                    for (int c = 0; c < cols; c++) {
                        Cell cell = row.getCell(c);
                        String v = cell != null ? formatter.formatCellValue(cell).trim() : "";
                        if (!v.isEmpty()) {
                            if (text.length() > 0) text.append(" ");
                            text.append(v);
                        }
                    }
                }
                byte[] imgBytes = rowToImage.get(r);
                String ext = rowToExt.getOrDefault(r, ".png");
                Map<String, String> item = new LinkedHashMap<>();
                if (imgBytes != null && imgBytes.length > 0) {
                    imgSeq++;
                    Path imgPath = sectionDir.resolve(imgSeq + ext);
                    Files.write(imgPath, imgBytes);
                    item.put("image", "culture/" + sec.id + "/" + imgSeq + ext);
                } else {
                    item.put("image", "");
                }
                item.put("text", text.toString());
                items.add(item);
            }
        }
        System.out.println("[文化导出] " + sec.id + " 导出 " + items.size() + " 条");
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("id", sec.id);
        out.put("title", sec.title);
        out.put("intro", sec.intro);
        out.put("items", items);
        return out;
    }

    private static String simpleJson(List<Map<String, Object>> sections) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\"sections\":[");
        for (int i = 0; i < sections.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(sectionToJson(sections.get(i)));
        }
        sb.append("]}");
        return sb.toString();
    }

    @SuppressWarnings("unchecked")
    private static String sectionToJson(Map<String, Object> section) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\"id\":\"").append(escape(section.get("id").toString()));
        sb.append("\",\"title\":\"").append(escape(section.get("title").toString()));
        sb.append("\",\"intro\":\"").append(escape(section.get("intro").toString()));
        sb.append("\",\"items\":[");
        List<Map<String, String>> items = (List<Map<String, String>>) section.get("items");
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) sb.append(",");
            Map<String, String> it = items.get(i);
            sb.append("{\"image\":\"").append(escape(it.getOrDefault("image", "")));
            sb.append("\",\"text\":\"").append(escape(it.getOrDefault("text", "")));
            sb.append("\"}");
        }
        sb.append("]}");
        return sb.toString();
    }

    private static String pictureExt(int pictureType) {
        switch (pictureType) {
            case Workbook.PICTURE_TYPE_JPEG: return ".jpg";
            case Workbook.PICTURE_TYPE_PNG: return ".png";
            case Workbook.PICTURE_TYPE_DIB: return ".bmp";
            default: return ".png";
        }
    }

    private static String escape(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r");
    }
}
