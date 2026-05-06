package com.llqa.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.llqa.service.TranslationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.InputStream;
import java.util.*;

@RestController
@RequestMapping("/api")
@CrossOrigin
public class CultureController {

    private static final Logger log = LoggerFactory.getLogger(CultureController.class);
    private final TranslationService translationService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public CultureController(TranslationService translationService) {
        this.translationService = translationService;
    }

    /** 文化数据接口，支持 lang=en 时返回英文翻译的标题、简介及卡片文案 */
    @GetMapping("/culture/data")
    public ResponseEntity<?> cultureData(@RequestParam(value = "lang", defaultValue = "zh") String lang) {
        try {
            ClassPathResource res = new ClassPathResource("static/culture/data.json");
            if (!res.exists()) {
                log.warn("[文化API] data.json 不存在");
                return ResponseEntity.status(404).body(Map.of("message", "文化数据文件不存在"));
            }
            JsonNode root;
            try (InputStream is = res.getInputStream()) {
                root = objectMapper.readTree(is);
            }
            JsonNode sections = root.path("sections");
            if (!sections.isArray()) {
                return ResponseEntity.ok(root);
            }
            if ("en".equalsIgnoreCase(lang)) {
                JsonNode translated = translateCultureData(sections);
                return ResponseEntity.ok(Map.of("sections", translated));
            }
            return ResponseEntity.ok(root);
        } catch (Exception e) {
            log.error("[文化API] 加载或翻译失败: {}", e.getMessage(), e);
            return ResponseEntity.status(500).body(Map.of("message", "加载失败: " + e.getMessage()));
        }
    }

    private JsonNode translateCultureData(JsonNode sections) throws Exception {
        List<Map<String, Object>> out = new ArrayList<>();
        for (JsonNode sec : sections) {
            Map<String, Object> secMap = new LinkedHashMap<>();
            secMap.put("id", sec.path("id").asText());
            String title = sec.path("title").asText("");
            String intro = sec.path("intro").asText("");
            secMap.put("title", translationService.translateToEnglish(title));
            secMap.put("intro", translationService.translateToEnglish(intro));

            List<Map<String, Object>> items = new ArrayList<>();
            JsonNode arr = sec.path("items");
            List<String> texts = new ArrayList<>();
            for (JsonNode it : arr) {
                texts.add(it.path("text").asText(""));
            }
            List<String> trTexts = translationService.translateBatchToEnglish(texts);
            for (int i = 0; i < arr.size(); i++) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("image", arr.get(i).path("image").asText(""));
                item.put("text", trTexts != null && i < trTexts.size() ? trTexts.get(i) : arr.get(i).path("text").asText(""));
                items.add(item);
            }
            secMap.put("items", items);
            out.add(secMap);
        }
        return objectMapper.valueToTree(out);
    }
}
