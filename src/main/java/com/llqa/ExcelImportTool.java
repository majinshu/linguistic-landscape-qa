package com.llqa;

import org.apache.poi.ss.usermodel.*;

import java.io.File;
import java.io.FileInputStream;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ExcelImportTool {

    public static void main(String[] args) {
        try {
            // 加载MySQL驱动
            Class.forName("com.mysql.cj.jdbc.Driver");
            
            // 连接到linguistic_landscape数据库
            String url = "jdbc:mysql://localhost:3306/linguistic_landscape?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true";
            String username = "root";
            String password = "123";
            
            try (Connection conn = DriverManager.getConnection(url, username, password)) {
                // 导入Excel文件
                File file = new File("D:\\归档\\分析结果.xlsx");
                System.out.println("开始导入文件: " + file.getAbsolutePath());
                System.out.println("文件大小: " + file.length() / (1024 * 1024) + "MB");
                
                int imported = importExcel(file, conn);
                System.out.println("导入完成，共导入 " + imported + " 条数据到linguistic_landscape表");
            }
        } catch (Exception e) {
            System.err.println("导入失败: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static int importExcel(File file, Connection conn) throws Exception {
        int count = 0;
        DataFormatter formatter = new DataFormatter();
        
        try (FileInputStream fis = new FileInputStream(file);
             Workbook workbook = WorkbookFactory.create(fis)) {
            
            // 遍历所有工作表
            for (int sheetIndex = 0; sheetIndex < workbook.getNumberOfSheets(); sheetIndex++) {
                Sheet sheet = workbook.getSheetAt(sheetIndex);
                if (sheet == null) continue;
                
                System.out.println("处理工作表: " + sheet.getSheetName());
                
                Row headerRow = sheet.getRow(0);
                if (headerRow == null) continue;
                
                List<String> headers = new ArrayList<>();
                for (Cell cell : headerRow) {
                    String v = formatter.formatCellValue(cell);
                    headers.add(v != null ? v : "");
                }
                
                System.out.println("表头: " + headers);
                
                if (headers.isEmpty()) continue;
                
                int totalRows = sheet.getLastRowNum() + 1;
                System.out.println("工作表共有 " + totalRows + " 行数据");
                
                // 准备插入语句
                String sql = "INSERT INTO linguistic_landscape (" +
                        "image_path, language_landscape, content, placement_location, " +
                        "language_symbol_type, language_symbol_combination, function_desc, carving, " +
                        "traditional_chinese, font, reading_order, culture_type" +
                        ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
                
                try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                    conn.setAutoCommit(false); // 开启事务
                    
                    for (int rowIndex = 1; rowIndex <= sheet.getLastRowNum(); rowIndex++) {
                        Row row = sheet.getRow(rowIndex);
                        if (row == null) continue;
                        
                        List<String> values = new ArrayList<>();
                        for (int cellIndex = 0; cellIndex < headers.size(); cellIndex++) {
                            Cell cell = row.getCell(cellIndex);
                            values.add(cell != null ? formatter.formatCellValue(cell) : "");
                        }
                        
                        while (values.size() < headers.size()) {
                            values.add("");
                        }
                        
                        // 映射数据
                        String imagePath = "/uploads/row_" + rowIndex;
                        String languageLandscape = "row_" + rowIndex;
                        String content = "";
                        String placementLocation = "";
                        String languageSymbolType = "";
                        String languageSymbolCombination = "";
                        String functionDesc = "";
                        String carving = "";
                        String traditionalChinese = "";
                        String font = "";
                        String readingOrder = "";
                        String cultureType = "";
                        
                        for (int i = 0; i < headers.size() && i < values.size(); i++) {
                            String header = headers.get(i).trim();
                            String value = values.get(i);
                            if (value == null) value = "";
                            
                            if (header.contains("图片名称") || header.contains("图片") || header.contains("文件名")) {
                                if (!value.isBlank()) {
                                    imagePath = value.startsWith("/") ? value : "/uploads/" + value;
                                    languageLandscape = value;
                                }
                            } else if (header.contains("内容")) {
                                content = value;
                            } else if (header.contains("置放")) {
                                placementLocation = value;
                            } else if (header.contains("语符种类") || header.contains("语码选择")) {
                                languageSymbolType = value;
                            } else if (header.contains("语符组合")) {
                                languageSymbolCombination = value;
                            } else if (header.contains("功能")) {
                                functionDesc = value;
                            } else if (header.contains("字刻")) {
                                carving = value;
                            } else if (header.contains("繁体字")) {
                                traditionalChinese = value;
                            } else if (header.contains("字体")) {
                                font = value;
                            } else if (header.contains("阅读顺序")) {
                                readingOrder = value;
                            } else if (header.contains("道教文化") || header.contains("红色文化")) {
                                cultureType = value;
                            }
                        }
                        
                        // 设置参数
                        pstmt.setString(1, imagePath);
                        pstmt.setString(2, languageLandscape);
                        pstmt.setString(3, content);
                        pstmt.setString(4, placementLocation);
                        pstmt.setString(5, languageSymbolType);
                        pstmt.setString(6, languageSymbolCombination);
                        pstmt.setString(7, functionDesc);
                        pstmt.setString(8, carving);
                        pstmt.setString(9, traditionalChinese);
                        pstmt.setString(10, font);
                        pstmt.setString(11, readingOrder);
                        pstmt.setString(12, cultureType);
                        
                        pstmt.addBatch();
                        count++;
                        
                        // 每导入100条数据执行一次批处理
                        if (count % 100 == 0) {
                            pstmt.executeBatch();
                            conn.commit();
                            System.out.println("已导入 " + count + " 条数据");
                        }
                    }
                    
                    // 执行剩余的批处理
                    pstmt.executeBatch();
                    conn.commit();
                } catch (SQLException e) {
                    conn.rollback();
                    throw e;
                }
            }
        }
        
        return count;
    }
}
