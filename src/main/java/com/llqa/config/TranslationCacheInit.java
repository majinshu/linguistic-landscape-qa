package com.llqa.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * 应用启动时确保 translation_cache 表存在。
 */
@Component
@Order(1)
public class TranslationCacheInit implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(TranslationCacheInit.class);
    private final JdbcTemplate jdbcTemplate;

    public TranslationCacheInit(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            jdbcTemplate.execute("""
                CREATE TABLE IF NOT EXISTS translation_cache (
                    id BIGINT AUTO_INCREMENT PRIMARY KEY,
                    source_hash VARCHAR(64) NOT NULL,
                    source_text VARCHAR(2000) NOT NULL,
                    target_lang VARCHAR(10) NOT NULL DEFAULT 'en',
                    translated_text VARCHAR(4000) NOT NULL,
                    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                    UNIQUE KEY uk_hash_lang (source_hash, target_lang),
                    KEY idx_hash (source_hash)
                )
                """);
            log.info("[初始化] translation_cache 表已就绪");
        } catch (Exception e) {
            log.warn("[初始化] 创建 translation_cache 表失败（可能已存在）: {}", e.getMessage());
        }
    }
}
