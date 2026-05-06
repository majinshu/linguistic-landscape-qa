package com.llqa;

import org.apache.poi.ss.usermodel.*;

import java.io.File;
import java.io.FileInputStream;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class JdbcImporter {

    private static final String DB_URL = "jdbc:h2:file:./data/linguistic_landscape";
    private static final String DB_USER = "sa";
    private static final String DB_PASSWORD = "";

    public static void main(String[] args) {
        try {
            // 加载H2驱动
            Class.forName("org.h2.Driver");
            
            // 连接数据库
            try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD)) {
                // 导入Excel文件
                File file = new File("D:\\归档\\分析结果.xlsx");
                System.out.println("开始导入文件: " + file.getAbsolutePath());
                System.out.println("文件大小: " + file.length() / (1024 * 1024) + "MB");
                
                int imported = importExcelFile(file, conn);
                System.out.println("导入完成，共导入 " + imported + " 条数据到linguistic_landscape表");
            }
        } catch (Exception e) {
            System.err.println("导入失败: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static int importExcelFile(File file, Connection conn) throws Exception {
        int count = 0;
        DataFormatter formatter = new DataFormatter();
        
        try (FileInputStream fis = new FileInputStream(file);
             Workbook workbook = WorkbookFactory.create(fis)) {
            
            // 遍历所有工作表
            for (int s = 0; s < workbook.getNumberOfSheets(); s++) {
                Sheet sheet = workbook.getSheetAt(s);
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
                String sql = "" +
                        "INSERT INTO linguistic_landscape (" +
                        "    image_path, language_landscape, content, placement_location, " +
                        "    language_symbol_combination, function_desc, carving, " +
                        "    traditional_chinese, font, reading_order, culture_type" +
                        ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
                
                try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                    conn.setAutoCommit(false); // 开启事务
                    
                    for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                        Row row = sheet.getRow(i);
                        if (row == null) continue;
                        
                        List<String> vals = new ArrayList<>();
                        for (int j = 0; j < headers.size(); j++) {
                            Cell cell = row.getCell(j);
                            vals.add(cell != null ? formatter.formatCellValue(cell) : "");
                        }
                        
                        while (vals.size() < headers.size()) vals.add("");
                        
                        System.out.println("第 " + i + " 行数据: " + vals);
                        
                        // 映射数据
                        String imagePath = "/uploads/row_" + i;
                        String languageLandscape = "row_" + i;
                        String content = "";
                        String placementLocation = "";
                        String languageSymbolCombination = "";
                        String functionDesc = "";
                        String carving = "";
                        String traditionalChinese = "";
                        String font = "";
                        String readingOrder = "";
                        String cultureType = "";
                        
                        for (int j = 0; j < headers.size() && j < vals.size(); j++) {
                            String h = headers.get(j).trim();
                            String v = vals.get(j);
                            if (v == null) v = "";
                            
                            System.out.println("处理字段: " + h + " = " + v);
                            
                            if (h.contains("图片名称") || h.contains("图片") || h.contains("文件名") || "名称".equals(h) || h.equalsIgnoreCase("image_name") || h.equalsIgnoreCase("image_path")) {
                                if (!v.isBlank()) {
                                    imagePath = v.startsWith("/") || v.contains("\\") ? v : "/uploads/" + v;
                                    languageLandscape = v;
                                }
                            } else if (h.contains("内容")) {
                                content = v;
                            } else if (h.contains("置放")) {
                                placementLocation = v;
                            } else if (h.contains("语符组合")) {
                                languageSymbolCombination = v;
                            } else if (h.contains("功能")) {
                                functionDesc = v;
                            } else if (h.contains("字刻")) {
                                carving = v;
                            } else if (h.contains("繁体字")) {
                                traditionalChinese = v;
                            } else if (h.contains("字体")) {
                                font = v;
                            } else if (h.contains("阅读顺序")) {
                                readingOrder = v;
                            } else if (h.contains("道教文化") || h.contains("红色文化")) {
                                cultureType = v;
                            }
                        }
                        
                        // 设置参数
                        pstmt.setString(1, imagePath);
                        pstmt.setString(2, languageLandscape);
                        pstmt.setString(3, content);
                        pstmt.setString(4, placementLocation);
                        pstmt.setString(5, languageSymbolCombination);
                        pstmt.setString(6, functionDesc);
                        pstmt.setString(7, carving);
                        pstmt.setString(8, traditionalChinese);
                        pstmt.setString(9, font);
                        pstmt.setString(10, readingOrder);
                        pstmt.setString(11, cultureType);
                        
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
