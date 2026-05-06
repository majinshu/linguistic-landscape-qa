package com.llqa.mapper.excel;

import com.llqa.model.ExcelImportData;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ExcelImportDataMapper {

    int insert(ExcelImportData record);

    List<ExcelImportData> selectAll();

    List<ExcelImportData> selectByKeyword(@Param("keyword") String keyword);
}
