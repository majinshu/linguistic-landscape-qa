-- Excel 导入数据表（独立数据库，与 Excel 表头对应）
CREATE TABLE IF NOT EXISTS excel_import_data (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    image_name VARCHAR(255) NOT NULL COMMENT '图片名称',
    content VARCHAR(2000) COMMENT '内容',
    placement VARCHAR(500) COMMENT '置放',
    symbol_combination_function VARCHAR(500) COMMENT '语符组合功能',
    engraving_detail VARCHAR(2000) COMMENT '字刻',
    has_font BOOLEAN COMMENT '是否存在字体',
    contains_taoist_culture BOOLEAN COMMENT '文字阅读是否有道教文化',
    contains_red_culture BOOLEAN COMMENT '文字阅读是否有红色文化',
    image_path VARCHAR(500) COMMENT '图片路径（由图片名称推导）',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_eid_content ON excel_import_data(content);
CREATE INDEX IF NOT EXISTS idx_eid_placement ON excel_import_data(placement);
CREATE INDEX IF NOT EXISTS idx_eid_taoist ON excel_import_data(contains_taoist_culture);
CREATE INDEX IF NOT EXISTS idx_eid_red ON excel_import_data(contains_red_culture);
