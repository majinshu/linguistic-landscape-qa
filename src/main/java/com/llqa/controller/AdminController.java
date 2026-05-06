package com.llqa.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.llqa.mapper.excel.ExcelImportDataMapper;
import com.llqa.mapper.primary.LinguisticLandscapeMapper;
import com.llqa.model.ExcelImportData;
import com.llqa.model.LinguisticLandscape;
import com.llqa.service.TranslationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.InputStream;
import java.util.*;

/**
 * 管理接口：预翻译全部资源到 translation_cache，供前端英文模式直接读取。
 */
@RestController
@RequestMapping("/api/admin")
@CrossOrigin
public class AdminController {

    private static final Logger log = LoggerFactory.getLogger(AdminController.class);
    private final TranslationService translationService;
    private final LinguisticLandscapeMapper landscapeMapper;
    private final ExcelImportDataMapper excelMapper;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public AdminController(TranslationService translationService, LinguisticLandscapeMapper landscapeMapper,
                          ExcelImportDataMapper excelMapper) {
        this.translationService = translationService;
        this.landscapeMapper = landscapeMapper;
        this.excelMapper = excelMapper;
    }

    /** 预翻译：收集文化数据 + 检索表全部中文，调用 LLM 翻译并写入 translation_cache */
    @PostMapping("/translate-seed")
    public ResponseEntity<Map<String, Object>> translateSeed() {
        Map<String, Object> result = new HashMap<>();
        Set<String> allTexts = new LinkedHashSet<>();

        // 1. 文化 data.json
        try {
            ClassPathResource res = new ClassPathResource("static/culture/data.json");
            if (res.exists()) {
                try (InputStream is = res.getInputStream()) {
                    JsonNode root = objectMapper.readTree(is);
                    for (JsonNode sec : root.path("sections")) {
                        String title = sec.path("title").asText("").trim();
                        String intro = sec.path("intro").asText("").trim();
                        if (!title.isEmpty()) allTexts.add(title);
                        if (!intro.isEmpty()) allTexts.add(intro);
                        for (JsonNode it : sec.path("items")) {
                            String text = it.path("text").asText("").trim();
                            if (!text.isEmpty() && !text.startsWith("_xlfn.")) allTexts.add(text);
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.warn("[预翻译] 加载 culture data.json 失败: {}", e.getMessage());
        }

        // 2. linguistic_landscape
        try {
            for (LinguisticLandscape L : landscapeMapper.selectAll()) {
                addIfNotBlank(allTexts, L.getContent(), L.getPlacementLocation(), L.getLanguageSymbolType(),
                        L.getLanguageSymbolCombination(), L.getFunctionDesc(), L.getCarving(),
                        L.getTraditionalChinese(), L.getFont(), L.getReadingOrder(), L.getCultureType());
            }
        } catch (Exception e) {
            log.warn("[预翻译] 加载 linguistic_landscape 失败: {}", e.getMessage());
        }

        // 3. excel_import_data
        try {
            for (ExcelImportData e : excelMapper.selectAll()) {
                addIfNotBlank(allTexts, e.getContent(), e.getPlacement(), e.getSymbolCombinationFunction(),
                        e.getEngravingDetail());
            }
        } catch (Exception e) {
            log.warn("[预翻译] 加载 excel_import_data 失败: {}", e.getMessage());
        }

        int translated = 0;
        for (String text : allTexts) {
            try {
                translationService.translateToEnglish(text);
                translated++;
                if (translated % 10 == 0) {
                    log.info("[预翻译] 已处理 {}/{} 条", translated, allTexts.size());
                }
            } catch (Exception e) {
                log.warn("[预翻译] 翻译失败 [{}]: {}", text.substring(0, Math.min(30, text.length())), e.getMessage());
            }
        }

        result.put("success", true);
        result.put("total", allTexts.size());
        result.put("translated", translated);
        result.put("message", "预翻译完成，共 " + allTexts.size() + " 条唯一文本，已写入 translation_cache");
        log.info("[预翻译] 完成，total={}, translated={}", allTexts.size(), translated);
        return ResponseEntity.ok(result);
    }

    private void addIfNotBlank(Set<String> set, String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank() && !v.startsWith("_xlfn.")) {
                set.add(v.trim());
            }
        }
    }
}
