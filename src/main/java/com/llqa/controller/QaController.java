package com.llqa.controller;

import com.llqa.model.ExcelImportData;
import com.llqa.model.LinguisticLandscape;
import com.llqa.service.LinguisticLandscapeService;
import com.llqa.service.LlmService;
import com.llqa.service.TranslationService;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFDrawing;
import org.apache.poi.xssf.usermodel.XSSFPicture;
import org.apache.poi.xssf.usermodel.XSSFShape;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@CrossOrigin
public class QaController {

    private static final Logger log = LoggerFactory.getLogger(QaController.class);

    private final LinguisticLandscapeService service;
    private final LlmService llmService;
    private final TranslationService translationService;

    @Value("${lingvis.upload-dir:./uploads}")
    private String uploadDir;

    public QaController(LinguisticLandscapeService service, LlmService llmService, TranslationService translationService) {
        this.service = service;
        this.llmService = llmService;
        this.translationService = translationService;
        log.info("[控制器] QaController 初始化完成，检索与导入接口已就绪");
    }

    @PostMapping("/qa")
    public ResponseEntity<List<LinguisticLandscape>> qa(@RequestBody Map<String, String> body) {
        log.info("[控制器] 收到前端检索请求，body={}", body);
        String question = body != null ? body.get("question") : null;
        String lang = body != null ? body.get("lang") : null;
        if (question != null && !question.isBlank()) {
            log.info("[控制器] 检索关键词: [{}]", question);
        } else {
            log.info("[控制器] 检索关键词为空，将返回全部资源");
        }
        List<LinguisticLandscape> list = service.queryByNaturalLanguage(question);
        if ("en".equalsIgnoreCase(lang) && !list.isEmpty()) {
            translationService.applyEnglishToLandscapeList(list);
        }
        log.info("[控制器] 检索完成，返回条数: {}，lang={}", list.size(), lang);
        return ResponseEntity.ok(list);
    }

    @PostMapping("/qa/ids")
    public ResponseEntity<List<Long>> qaIds(@RequestBody Map<String, String> body) {
        log.info("[控制器] 收到 ID 检索请求，body={}", body);
        String question = body != null ? body.get("question") : null;
        List<Long> ids = service.queryIdsByNaturalLanguage(question);
        log.info("[控制器] ID 检索完成，返回 ID 数量: {}", ids.size());
        return ResponseEntity.ok(ids);
    }

    @GetMapping("/list")
    public ResponseEntity<List<LinguisticLandscape>> list() {
        log.info("[控制器] 收到 list 请求，返回全部数据");
        return ResponseEntity.ok(service.listAll());
    }

    /** 点击卡片时：根据条目元数据生成详细介绍。lang=en 时生成英文。 */
    @PostMapping("/card/detail")
    public ResponseEntity<Map<String, String>> cardDetail(@RequestBody Map<String, Object> body) {
        LinguisticLandscape item = null;
        if (body != null) {
            Object it = body.get("item");
            if (it instanceof Map) {
                item = mapToLandscape((Map<?, ?>) it);
            }
        }
        String lang = (body != null && body.get("lang") instanceof String) ? (String) body.get("lang") : "zh";
        log.info("[控制器] 收到卡片详情请求, id={}, lang={}", item != null ? item.getId() : null, lang);
        Map<String, String> result = new HashMap<>();
        try {
            String detail = llmService.generateDetailIntroduction(item, lang);
            result.put("detail", detail);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("[控制器] 生成卡片详情失败: {}", e.getMessage(), e);
            result.put("detail", "en".equalsIgnoreCase(lang) ? "Error generating introduction." : "生成介绍时出错，请稍后重试。");
            return ResponseEntity.status(500).body(result);
        }
    }

    private LinguisticLandscape mapToLandscape(Map<?, ?> m) {
        LinguisticLandscape L = new LinguisticLandscape();
        if (m.get("id") instanceof Number) L.setId(((Number) m.get("id")).longValue());
        if (m.get("imagePath") != null) L.setImagePath(String.valueOf(m.get("imagePath")));
        if (m.get("content") != null) L.setContent(String.valueOf(m.get("content")));
        if (m.get("placementLocation") != null) L.setPlacementLocation(String.valueOf(m.get("placementLocation")));
        if (m.get("languageSymbolType") != null) L.setLanguageSymbolType(String.valueOf(m.get("languageSymbolType")));
        if (m.get("languageSymbolCombination") != null) L.setLanguageSymbolCombination(String.valueOf(m.get("languageSymbolCombination")));
        if (m.get("functionDesc") != null) L.setFunctionDesc(String.valueOf(m.get("functionDesc")));
        if (m.get("carving") != null) L.setCarving(String.valueOf(m.get("carving")));
        if (m.get("traditionalChinese") != null) L.setTraditionalChinese(String.valueOf(m.get("traditionalChinese")));
        if (m.get("font") != null) L.setFont(String.valueOf(m.get("font")));
        if (m.get("readingOrder") != null) L.setReadingOrder(String.valueOf(m.get("readingOrder")));
        if (m.get("cultureType") != null) L.setCultureType(String.valueOf(m.get("cultureType")));
        return L;
    }

    /** 调试用：确认应用连接的库里 linguistic_landscape 表是否有数据 */
    @GetMapping("/debug/count")
    public ResponseEntity<Map<String, Object>> debugCount() {
        Map<String, Object> body = new HashMap<>();
        try {
            int n = service.getMainTableCount();
            body.put("mainTableCount", n);
            body.put("message", n >= 0 ? "主表 linguistic_landscape 当前条数: " + n : "查询主表条数失败，请查看日志");
        } catch (Exception e) {
            body.put("mainTableCount", -1);
            body.put("message", "异常: " + e.getMessage());
            log.error("[控制器] debug/count 异常", e);
        }
        return ResponseEntity.ok(body);
    }

    @PostMapping("/import")
    public ResponseEntity<Map<String, Object>> importData(@RequestParam("file") MultipartFile file) {
        log.info("[控制器] 收到导入请求，文件名: {}", file.getOriginalFilename());
        Map<String, Object> result = new HashMap<>();
        if (file.isEmpty()) {
            log.warn("[控制器] 导入失败：上传文件为空");
            result.put("success", false);
            result.put("message", "文件为空");
            return ResponseEntity.badRequest().body(result);
        }
        String fn = file.getOriginalFilename();
        if (fn == null) fn = "";
        int imported = 0;
        try {
            String lower = fn.toLowerCase();
            if (lower.endsWith(".csv")) {
                log.info("[控制器] 按 CSV 解析并导入主表");
                imported = importCsv(file);
            } else if (lower.endsWith(".xlsx") || lower.endsWith(".xls")) {
                log.info("[控制器] 按 Excel 解析并导入 Excel 表");
                imported = importExcel(file);
            } else {
                log.warn("[控制器] 导入失败：不支持的文件类型");
                result.put("success", false);
                result.put("message", "仅支持 CSV、Excel(.xlsx/.xls) 文件。Excel 表头需含：图片名称、内容、置放、语符组合功能、字刻、是否存在字体、文字阅读是否有道教文化/红色文化");
                return ResponseEntity.badRequest().body(result);
            }
            result.put("success", true);
            result.put("imported", imported);
            log.info("[控制器] 导入成功，共 {} 条", imported);
        } catch (Exception e) {
            log.error("[控制器] 导入过程异常，便于排查: {}", e.getMessage(), e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
        return ResponseEntity.ok(result);
    }

    private int importCsv(MultipartFile file) throws Exception {
        List<String> headers = new ArrayList<>();
        int count = 0;
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String first = br.readLine();
            if (first != null) {
                headers.addAll(parseCsvLine(first));
            }
            String line;
            while ((line = br.readLine()) != null) {
                List<String> vals = parseCsvLine(line);
                if (vals.isEmpty()) continue;
                LinguisticLandscape r = mapToRecord(headers, vals);
                if (r.getImagePath() != null && !r.getImagePath().isBlank()) {
                    service.add(r);
                    count++;
                }
            }
        }
        return count;
    }

    private int importExcel(MultipartFile file) throws Exception {
        int count = 0;
        DataFormatter formatter = new DataFormatter();
        // 直接使用输入流，避免 readAllBytes() 导致大文件 OOM
        try (Workbook workbook = WorkbookFactory.create(file.getInputStream())) {
            Map<String, String> rowImagePaths = new HashMap<>();
            if (workbook instanceof XSSFWorkbook) {
                rowImagePaths = extractExcelImages((XSSFWorkbook) workbook);
            }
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
                    ExcelImportData r = mapToExcelRecord(headers, vals);
                    String rowKey = s + "_" + i;
                    if (rowImagePaths.containsKey(rowKey)) {
                        r.setImagePath(rowImagePaths.get(rowKey));
                    }
                    if (r.getImageName() != null && !r.getImageName().isBlank()) {
                        service.addExcelRecord(r);
                        count++;
                    } else if (rowImagePaths.containsKey(rowKey)) {
                        r.setImageName("sheet" + s + "_row" + i);
                        service.addExcelRecord(r);
                        count++;
                    }
                }
            }
        }
        return count;
    }

    /**
     * 从 .xlsx 各 sheet 的绘图层提取内嵌图片，按“sheet 下标_行号”保存到 uploads/excel_import/，返回 rowKey -> /uploads/excel_import/xxx 的映射。
     * 图片与数据行按锚点行号一一对应（如 D:\\归档\\分析结果.xlsx 中“图片名称”列的图）。
     */
    private Map<String, String> extractExcelImages(XSSFWorkbook workbook) {
        Map<String, String> rowImagePaths = new HashMap<>();
        Path base = Paths.get(uploadDir).toAbsolutePath().normalize();
        Path excelImportDir = base.resolve("excel_import");
        try {
            Files.createDirectories(excelImportDir);
        } catch (Exception e) {
            log.warn("[控制器] 创建 Excel 图片目录失败: {}", e.getMessage());
            return rowImagePaths;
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
                String ext = pictureFileExtension(pd.getPictureType());
                String fileName = "sheet" + s + "_row" + row + "_" + picIndex + ext;
                Path filePath = excelImportDir.resolve(fileName);
                try {
                    Files.write(filePath, pd.getData());
                    String webPath = "/uploads/excel_import/" + fileName;
                    rowImagePaths.put(s + "_" + row, webPath);
                    picIndex++;
                } catch (Exception e) {
                    log.warn("[控制器] 写入 Excel 图片失败 {}: {}", fileName, e.getMessage());
                }
            }
        }
        log.info("[控制器] 从 Excel 提取内嵌图片 {} 张，保存至 {}", rowImagePaths.size(), excelImportDir);
        return rowImagePaths;
    }

    private static String pictureFileExtension(int pictureType) {
        switch (pictureType) {
            case Workbook.PICTURE_TYPE_PNG: return ".png";
            case Workbook.PICTURE_TYPE_JPEG: return ".jpg";
            case Workbook.PICTURE_TYPE_DIB: return ".bmp";
            case Workbook.PICTURE_TYPE_EMF: return ".emf";
            case Workbook.PICTURE_TYPE_WMF: return ".wmf";
            default: return ".png";
        }
    }

    private ExcelImportData mapToExcelRecord(List<String> headers, List<String> vals) {
        ExcelImportData r = new ExcelImportData();
        for (int i = 0; i < headers.size() && i < vals.size(); i++) {
            String h = headers.get(i).trim();
            String v = vals.get(i);
            if (v == null) v = "";
            if (h.contains("图片名称") || h.contains("图片") || h.contains("文件名") || "名称".equals(h) || h.equalsIgnoreCase("image_name") || h.equalsIgnoreCase("image_path")) {
                r.setImageName(v);
                r.setImagePath(v.startsWith("/") || v.contains("\\") ? v : "/uploads/" + v);
            } else if (h.contains("内容")) {
                r.setContent(v);
            } else if (h.contains("置放")) {
                r.setPlacement(v);
            } else if (h.contains("语符组合功能")) {
                r.setSymbolCombinationFunction(v);
            } else if (h.contains("字刻")) {
                r.setEngravingDetail(v);
            } else if (h.contains("是否存在字体")) {
                r.setHasFont(parseBoolean(v));
            } else if (h.contains("道教文化") && !h.contains("红色")) {
                r.setContainsTaoistCulture(parseBoolean(v));
            } else if (h.contains("红色文化")) {
                r.setContainsRedCulture(parseBoolean(v));
            } else if (h.contains("道教") && h.contains("红色")) {
                r.setContainsTaoistCulture(v.contains("道教"));
                r.setContainsRedCulture(v.contains("红色"));
            } else if (r.getImageName() == null && i == 0 && !v.isBlank() && !v.matches("^\\d+$")) {
                // 若无标准图片列，用第一列作为图片名称（排除纯数字如序号）
                r.setImageName(v);
                r.setImagePath(v.startsWith("/") || v.contains("\\") ? v : "/uploads/" + v);
            }
        }
        return r;
    }

    private static Boolean parseBoolean(String v) {
        if (v == null) return null;
        String s = v.trim();
        if (s.isEmpty()) return null;
        return "是".equals(s) || "true".equalsIgnoreCase(s) || "1".equals(s) || "yes".equalsIgnoreCase(s);
    }

    private List<String> parseCsvLine(String line) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean inQuote = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                inQuote = !inQuote;
            } else if (c == ',' && !inQuote) {
                out.add(cur.toString().trim());
                cur = new StringBuilder();
            } else {
                cur.append(c);
            }
        }
        out.add(cur.toString().trim());
        return out;
    }

    private LinguisticLandscape mapToRecord(List<String> headers, List<String> vals) {
        LinguisticLandscape r = new LinguisticLandscape();
        for (int i = 0; i < headers.size() && i < vals.size(); i++) {
            String h = headers.get(i).toLowerCase().replace(" ", "_");
            String v = vals.get(i);
            if (v == null) v = "";
            switch (h) {
                case "image_path" -> r.setImagePath(v);
                case "language_landscape" -> r.setLanguageLandscape(v);
                case "content" -> r.setContent(v);
                case "placement_location" -> r.setPlacementLocation(v);
                case "language_symbol_type" -> r.setLanguageSymbolType(v);
                case "language_symbol_combination" -> r.setLanguageSymbolCombination(v);
                case "function_desc" -> r.setFunctionDesc(v);
                case "carving" -> r.setCarving(v);
                case "traditional_chinese" -> r.setTraditionalChinese(v);
                case "font" -> r.setFont(v);
                case "reading_order" -> r.setReadingOrder(v);
                case "culture_type" -> r.setCultureType(v);
                default -> {}
            }
        }
        return r;
    }
}
