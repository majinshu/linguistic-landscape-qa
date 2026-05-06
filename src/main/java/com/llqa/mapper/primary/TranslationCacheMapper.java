package com.llqa.mapper.primary;

import com.llqa.model.TranslationCache;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface TranslationCacheMapper {

    String selectByHashAndLang(@Param("sourceHash") String sourceHash, @Param("targetLang") String targetLang);

    int insert(TranslationCache record);

    int insertOrIgnore(@Param("sourceHash") String sourceHash, @Param("sourceText") String sourceText,
                       @Param("targetLang") String targetLang, @Param("translatedText") String translatedText);
}
