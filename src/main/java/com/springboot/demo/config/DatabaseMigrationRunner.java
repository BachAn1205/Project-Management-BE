package com.springboot.demo.config;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Component để chạy các migration SQL khi khởi động ứng dụng.
 * Tự động thêm các cột mới vào database nếu chưa tồn tại.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DatabaseMigrationRunner {

    private final JdbcTemplate jdbcTemplate;

    @PostConstruct
    public void runMigrations() {
        log.info("Running database migrations...");

        // Thêm cột attachments vào bảng tasks nếu chưa có
        addColumnIfNotExists("tasks", "attachments", "JSON NULL");

        log.info("Database migrations completed.");
    }

    /**
     * Thêm cột vào bảng nếu chưa tồn tại
     */
    private void addColumnIfNotExists(String tableName, String columnName, String columnDefinition) {
        try {
            // Kiểm tra xem cột đã tồn tại chưa
            String checkSql = """
                SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS 
                WHERE TABLE_SCHEMA = DATABASE() 
                AND TABLE_NAME = ? 
                AND COLUMN_NAME = ?
            """;

            Integer count = jdbcTemplate.queryForObject(checkSql, Integer.class, tableName, columnName);

            if (count == null || count == 0) {
                // Cột chưa tồn tại, thêm mới
                String alterSql = String.format("ALTER TABLE %s ADD COLUMN %s %s", tableName, columnName, columnDefinition);
                jdbcTemplate.execute(alterSql);
                log.info("Added column '{}' to table '{}'", columnName, tableName);
            } else {
                log.info("Column '{}' already exists in table '{}'", columnName, tableName);
            }
        } catch (Exception e) {
            log.error("Error adding column '{}' to table '{}': {}", columnName, tableName, e.getMessage());
        }
    }
}

