package com.llqa.mapper.primary;

import com.llqa.model.LinguisticLandscape;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface LinguisticLandscapeMapper {

    List<LinguisticLandscape> selectByConditions(
            @Param("contentLike") String contentLike,
            @Param("placementLocation") String placementLocation,
            @Param("languageSymbolType") String languageSymbolType,
            @Param("languageSymbolCombination") String languageSymbolCombination,
            @Param("functionLike") String functionLike,
            @Param("carving") String carving,
            @Param("traditionalChinese") String traditionalChinese,
            @Param("font") String font,
            @Param("readingOrderLike") String readingOrderLike,
            @Param("cultureType") String cultureType
    );

    List<Long> selectIdsByConditions(
            @Param("contentLike") String contentLike,
            @Param("placementLocation") String placementLocation,
            @Param("languageSymbolType") String languageSymbolType,
            @Param("languageSymbolCombination") String languageSymbolCombination,
            @Param("functionLike") String functionLike,
            @Param("carving") String carving,
            @Param("traditionalChinese") String traditionalChinese,
            @Param("font") String font,
            @Param("readingOrderLike") String readingOrderLike,
            @Param("cultureType") String cultureType
    );

    List<LinguisticLandscape> selectByKeyword(@Param("keyword") String keyword);

    List<LinguisticLandscape> selectAll();

    /** 由 XML 定义，勿在此处加 @Select 避免与 XML 重复注册 */
    int countAll();

    /** 由 XML 定义，勿在此处加 @Select 避免与 XML 重复注册 */
    List<Long> selectAllIds();

    int insert(LinguisticLandscape record);
}
