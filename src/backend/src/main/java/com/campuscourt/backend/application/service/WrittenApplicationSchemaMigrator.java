package com.campuscourt.backend.application.service;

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
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;
import java.util.stream.Collectors;

/** 仅补齐书面申请字段；使用应用自身的数据源，避免迁移误落到 IDE 的其他连接。 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class WrittenApplicationSchemaMigrator implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(WrittenApplicationSchemaMigrator.class);
    private static final String LOCK_NAME = "campuscourt:special_application:v1";
    private static final String CHECK_NAME = "chk_application_participant_count";
    private static final Map<String, String> COLUMNS = new LinkedHashMap<>();

    static {
        COLUMNS.put("applicant_name", "applicant_name VARCHAR(50) NULL COMMENT '申请人姓名（旧数据允许为空）'");
        COLUMNS.put("contact_phone", "contact_phone VARCHAR(20) NULL COMMENT '申请联系电话（旧数据允许为空）'");
        COLUMNS.put("organization", "organization VARCHAR(100) NULL COMMENT '所属单位'");
        COLUMNS.put("activity_name", "activity_name VARCHAR(100) NULL COMMENT '活动名称'");
        COLUMNS.put("participant_count", "participant_count INT NULL COMMENT '参与人数'");
        COLUMNS.put("application_reason", "application_reason VARCHAR(1000) NULL COMMENT '书面申请理由'");
    }

    private final DataSource dataSource;

    public WrittenApplicationSchemaMigrator(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void run(ApplicationArguments args) {
        try (Connection connection = dataSource.getConnection(); Statement statement = connection.createStatement()) {
            String database = currentDatabase(statement);
            if (database == null || database.isBlank()) {
                throw new IllegalStateException("数据库连接未选择默认库，无法补齐特殊申请字段");
            }
            if (!acquireLock(statement)) {
                throw new IllegalStateException("等待特殊申请数据库迁移锁超时");
            }
            try {
                Set<String> present = currentColumns(statement);
                if (present.isEmpty()) {
                    throw new IllegalStateException("数据库 " + database + " 缺少 special_application 表，请先导入 schema.sql");
                }
                String alter = alterColumnsSql(present);
                if (alter != null) {
                    statement.execute(alter);
                    log.info("已在数据库 {} 补齐特殊申请书字段", database);
                }
                if (!hasParticipantConstraint(statement)) {
                    statement.execute("ALTER TABLE special_application ADD CONSTRAINT " + CHECK_NAME
                            + " CHECK (participant_count IS NULL OR participant_count BETWEEN 1 AND 100)");
                    log.info("已在数据库 {} 补齐特殊申请人数约束", database);
                }
                ensureCancellationStatus(statement);
                log.info("特殊申请书字段检查完成，当前数据库：{}", database);
            } finally {
                try (ResultSet ignored = statement.executeQuery("SELECT RELEASE_LOCK('" + LOCK_NAME + "')")) {
                    // 保证迁移锁在当前连接内释放。
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("特殊申请字段自动补齐失败；请检查后端 JDBC 账号对当前库的 ALTER 权限", e);
        }
    }

    public static String alterColumnsSql(Set<String> present) {
        String additions = COLUMNS.entrySet().stream()
                .filter(entry -> !present.contains(entry.getKey()))
                .map(entry -> "ADD COLUMN " + entry.getValue())
                .collect(Collectors.joining(", "));
        return additions.isEmpty() ? null : "ALTER TABLE special_application " + additions;
    }

    private String currentDatabase(Statement statement) throws SQLException {
        try (ResultSet result = statement.executeQuery("SELECT DATABASE()")) {
            return result.next() ? result.getString(1) : null;
        }
    }

    private boolean acquireLock(Statement statement) throws SQLException {
        try (ResultSet result = statement.executeQuery("SELECT GET_LOCK('" + LOCK_NAME + "', 10)")) {
            return result.next() && result.getInt(1) == 1;
        }
    }

    private Set<String> currentColumns(Statement statement) throws SQLException {
        Set<String> columns = new HashSet<>();
        try (ResultSet result = statement.executeQuery("SELECT COLUMN_NAME FROM information_schema.COLUMNS "
                + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'special_application'")) {
            while (result.next()) columns.add(result.getString(1).toLowerCase(Locale.ROOT));
        }
        return columns;
    }

    private boolean hasParticipantConstraint(Statement statement) throws SQLException {
        try (ResultSet result = statement.executeQuery("SELECT COUNT(*) FROM information_schema.TABLE_CONSTRAINTS "
                + "WHERE CONSTRAINT_SCHEMA = DATABASE() AND TABLE_NAME = 'special_application' "
                + "AND CONSTRAINT_NAME = '" + CHECK_NAME + "'")) {
            return result.next() && result.getInt(1) > 0;
        }
    }

    private void ensureCancellationStatus(Statement statement) throws SQLException {
        String clause = null;
        try (ResultSet result = statement.executeQuery("SELECT CHECK_CLAUSE FROM information_schema.CHECK_CONSTRAINTS "
                + "WHERE CONSTRAINT_SCHEMA = DATABASE() AND CONSTRAINT_NAME = 'chk_application_status'")) {
            if (result.next()) clause = result.getString(1);
        }
        if (clause != null && clause.toUpperCase(Locale.ROOT).contains("CANCELLED")) return;
        String change = "ALTER TABLE special_application "
                + (clause == null ? "" : "DROP CHECK chk_application_status, ")
                + "ADD CONSTRAINT chk_application_status "
                + "CHECK (status IN ('PENDING','APPROVED','REJECTED','EXPIRED','INVALIDATED','CANCELLED'))";
        statement.execute(change);
    }
}
