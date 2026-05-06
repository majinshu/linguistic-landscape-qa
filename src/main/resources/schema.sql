-- Active: 1770263663399@@127.0.0.1@3306@linguistic_landscape
-- 语言景观教学资源表（与用户提供的表格结构一致）
CREATE TABLE IF NOT EXISTS linguistic_landscape (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    -- 图片文件路径
    image_path VARCHAR(500) NOT NULL COMMENT '图片路径',
    -- 1. 语言景观
    language_landscape VARCHAR(200) COMMENT '语言景观',
    -- 2. 内容
    content VARCHAR(2000) COMMENT '内容（匾额文字、位置、赠予信息等）',
    -- 3. 置放/地点
    placement_location VARCHAR(500) COMMENT '置放/地点',
    -- 4. 语符种类/语码选择
    language_symbol_type VARCHAR(200) COMMENT '语符种类/语码选择',
    -- 5. 语符组合
    language_symbol_combination VARCHAR(200) COMMENT '语符组合',
    -- 6. 功能
    function_desc VARCHAR(500) COMMENT '功能（表面/深层）',
    -- 7. 字刻
    carving VARCHAR(200) COMMENT '字刻（独立性标牌、木质等）',
    -- 8. 繁体字
    traditional_chinese VARCHAR(100) COMMENT '繁体字',
    -- 9. 字体
    font VARCHAR(100) COMMENT '字体',
    -- 10. 阅读顺序/空间组织方式
    reading_order VARCHAR(300) COMMENT '阅读顺序/空间组织方式',
    -- 11. 道教文化/红色文化
    culture_type VARCHAR(200) COMMENT '道教文化/红色文化',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE INDEX idx_ll_placement ON linguistic_landscape(placement_location);
CREATE INDEX idx_ll_font ON linguistic_landscape(font);
CREATE INDEX idx_ll_culture ON linguistic_landscape(culture_type);
CREATE INDEX idx_ll_lang ON linguistic_landscape(language_symbol_combination);

-- 翻译缓存表：原文→译文，预翻译后直接从库中读取
CREATE TABLE IF NOT EXISTS translation_cache (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    source_hash VARCHAR(64) NOT NULL COMMENT '原文 SHA256 哈希，用于唯一索引',
    source_text VARCHAR(2000) NOT NULL COMMENT '原文（中文）',
    target_lang VARCHAR(10) NOT NULL DEFAULT 'en' COMMENT '目标语言',
    translated_text VARCHAR(4000) NOT NULL COMMENT '译文',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_hash_lang (source_hash, target_lang),
    KEY idx_hash (source_hash)
);
