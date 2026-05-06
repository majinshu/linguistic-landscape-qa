package com.llqa.service;

import com.llqa.dto.QueryConditions;
import com.llqa.mapper.excel.ExcelImportDataMapper;
import com.llqa.mapper.primary.LinguisticLandscapeMapper;
import com.llqa.model.ExcelImportData;
import com.llqa.model.LinguisticLandscape;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

@Service
public class LinguisticLandscapeService {

    private static final Logger log = LoggerFactory.getLogger(LinguisticLandscapeService.class);

    private final LinguisticLandscapeMapper mapper;
    private final ExcelImportDataMapper excelMapper;
    private final LlmService llmService;

    public LinguisticLandscapeService(LinguisticLandscapeMapper mapper, ExcelImportDataMapper excelMapper, LlmService llmService) {
        this.mapper = mapper;
        this.excelMapper = excelMapper;
        this.llmService = llmService;
        log.info("[检索服务] LinguisticLandscapeService 初始化完成");
    }

    /** 多词拆分：空格、逗号（中英文）、顿号、分号、竖线等常见分隔符 */
    private static final Pattern WORD_SEPARATORS = Pattern.compile("[\\s,，、;；|]+");

    /**
     * 按用户输入做模糊检索：对输入按空格、逗号、顿号等标点拆成多个词，每个词在各字段模糊匹配（LIKE），
     * 命中任意一词即返回该条，主表与 Excel 表结果合并并按 id 去重。
     */
    public List<LinguisticLandscape> queryByNaturalLanguage(String question) {
        log.info("[检索服务] ========== 开始处理检索请求 ==========");
        log.info("[检索服务] 入参 question: {}", question == null ? "null" : question);

        String input = (question != null) ? question.trim() : "";
        List<LinguisticLandscape> fromMain = new ArrayList<>();
        List<ExcelImportData> fromExcelRaw = new ArrayList<>();

        if (input.isEmpty()) {
            log.info("[检索服务] 关键词为空，查询全部数据（主表 + Excel 表）");
            try {
                fromMain = mapper.selectAll();
                log.info("[检索服务] 主表全部数据条数: {}", fromMain.size());
            } catch (Exception e) {
                log.error("[检索服务] 主表查询异常: {}", e.getMessage(), e);
            }
            try {
                fromExcelRaw = excelMapper.selectAll();
                log.info("[检索服务] Excel 表全部数据条数: {}", fromExcelRaw.size());
            } catch (Exception e) {
                log.warn("[检索服务] Excel 表查询异常，已忽略: {}", e.getMessage());
            }
        } else {
            String[] words = WORD_SEPARATORS.split(input);
            List<String> keywords = new ArrayList<>();
            for (String w : words) {
                if (w != null) {
                    String t = w.trim();
                    if (!t.isEmpty()) {
                        keywords.add(t);
                    }
                }
            }
            log.info("[检索服务] 按用户输入模糊查询，拆词: {}", keywords);

            try {
                for (String kw : keywords) {
                    fromMain.addAll(mapper.selectByKeyword(kw));
                }
                fromMain = deduplicateById(fromMain);
                log.info("[检索服务] 主表模糊匹配合并去重后条数: {}", fromMain.size());
            } catch (Exception e) {
                log.error("[检索服务] 主表查询异常: {}", e.getMessage(), e);
            }

            try {
                for (String kw : keywords) {
                    fromExcelRaw.addAll(excelMapper.selectByKeyword(kw));
                }
                fromExcelRaw = deduplicateExcelById(fromExcelRaw);
                log.info("[检索服务] Excel 表模糊匹配合并去重后条数: {}", fromExcelRaw.size());
            } catch (Exception e) {
                log.warn("[检索服务] Excel 表查询异常，已忽略: {}", e.getMessage());
            }
        }

        List<LinguisticLandscape> result = new ArrayList<>(fromMain);
        for (ExcelImportData e : fromExcelRaw) {
            result.add(mapExcelToLandscape(e));
        }
        log.info("[检索服务] 合并后总条数: {}, 其中主表 {} 条, Excel 表 {} 条", result.size(), fromMain.size(), fromExcelRaw.size());
        log.info("[检索服务] ========== 检索请求处理结束 ==========");
        return result;
    }

    private List<LinguisticLandscape> deduplicateById(List<LinguisticLandscape> list) {
        Map<Long, LinguisticLandscape> byId = new LinkedHashMap<>();
        for (LinguisticLandscape item : list) {
            if (item != null && item.getId() != null) {
                byId.putIfAbsent(item.getId(), item);
            }
        }
        return new ArrayList<>(byId.values());
    }

    private List<ExcelImportData> deduplicateExcelById(List<ExcelImportData> list) {
        Map<Long, ExcelImportData> byId = new LinkedHashMap<>();
        for (ExcelImportData item : list) {
            if (item != null && item.getId() != null) {
                byId.putIfAbsent(item.getId(), item);
            }
        }
        return new ArrayList<>(byId.values());
    }

    public List<LinguisticLandscape> listAll() {
        log.info("[检索服务] 调用 listAll，返回主表 + Excel 表全部数据");
        List<LinguisticLandscape> result = new ArrayList<>();
        try {
            result.addAll(mapper.selectAll());
            log.info("[检索服务] 主表条数: {}", result.size());
        } catch (Exception e) {
            log.error("[检索服务] listAll 主表查询失败: {}", e.getMessage(), e);
        }
        try {
            for (ExcelImportData e : excelMapper.selectAll()) {
                result.add(mapExcelToLandscape(e));
            }
            log.info("[检索服务] listAll 合并后总条数: {}", result.size());
        } catch (Exception e) {
            log.warn("[检索服务] listAll Excel 表查询失败，已忽略: {}", e.getMessage());
        }
        return result;
    }

    public List<Long> queryIdsByNaturalLanguage(String question) {
        log.info("[检索服务] 开始处理 ID 检索请求, question: {}", question);
        QueryConditions cond = llmService.parse(question);
        boolean hasCondition = hasAnyCondition(cond);
        List<Long> fromLing;
        try {
            if (!hasCondition) {
                fromLing = mapper.selectAllIds();
                log.info("[检索服务] 无条件，selectAllIds 返回: {} 个", fromLing.size());
            } else {
                fromLing = mapper.selectIdsByConditions(
                        cond.getContentLike(), cond.getPlacementLocation(), cond.getLanguageSymbolType(),
                        cond.getLanguageSymbolCombination(), cond.getFunctionLike(), cond.getCarving(),
                        cond.getTraditionalChinese(), cond.getFont(), cond.getReadingOrderLike(), cond.getCultureType());
                log.info("[检索服务] 有条件，selectIdsByConditions 返回: {} 个", fromLing.size());
            }
        } catch (Exception e) {
            log.error("[检索服务] ID 查询异常: {}", e.getMessage(), e);
            fromLing = new ArrayList<>();
        }
        return fromLing;
    }

    private boolean hasAnyCondition(QueryConditions c) {
        return (c.getContentLike() != null && !c.getContentLike().isBlank())
                || (c.getPlacementLocation() != null && !c.getPlacementLocation().isBlank())
                || (c.getLanguageSymbolType() != null && !c.getLanguageSymbolType().isBlank())
                || (c.getLanguageSymbolCombination() != null && !c.getLanguageSymbolCombination().isBlank())
                || (c.getFunctionLike() != null && !c.getFunctionLike().isBlank())
                || (c.getCarving() != null && !c.getCarving().isBlank())
                || (c.getTraditionalChinese() != null && !c.getTraditionalChinese().isBlank())
                || (c.getFont() != null && !c.getFont().isBlank())
                || (c.getReadingOrderLike() != null && !c.getReadingOrderLike().isBlank())
                || (c.getCultureType() != null && !c.getCultureType().isBlank());
    }

    private LinguisticLandscape mapExcelToLandscape(ExcelImportData e) {
        LinguisticLandscape L = new LinguisticLandscape();
        L.setId(e.getId());
        L.setImagePath(e.getImagePath() != null && !e.getImagePath().isBlank() ? e.getImagePath() : "/uploads/" + e.getImageName());
        L.setContent(e.getContent());
        L.setPlacementLocation(e.getPlacement());
        L.setLanguageSymbolCombination(e.getSymbolCombinationFunction());
        L.setCarving(e.getEngravingDetail());
        L.setFont(e.getHasFont() != null && e.getHasFont() ? "是" : "否");
        StringBuilder culture = new StringBuilder();
        if (Boolean.TRUE.equals(e.getContainsTaoistCulture())) culture.append("道教文化");
        if (Boolean.TRUE.equals(e.getContainsRedCulture())) {
            if (culture.length() > 0) culture.append("、");
            culture.append("红色文化");
        }
        L.setCultureType(culture.length() > 0 ? culture.toString() : null);
        L.setLanguageLandscape(e.getImageName());
        return L;
    }

    public int addExcelRecord(ExcelImportData record) {
        log.info("[检索服务] 添加 Excel 记录, imageName: {}", record.getImageName());
        try {
            int n = excelMapper.insert(record);
            log.info("[检索服务] Excel 记录添加成功, 影响行数: {}", n);
            return n;
        } catch (Exception e) {
            log.error("[检索服务] 添加 Excel 记录失败: {}", e.getMessage(), e);
            return 0;
        }
    }

    /** 仅用于调试：返回主表 linguistic_landscape 行数，确认应用是否连到有数据的库 */
    public int getMainTableCount() {
        try {
            return mapper.countAll();
        } catch (Exception e) {
            log.error("[检索服务] 获取主表条数失败: {}", e.getMessage(), e);
            return -1;
        }
    }

    public int add(LinguisticLandscape record) {
        log.info("[检索服务] 添加主表记录, languageLandscape: {}", record.getLanguageLandscape());
        try {
            int n = mapper.insert(record);
            log.info("[检索服务] 主表记录添加成功, 影响行数: {}", n);
            return n;
        } catch (Exception e) {
            log.error("[检索服务] 添加主表记录失败: {}", e.getMessage(), e);
            return 0;
        }
    }
}
