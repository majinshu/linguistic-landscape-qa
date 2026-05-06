package com.llqa;

import org.apache.poi.ss.usermodel.*;

import java.io.File;
import java.io.FileInputStream;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ExcelImporter {

    private static final String DB_URL = "jdbc:h2:file:./data/excel_import";
    private static final String DB_USER = "sa";
    private static final String DB_PASSWORD = "";

    public static void main(String[] args) {
        try {
            // 加载H2驱动
            Class.forName("org.h2.Driver");
            
            // 连接数据库
            try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD)) {
                // 创建表（如果不存在）
                createTable(conn);
                
                // 导入Excel文件
                File file = new File("D:\\归档\\分析结果.xlsx");
                System.out.println("开始导入文件: " + file.getAbsolutePath());
                System.out.println("文件大小: " + file.length() / (1024 * 1024) + "MB");
                
                int imported = importExcel(file, conn);
                System.out.println("导入完成，共导入 " + imported + " 条数据");
            }
        } catch (Exception e) {
            System.err.println("导入失败: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static void createTable(Connection conn) throws SQLException {
        String sql = "" +
                "CREATE TABLE IF NOT EXISTS excel_import_data (" +
                "    id BIGINT AUTO_INCREMENT PRIMARY KEY," +
                "    image_name VARCHAR(255) NOT NULL COMMENT '图片名称'," +
                "    content VARCHAR(2000) COMMENT '内容'," +
                "    placement VARCHAR(500) COMMENT '置放'," +
                "    symbol_combination_function VARCHAR(500) COMMENT '语符组合功能'," +
                "    engraving_detail VARCHAR(2000) COMMENT '字刻'," +
                "    has_font BOOLEAN COMMENT '是否存在字体'," +
                "    contains_taoist_culture BOOLEAN COMMENT '文字阅读是否有道教文化'," +
                "    contains_red_culture BOOLEAN COMMENT '文字阅读是否有红色文化'," +
                "    image_path VARCHAR(500) COMMENT '图片路径（由图片名称推导）'," +
                "    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                "    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP" +
                ");";
        
        try (Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
        }
    }

    private static int importExcel(File file, Connection conn) throws Exception {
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
                
                if (headers.isEmpty()) continue;
                
                int totalRows = sheet.getLastRowNum() + 1;
                System.out.println("工作表共有 " + totalRows + " 行数据");
                
                // 准备插入语句
                String sql = "" +
                        "INSERT INTO excel_import_data (" +
                        "    image_name, content, placement, symbol_combination_function, " +
                        "    engraving_detail, has_font, contains_taoist_culture, contains_red_culture, image_path" +
                        ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
                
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
                        
                        // 映射数据
                        String imageName = null;
                        String content = null;
                        String placement = null;
                        String symbolCombinationFunction = null;
                        String engravingDetail = null;
                        Boolean hasFont = null;
                        Boolean containsTaoistCulture = null;
                        Boolean containsRedCulture = null;
                        String imagePath = null;
                        
                        for (int j = 0; j < headers.size() && j < vals.size(); j++) {
                            String h = headers.get(j).trim();
                            String v = vals.get(j);
                            if (v == null) v = "";
                            
                            if (h.contains("图片名称") || h.contains("图片") || h.contains("文件名") || "名称".equals(h) || h.equalsIgnoreCase("image_name") || h.equalsIgnoreCase("image_path")) {
                                imageName = v;
                                imagePath = v.startsWith("/") || v.contains("\\") ? v : "/uploads/" + v;
                            } else if (h.contains("内容")) {
                                content = v;
                            } else if (h.contains("置放")) {
                                placement = v;
                            } else if (h.contains("语符组合功能")) {
                                symbolCombinationFunction = v;
                            } else if (h.contains("字刻")) {
                                engravingDetail = v;
                            } else if (h.contains("是否存在字体")) {
                                hasFont = parseBoolean(v);
                            } else if (h.contains("道教文化") && !h.contains("红色")) {
                                containsTaoistCulture = parseBoolean(v);
                            } else if (h.contains("红色文化")) {
                                containsRedCulture = parseBoolean(v);
                            } else if (h.contains("道教") && h.contains("红色")) {
                                containsTaoistCulture = v.contains("道教");
                                containsRedCulture = v.contains("红色");
                            } else if (imageName == null && j == 0 && !v.isBlank() && !v.matches("^\\d+$") ) {
                                // 若无标准图片列，用第一列作为图片名称（排除纯数字如序号）
                                imageName = v;
                                imagePath = v.startsWith("/") || v.contains("\\") ? v : "/uploads/" + v;
                            }
                        }
                        
                        // 只有当imageName不为空时才插入
                        if (imageName != null && !imageName.isBlank()) {
                            pstmt.setString(1, imageName);
                            pstmt.setString(2, content);
                            pstmt.setString(3, placement);
                            pstmt.setString(4, symbolCombinationFunction);
                            pstmt.setString(5, engravingDetail);
                            pstmt.setObject(6, hasFont);
                            pstmt.setObject(7, containsTaoistCulture);
                            pstmt.setObject(8, containsRedCulture);
                            pstmt.setString(9, imagePath);
                            
                            pstmt.addBatch();
                            count++;
                            
                            // 每1000条数据执行一次批处理
                            if (count % 1000 == 0) {
                                pstmt.executeBatch();
                                conn.commit();
                                System.out.println("已导入 " + count + " 条数据");
                            }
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

    private static Boolean parseBoolean(String v) {
        if (v == null) return null;
        String s = v.trim();
        if (s.isEmpty()) return null;
        return "是".equals(s) || "true".equalsIgnoreCase(s) || "1".equals(s) || "yes".equalsIgnoreCase(s);
    }
}
