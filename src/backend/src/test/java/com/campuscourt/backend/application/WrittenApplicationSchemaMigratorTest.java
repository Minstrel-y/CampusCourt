package com.campuscourt.backend.application;

import com.campuscourt.backend.application.service.WrittenApplicationSchemaMigrator;
import org.junit.jupiter.api.Test;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

class WrittenApplicationSchemaMigratorTest {
    @Test
    void plansAllSixColumnsForLegacySchema() {
        String sql = WrittenApplicationSchemaMigrator.alterColumnsSql(Set.of());
        assertNotNull(sql);
        assertEquals(6, sql.split("ADD COLUMN ").length - 1);
    }

    @Test
    void plansOnlyMissingNullableColumnsForExistingRows() {
        String sql = WrittenApplicationSchemaMigrator.alterColumnsSql(Set.of("applicant_name", "contact_phone"));
        assertNotNull(sql);
        assertFalse(sql.contains("ADD COLUMN applicant_name"));
        assertTrue(sql.contains("ADD COLUMN organization VARCHAR(100) NULL"));
        assertTrue(sql.contains("ADD COLUMN application_reason VARCHAR(1000) NULL"));
        assertFalse(sql.toUpperCase().contains("DROP"));
    }

    @Test
    void completeSchemaDoesNotAlterAgain() {
        assertNull(WrittenApplicationSchemaMigrator.alterColumnsSql(Set.of(
                "applicant_name", "contact_phone", "organization", "activity_name",
                "participant_count", "application_reason")));
    }
}
