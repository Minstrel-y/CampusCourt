package com.campuscourt.backend.fault.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** 在后端实际连接的库中补齐故障审核字段，不改写现有业务记录。 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
public class FaultReviewSchemaMigrator implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(FaultReviewSchemaMigrator.class);
    private static final String LOCK_NAME = "campuscourt:fault_review:v1";
    private static final Map<String, String> COLUMNS = new LinkedHashMap<>();

    static {
        COLUMNS.put("admin_reason", "admin_reason VARCHAR(255) NULL COMMENT '管理员处理意见'");
        COLUMNS.put("reviewed_by", "reviewed_by BIGINT NULL COMMENT '审核管理员'");
        COLUMNS.put("reviewed_at", "reviewed_at DATETIME NULL COMMENT '管理员审核时间'");
    }

    private final DataSource dataSource;

    public FaultReviewSchemaMigrator(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void run(ApplicationArguments args) {
        try (Connection connection = dataSource.getConnection(); Statement statement = connection.createStatement()) {
            String database;
            try (ResultSet result = statement.executeQuery("SELECT DATABASE()")) {
                database = result.next() ? result.getString(1) : null;
            }
            if (database == null || database.isBlank()) throw new IllegalStateException("数据库连接未选择默认库");
            try (ResultSet result = statement.executeQuery("SELECT GET_LOCK('" + LOCK_NAME + "', 10)")) {
                if (!result.next() || result.getInt(1) != 1) throw new IllegalStateException("等待故障审核字段迁移锁超时");
            }
            try {
                Set<String> present = new HashSet<>();
                try (ResultSet result = statement.executeQuery("SELECT COLUMN_NAME FROM information_schema.COLUMNS "
                        + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'fault_report'")) {
                    while (result.next()) present.add(result.getString(1).toLowerCase(Locale.ROOT));
                }
                if (present.isEmpty()) throw new IllegalStateException("数据库 " + database + " 缺少 fault_report 表");
                String alter = alterColumnsSql(present);
                if (alter != null) {
                    statement.execute(alter);
                    log.info("已在数据库 {} 补齐故障审核字段", database);
                }
            } finally {
                try (ResultSet ignored = statement.executeQuery("SELECT RELEASE_LOCK('" + LOCK_NAME + "')")) {
                    // 释放当前连接持有的迁移锁。
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("故障审核字段自动补齐失败；请检查后端 JDBC 账号的 ALTER 权限", e);
        }
    }

    public static String alterColumnsSql(Set<String> present) {
        String additions = COLUMNS.entrySet().stream()
                .filter(entry -> !present.contains(entry.getKey()))
                .map(entry -> "ADD COLUMN " + entry.getValue())
                .collect(Collectors.joining(", "));
        return additions.isEmpty() ? null : "ALTER TABLE fault_report " + additions;
    }
}
