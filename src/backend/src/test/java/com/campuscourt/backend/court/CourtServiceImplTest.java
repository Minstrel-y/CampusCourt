package com.campuscourt.backend.court;

import com.campuscourt.backend.court.entity.Court;
import com.campuscourt.backend.court.mapper.CourtMapper;
import com.campuscourt.backend.court.mapper.SlotAvailabilityMapper;
import com.campuscourt.backend.court.service.impl.CourtServiceImpl;
import com.campuscourt.backend.court.vo.SlotAvailabilityVO;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CourtServiceImplTest {
    @Test
    void queriesWeekdayForExistingCourt() {
        CourtMapper courts = mock(CourtMapper.class);
        SlotAvailabilityMapper slots = mock(SlotAvailabilityMapper.class);
        when(courts.selectById(1L)).thenReturn(new Court());
        LocalDate date = LocalDate.now().plusDays(1);
        when(slots.list(1L, date, date.getDayOfWeek().getValue())).thenReturn(List.of());
        assertEquals(List.of(), new CourtServiceImpl(courts, slots).listSlots(1L, date));
        verify(slots).list(1L, date, date.getDayOfWeek().getValue());
    }

    @Test
    void rejectsDatesOutsideBookingWindow() {
        CourtMapper courts = mock(CourtMapper.class);
        SlotAvailabilityMapper slots = mock(SlotAvailabilityMapper.class);
        CourtServiceImpl service = new CourtServiceImpl(courts, slots);
        assertThrows(ResponseStatusException.class, () -> service.listSlots(1L, LocalDate.now().minusDays(1)));
        assertThrows(ResponseStatusException.class, () -> service.listSlots(1L, LocalDate.now().plusDays(8)));
        verifyNoInteractions(slots);
    }
}
