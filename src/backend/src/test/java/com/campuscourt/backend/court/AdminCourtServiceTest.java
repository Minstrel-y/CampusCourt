package com.campuscourt.backend.court;

import com.campuscourt.backend.auth.service.AuthService;
import com.campuscourt.backend.court.dto.OpeningRuleRequest;
import com.campuscourt.backend.court.dto.RestrictionRequest;
import com.campuscourt.backend.court.entity.CourtOpeningRule;
import com.campuscourt.backend.court.entity.CourtSlotRestriction;
import com.campuscourt.backend.court.mapper.CourtMapper;
import com.campuscourt.backend.court.mapper.OpeningRuleMapper;
import com.campuscourt.backend.court.mapper.RestrictionMapper;
import com.campuscourt.backend.court.service.AdminCourtService;
import com.campuscourt.backend.fault.mapper.FaultReportMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDateTime;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AdminCourtServiceTest {
    private AdminCourtService service;
    private OpeningRuleMapper rules;
    private RestrictionMapper restrictions;

    @BeforeEach
    void setUp() {
        AuthService auth = mock(AuthService.class);
        rules = mock(OpeningRuleMapper.class);
        restrictions = mock(RestrictionMapper.class);
        FaultReportMapper locks = mock(FaultReportMapper.class);
        when(locks.lockCourt(1L)).thenReturn(1L);
        service = new AdminCourtService(auth, mock(CourtMapper.class), rules, restrictions, locks);
    }

    @Test
    void rejectsReverseOpeningWindow() {
        assertThrows(ResponseStatusException.class, () -> service.addRule(1L,
                new OpeningRuleRequest(1, LocalTime.NOON, LocalTime.of(8, 0))));
        verify(rules, never()).insert(any(CourtOpeningRule.class));
    }

    @Test
    void rejectsReverseRestrictionWindow() {
        LocalDateTime now = LocalDateTime.now();
        assertThrows(ResponseStatusException.class, () -> service.addRestriction(1L,
                new RestrictionRequest(now.plusHours(2), now, "活动", "SPECIAL_DATE")));
        verify(restrictions, never()).insert(any(CourtSlotRestriction.class));
    }
}
