package com.campuscourt.backend.fault;

import com.campuscourt.backend.fault.service.FaultReviewSchemaMigrator;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class FaultReviewSchemaMigratorTest {
    @Test
    void addsOnlyMissingNullableColumns() {
        String sql = FaultReviewSchemaMigrator.alterColumnsSql(Set.of("admin_reason"));
        assertNotNull(sql);
        assertFalse(sql.contains("ADD COLUMN admin_reason"));
        assertTrue(sql.contains("ADD COLUMN reviewed_by BIGINT NULL"));
        assertTrue(sql.contains("ADD COLUMN reviewed_at DATETIME NULL"));
    }

    @Test
    void completeSchemaNeedsNoChange() {
        assertNull(FaultReviewSchemaMigrator.alterColumnsSql(Set.of("admin_reason", "reviewed_by", "reviewed_at")));
    }
}
