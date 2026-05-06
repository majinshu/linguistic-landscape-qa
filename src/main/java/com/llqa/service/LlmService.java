package com.llqa.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.llqa.dto.QueryConditions;
import com.llqa.model.LinguisticLandscape;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

@Service
public class LlmService {

    private static final Logger log = LoggerFactory.getLogger(LlmService.class);

    @Value("${lingvis.llm.api-url:}")
    private String apiUrl;

    @Value("${lingvis.llm.api-key:}")
    private String apiKey;

    @Value("${lingvis.llm.connect-timeout-ms:20000}")
    private int connectTimeoutMs;

    @Value("${lingvis.llm.read-timeout-ms:60000}")
    private int readTimeoutMs;

    @Value("${lingvis.llm.model:qwen-plus}")
    private String model;

    private final ObjectMapper objectMapper = new ObjectMapper();

    /** 仅用于 ID 检索的条件解析；主检索已改为关键词多字段匹配，不依赖本方法 */
    public QueryConditions parse(String question) {
        log.info("[LLM服务] 开始解析查询（用于ID检索）, question=[{}]", question);
        if (question == null || question.isBlank()) {
            log.info("[LLM服务] 空查询，返回空条件");
            return new QueryConditions();
        }
        if (apiKey != null && !apiKey.isBlank() && apiUrl != null && !apiUrl.isBlank()) {
            try {
                log.info("[LLM服务] 使用 LLM 解析, 模型: {}", model);
                QueryConditions result = parseViaLlm(question);
                log.info("[LLM服务] LLM 解析结果: {}", result);
                return result;
            } catch (Exception e) {
                log.warn("[LLM服务] LLM 解析失败，回退到规则解析: {}", e.getMessage());
            }
        } else {
            log.info("[LLM服务] 未配置 API，使用规则解析");
        }
        QueryConditions result = parseByRules(question);
        log.info("[LLM服务] 规则解析结果: {}", result);
        return result;
    }

    private QueryConditions parseViaLlm(String question) throws Exception {
        String systemPrompt = "你是语言景观检索条件提取助手。从用户问题中提取以下 JSON 字段（只输出有值的，字段名必须一致）："
            + " contentLike（内容关键词）、placementLocation（放置位置）、languageSymbolType（语言符号类型）、"
            + " languageSymbolCombination（语言符号组合）、functionLike（功能关键词）、carving（雕刻/标牌类型）、"
            + " traditionalChinese（繁体/简体）、font（字体）、readingOrderLike（阅读顺序）、cultureType（文化类型）。"
            + " 只返回一个合法 JSON 对象，不要解释、不要 markdown 包裹。示例：{\"cultureType\":\"道教文化\",\"font\":\"书法体\"}";
        String json = """
            {
              "model": "%s",
              "messages": [
                { "role": "system", "content": "%s" },
                { "role": "user", "content": "%s" }
              ],
              "temperature": 0.1,
              "max_tokens": 500
            }
            """.formatted(model, systemPrompt.replace("\"", "\\\""), question.replace("\"", "\\\""));

        log.info("[LLM服务] 发送 LLM 请求, url={}", apiUrl);
        HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofMillis(connectTimeoutMs)).build();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(apiUrl))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                .timeout(Duration.ofMillis(readTimeoutMs))
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();
        HttpResponse<String> resp = client.send(request, HttpResponse.BodyHandlers.ofString());

        if (resp.statusCode() != 200) {
            log.error("[LLM服务] LLM API 错误 status={}, body={}", resp.statusCode(), resp.body());
            throw new RuntimeException("LLM API error: " + resp.statusCode());
        }

        JsonNode root = objectMapper.readTree(resp.body());
        String content = root.path("choices").path(0).path("message").path("content").asText().trim();
        log.info("[LLM服务] LLM 返回内容: {}", content);

        int start = content.indexOf('{');
        int end = content.lastIndexOf('}');
        if (start >= 0 && end > start) {
            content = content.substring(start, end + 1);
        }
        QueryConditions q = objectMapper.readValue(content, QueryConditions.class);
        return q != null ? q : new QueryConditions();
    }

    private QueryConditions parseByRules(String q) {
        log.info("[LLM服务] 规则解析查询: [{}]", q);
        QueryConditions c = new QueryConditions();
        String s = q.trim();

        if (s.contains("道教") || s.contains("道教文化")) c.setCultureType("道教");
        else if (s.contains("佛教")) c.setCultureType("佛教");
        else if (s.contains("儒家")) c.setCultureType("儒家");
        else if (s.contains("红色") || s.contains("红色文化")) c.setCultureType("红色文化");

        if (s.contains("书法") || s.contains("书法体")) c.setFont("书法");
        else if (s.contains("印刷体")) c.setFont("印刷体");

        if (s.contains("繁体")) c.setTraditionalChinese("繁体");
        else if (s.contains("简体")) c.setTraditionalChinese("简体");

        if (s.contains("紫霄殿")) c.setPlacementLocation("紫霄殿");
        else if (s.contains("匾额")) c.setPlacementLocation("匾额");
        else if (s.contains("场景化")) c.setPlacementLocation("场景化放置");

        if (s.contains("汉语") || s.contains("中文")) c.setLanguageSymbolType("汉语");
        else if (s.contains("阿拉伯")) c.setLanguageSymbolType("阿拉伯");

        if (s.contains("单语")) c.setLanguageSymbolCombination("单语");
        else if (s.contains("双语")) c.setLanguageSymbolCombination("双语");

        if (s.contains("木质")) c.setCarving("木质");
        else if (s.contains("独立性标牌")) c.setCarving("独立性标牌");
        else if (s.contains("依附性标牌")) c.setCarving("依附性标牌");

        if (s.contains("旌表") || s.contains("贺颂")) c.setFunctionLike("旌表");
        else if (s.contains("文化展示")) c.setFunctionLike("文化展示");
        else if (s.contains("方位指示")) c.setFunctionLike("方位指示");
        else if (s.contains("警示")) c.setFunctionLike("警示");
        else if (s.contains("名称地标")) c.setFunctionLike("名称地标");

        if (s.contains("从左到右")) c.setReadingOrderLike("从左到右");
        else if (s.contains("从右到左")) c.setReadingOrderLike("从右到左");

        if (c.getCultureType() == null && c.getFont() == null && c.getTraditionalChinese() == null
                && c.getPlacementLocation() == null && c.getLanguageSymbolType() == null
                && c.getLanguageSymbolCombination() == null && c.getCarving() == null
                && c.getFunctionLike() == null && c.getReadingOrderLike() == null && c.getContentLike() == null) {
            c.setContentLike(s);
        }
        return c;
    }

    /** 常见术语中英对照（无 LLM 时使用） */
    private static final java.util.Map<String, String> TERM_EN = java.util.Map.ofEntries(
            java.util.Map.entry("道教文化", "Taoist Culture"), java.util.Map.entry("书镌文化", "Stelae & Inscription Culture"), java.util.Map.entry("书法艺术", "Calligraphy Art"),
            java.util.Map.entry("红色文化", "Red Culture"), java.util.Map.entry("书法体", "Calligraphy"),
            java.util.Map.entry("印刷体", "Print Font"), java.util.Map.entry("是", "Yes"),
            java.util.Map.entry("否", "No"), java.util.Map.entry("未命名", "Untitled"),
            java.util.Map.entry("暂无该条目的详细介绍。", "No introduction available for this item.")
    );

    /**
     * 根据卡片元数据调用大模型生成「武当山语言景观」的详细介绍，供点击卡片时回显。
     * @param lang 语言："zh" 中文，"en" 英文
     */
    public String generateDetailIntroduction(LinguisticLandscape item, String lang) {
        if (item == null) {
            return "en".equalsIgnoreCase(lang) ? "No introduction available for this item." : "暂无该条目的详细介绍。";
        }
        if (apiKey == null || apiKey.isBlank() || apiUrl == null || apiUrl.isBlank()) {
            log.info("[LLM服务] 未配置 API，返回拼接的简要说明");
            return buildFallbackDetail(item, lang);
        }
        try {
            log.info("[LLM服务] 请求大模型生成详细介绍, id={}, lang={}", item.getId(), lang);
            String intro = generateDetailViaLlm(item, lang);
            log.info("[LLM服务] 详细介绍生成完成, 长度={}", intro != null ? intro.length() : 0);
            return intro != null && !intro.isBlank() ? intro.trim() : buildFallbackDetail(item, lang);
        } catch (Exception e) {
            log.warn("[LLM服务] 大模型生成失败，使用兜底说明: {}", e.getMessage());
            return buildFallbackDetail(item, lang);
        }
    }

    /** 兼容旧调用 */
    public String generateDetailIntroduction(LinguisticLandscape item) {
        return generateDetailIntroduction(item, "zh");
    }

    /** 将中文文本翻译为英文，使用 LLM。无 API 时返回原文。 */
    public String translateToEnglish(String text) {
        if (text == null || text.isBlank()) return text;
        String t = TERM_EN.get(text.trim());
        if (t != null) return t;
        if (apiKey == null || apiKey.isBlank() || apiUrl == null || apiUrl.isBlank()) return text;
        try {
            return translateViaLlm(text);
        } catch (Exception e) {
            log.warn("[LLM服务] 翻译失败，返回原文: {}", e.getMessage());
            return text;
        }
    }

    private String translateViaLlm(String text) throws Exception {
        String sys = "You are a translator. Translate the given Chinese text to English. Output ONLY the English translation, no explanation.";
        String json = """
            {
              "model": "%s",
              "messages": [
                { "role": "system", "content": "%s" },
                { "role": "user", "content": "%s" }
              ],
              "temperature": 0,
              "max_tokens": 500
            }
            """.formatted(model, sys.replace("\"", "\\\""), text.replace("\"", "\\\"").replace("\n", " "));

        HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofMillis(connectTimeoutMs)).build();
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(apiUrl))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                .timeout(Duration.ofMillis(readTimeoutMs))
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();
        HttpResponse<String> resp = client.send(req, HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() != 200) throw new RuntimeException("LLM API error: " + resp.statusCode());
        JsonNode root = objectMapper.readTree(resp.body());
        return root.path("choices").path(0).path("message").path("content").asText().trim();
    }

    /** 对检索结果列表应用英文翻译（content、cultureType、font 等可展示字段） */
    public void applyEnglishToLandscapeList(List<LinguisticLandscape> list) {
        if (list == null || list.isEmpty()) return;
        List<String> contents = new ArrayList<>();
        List<String> placements = new ArrayList<>();
        List<String> funcs = new ArrayList<>();
        List<String> carvings = new ArrayList<>();
        List<String> trad = new ArrayList<>();
        List<String> orders = new ArrayList<>();
        List<String> langTypes = new ArrayList<>();
        List<String> langCombs = new ArrayList<>();
        for (LinguisticLandscape item : list) {
            contents.add(item.getContent());
            placements.add(item.getPlacementLocation());
            funcs.add(item.getFunctionDesc());
            carvings.add(item.getCarving());
            trad.add(item.getTraditionalChinese());
            orders.add(item.getReadingOrder());
            langTypes.add(item.getLanguageSymbolType());
            langCombs.add(item.getLanguageSymbolCombination());
        }
        List<String> trContent = translateBatchToEnglish(contents);
        List<String> trPlace = translateBatchToEnglish(placements);
        List<String> trFunc = translateBatchToEnglish(funcs);
        List<String> trCarve = translateBatchToEnglish(carvings);
        List<String> trTrad = translateBatchToEnglish(trad);
        List<String> trOrder = translateBatchToEnglish(orders);
        List<String> trLangType = translateBatchToEnglish(langTypes);
        List<String> trLangComb = translateBatchToEnglish(langCombs);
        for (int i = 0; i < list.size(); i++) {
            LinguisticLandscape item = list.get(i);
            if (trContent.get(i) != null) item.setContent(trContent.get(i));
            if (trPlace.get(i) != null) item.setPlacementLocation(trPlace.get(i));
            if (trFunc.get(i) != null) item.setFunctionDesc(trFunc.get(i));
            if (trCarve.get(i) != null) item.setCarving(trCarve.get(i));
            if (trTrad.get(i) != null) item.setTraditionalChinese(trTrad.get(i));
            if (trOrder.get(i) != null) item.setReadingOrder(trOrder.get(i));
            if (trLangType.get(i) != null) item.setLanguageSymbolType(trLangType.get(i));
            if (trLangComb.get(i) != null) item.setLanguageSymbolCombination(trLangComb.get(i));
            if (item.getFont() != null && !item.getFont().isBlank()) {
                String en = TERM_EN.get(item.getFont().trim());
                if (en != null) item.setFont(en);
            }
            if (item.getCultureType() != null && !item.getCultureType().isBlank()) {
                String en = TERM_EN.get(item.getCultureType().trim());
                if (en != null) item.setCultureType(en);
            }
        }
    }

    /** 批量翻译，减少 API 调用次数 */
    public List<String> translateBatchToEnglish(List<String> texts) {
        if (texts == null || texts.isEmpty()) return texts;
        List<String> out = new ArrayList<>(texts.size());
        for (String t : texts) {
            if (t == null || t.isBlank()) {
                out.add(t);
                continue;
            }
            String en = TERM_EN.get(t.trim());
            out.add(en != null ? en : t);
        }
        if (apiKey == null || apiKey.isBlank() || apiUrl == null || apiUrl.isBlank()) return out;
        List<String> toTranslate = new ArrayList<>();
        List<Integer> indices = new ArrayList<>();
        for (int i = 0; i < out.size(); i++) {
            if (TERM_EN.containsKey(texts.get(i) != null ? texts.get(i).trim() : "")) continue;
            if (texts.get(i) != null && !texts.get(i).isBlank()) {
                toTranslate.add(texts.get(i));
                indices.add(i);
            }
        }
        if (toTranslate.isEmpty()) return out;
        try {
            String combined = String.join("\n---\n", toTranslate);
            String sys = "Translate each Chinese text to English. Keep the same number of segments, separated by ---. Output ONLY the translations.";
            String json = """
                {
                  "model": "%s",
                  "messages": [
                    { "role": "system", "content": "%s" },
                    { "role": "user", "content": "%s" }
                  ],
                  "temperature": 0,
                  "max_tokens": 2000
                }
                """.formatted(model, sys.replace("\"", "\\\""), combined.replace("\"", "\\\"").replace("\n", " "));

            HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofMillis(connectTimeoutMs)).build();
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(apiUrl))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + apiKey)
                    .timeout(Duration.ofMillis(readTimeoutMs))
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();
            HttpResponse<String> resp = client.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() != 200) return out;
            String content = objectMapper.readTree(resp.body()).path("choices").path(0).path("message").path("content").asText().trim();
            String[] parts = content.split("---");
            for (int i = 0; i < indices.size() && i < parts.length; i++) {
                out.set(indices.get(i), parts[i].trim());
            }
        } catch (Exception e) {
            log.warn("[LLM服务] 批量翻译失败: {}", e.getMessage());
        }
        return out;
    }

    private String generateDetailViaLlm(LinguisticLandscape item, String lang) throws Exception {
        StringBuilder meta = new StringBuilder();
        boolean isEn = "en".equalsIgnoreCase(lang);
        if (item.getContent() != null && !item.getContent().isBlank()) meta.append(isEn ? "Content/Name: " : "内容/名称：").append(item.getContent()).append(isEn ? ". " : "。");
        if (item.getPlacementLocation() != null && !item.getPlacementLocation().isBlank()) meta.append(isEn ? "Placement: " : "置放/场景：").append(item.getPlacementLocation()).append(isEn ? ". " : "。");
        if (item.getLanguageSymbolType() != null && !item.getLanguageSymbolType().isBlank()) meta.append(isEn ? "Language symbol type: " : "语言符号类型：").append(item.getLanguageSymbolType()).append(isEn ? ". " : "。");
        if (item.getLanguageSymbolCombination() != null && !item.getLanguageSymbolCombination().isBlank()) meta.append(isEn ? "Combination: " : "语符组合：").append(item.getLanguageSymbolCombination()).append(isEn ? ". " : "。");
        if (item.getFunctionDesc() != null && !item.getFunctionDesc().isBlank()) meta.append(isEn ? "Function: " : "功能：").append(item.getFunctionDesc()).append(isEn ? ". " : "。");
        if (item.getCarving() != null && !item.getCarving().isBlank()) meta.append(isEn ? "Carving/Sign: " : "刻写/标牌：").append(item.getCarving()).append(isEn ? ". " : "。");
        if (item.getTraditionalChinese() != null && !item.getTraditionalChinese().isBlank()) meta.append(isEn ? "Traditional/Simplified: " : "繁简体：").append(item.getTraditionalChinese()).append(isEn ? ". " : "。");
        if (item.getFont() != null && !item.getFont().isBlank()) meta.append(isEn ? "Font: " : "字体：").append(item.getFont()).append(isEn ? ". " : "。");
        if (item.getReadingOrder() != null && !item.getReadingOrder().isBlank()) meta.append(isEn ? "Reading order: " : "阅读顺序：").append(item.getReadingOrder()).append(isEn ? ". " : "。");
        if (item.getCultureType() != null && !item.getCultureType().isBlank()) meta.append(isEn ? "Culture type: " : "文化类型：").append(item.getCultureType()).append(isEn ? ". " : "。");

        String systemPrompt = isEn
                ? "You are a Wudang Mountain linguistic landscape guide. Data comes from on-site photos. Write a 2-3 paragraph introduction in English based on the metadata, for tourists/researchers. Highlight Wudang Mountain regional features and cultural meaning. Be fluent and objective. Output only the introduction, no headers."
                : "你是武当山语言景观文化讲解助手。这些数据来自武当山实地采集的语言景观图片。"
                + "请根据给定的元数据，用 2～3 段话写一段「详细介绍」，面向游客或研究者，突出武当山地域特色、语言景观与文化含义。"
                + "语言流畅、客观，不要编造元数据中不存在的信息。只输出介绍正文，不要标题或小标题。";
        String userContent = isEn ? "Generate a detailed introduction in English for this Wudang Mountain linguistic landscape:\n" + meta : "请根据以下元数据生成该条武当山语言景观的详细介绍：\n" + meta;

        String json = """
            {
              "model": "%s",
              "messages": [
                { "role": "system", "content": "%s" },
                { "role": "user", "content": "%s" }
              ],
              "temperature": 0.5,
              "max_tokens": 800
            }
            """.formatted(
                model,
                systemPrompt.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n"),
                userContent.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n")
            );

        HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofMillis(connectTimeoutMs)).build();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(apiUrl))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                .timeout(Duration.ofMillis(readTimeoutMs))
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();
        HttpResponse<String> resp = client.send(request, HttpResponse.BodyHandlers.ofString());

        if (resp.statusCode() != 200) {
            log.error("[LLM服务] 大模型 API 错误 status={}, body={}", resp.statusCode(), resp.body());
            throw new RuntimeException("LLM API error: " + resp.statusCode());
        }

        com.fasterxml.jackson.databind.JsonNode root = objectMapper.readTree(resp.body());
        String content = root.path("choices").path(0).path("message").path("content").asText().trim();
        return content;
    }

    private String buildFallbackDetail(LinguisticLandscape item, String lang) {
        boolean isEn = "en".equalsIgnoreCase(lang);
        StringBuilder sb = new StringBuilder();
        sb.append(isEn ? "This is Wudang Mountain linguistic landscape data. " : "本条为武当山语言景观采集数据。");
        if (item.getContent() != null && !item.getContent().isBlank()) sb.append(isEn ? "Content: " : "内容：").append(item.getContent()).append(isEn ? ". " : "。");
        if (item.getPlacementLocation() != null && !item.getPlacementLocation().isBlank()) sb.append(isEn ? "Placement: " : "置放：").append(item.getPlacementLocation()).append(isEn ? ". " : "。");
        if (item.getFont() != null && !item.getFont().isBlank()) sb.append(isEn ? "Font: " : "字体：").append(termEn(item.getFont(), lang)).append(isEn ? ". " : "。");
        if (item.getCultureType() != null && !item.getCultureType().isBlank()) sb.append(isEn ? "Culture type: " : "文化类型：").append(termEn(item.getCultureType(), lang)).append(isEn ? ". " : "。");
        return sb.toString();
    }

    private String termEn(String v, String lang) {
        return "en".equalsIgnoreCase(lang) ? TERM_EN.getOrDefault(v != null ? v.trim() : "", v) : v;
    }
}
