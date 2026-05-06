package com.llqa.service;

import com.llqa.mapper.primary.TranslationCacheMapper;
import com.llqa.model.LinguisticLandscape;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

/**
 * 翻译服务：优先从 translation_cache 读取，未命中时调用 LLM 并入库，供下次直接使用。
 */
@Service
public class TranslationService {

    private static final Logger log = LoggerFactory.getLogger(TranslationService.class);
    private static final String TARGET_LANG = "en";

    private final TranslationCacheMapper cacheMapper;
    private final LlmService llmService;

    public TranslationService(TranslationCacheMapper cacheMapper, LlmService llmService) {
        this.cacheMapper = cacheMapper;
        this.llmService = llmService;
    }

    /** 将中文翻译为英文，优先查库，未命中则 LLM 并入库 */
    public String translateToEnglish(String text) {
        if (text == null || text.isBlank()) return text;
        String t = text.trim();
        try {
            String cached = cacheMapper.selectByHashAndLang(sha256(t), TARGET_LANG);
            if (cached != null && !cached.isBlank()) {
                return cached;
            }
            String translated = llmService.translateToEnglish(t);
            if (translated != null && !translated.equals(t)) {
                saveToCache(t, translated);
            }
            return translated;
        } catch (Exception e) {
            log.warn("[翻译服务] 查库或保存失败，使用 LLM 直接返回: {}", e.getMessage());
            return llmService.translateToEnglish(t);
        }
    }

    /** 批量翻译：优先查库，未命中的批量调用 LLM 并入库 */
    public List<String> translateBatchToEnglish(List<String> texts) {
        if (texts == null || texts.isEmpty()) return texts;
        List<String> result = new ArrayList<>(texts.size());
        List<Integer> toTranslate = new ArrayList<>();
        List<String> toTranslateTexts = new ArrayList<>();

        for (int i = 0; i < texts.size(); i++) {
            String t = texts.get(i);
            if (t == null || t.isBlank()) {
                result.add(t);
                continue;
            }
            String trimmed = t.trim();
            try {
                String cached = cacheMapper.selectByHashAndLang(sha256(trimmed), TARGET_LANG);
                if (cached != null && !cached.isBlank()) {
                    result.add(cached);
                    continue;
                }
            } catch (Exception ignored) {}
            result.add(trimmed); // 占位，后续替换
            toTranslate.add(i);
            toTranslateTexts.add(trimmed);
        }

        if (toTranslate.isEmpty()) return result;

        List<String> trList = llmService.translateBatchToEnglish(toTranslateTexts);
        for (int i = 0; i < toTranslate.size(); i++) {
            int idx = toTranslate.get(i);
            String tr = i < trList.size() ? trList.get(i) : toTranslateTexts.get(i);
            result.set(idx, tr);
            try {
                if (tr != null && !tr.equals(toTranslateTexts.get(i))) {
                    saveToCache(toTranslateTexts.get(i), tr);
                }
            } catch (Exception e) {
                log.warn("[翻译服务] 保存翻译缓存失败: {}", e.getMessage());
            }
        }
        return result;
    }

    /** 对检索结果列表应用英文翻译（优先查库） */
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
        Map<String, String> termEn = Map.of("道教文化", "Taoist Culture", "书镌文化", "Stelae & Inscription Culture", "书法艺术", "Calligraphy Art",
                "红色文化", "Red Culture", "书法体", "Calligraphy", "印刷体", "Print Font", "是", "Yes", "否", "No");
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
                String en = termEn.get(item.getFont().trim());
                if (en != null) item.setFont(en);
            }
            if (item.getCultureType() != null && !item.getCultureType().isBlank()) {
                String en = termEn.get(item.getCultureType().trim());
                if (en != null) item.setCultureType(en);
            }
        }
    }

    private void saveToCache(String sourceText, String translatedText) {
        if (sourceText == null || sourceText.isBlank() || translatedText == null) return;
        if (sourceText.length() > 2000) return; // 超出字段长度则不缓存
        if (translatedText.length() > 4000) return;
        try {
            cacheMapper.insertOrIgnore(sha256(sourceText), sourceText, TARGET_LANG, translatedText);
        } catch (Exception e) {
            log.debug("[翻译服务] 插入缓存失败(可能已存在): {}", e.getMessage());
        }
    }

    private static String sha256(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 not available", e);
        }
    }
}
