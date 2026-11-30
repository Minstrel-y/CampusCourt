package com.campuscourt.backend.application;

import com.campuscourt.backend.application.dto.ReviewRequest;
import com.campuscourt.backend.application.dto.SpecialApplicationRequest;
import com.campuscourt.backend.application.entity.SpecialApplication;
import com.campuscourt.backend.application.entity.SpecialApplicationItem;
import com.campuscourt.backend.application.mapper.SpecialApplicationItemMapper;
import com.campuscourt.backend.application.mapper.SpecialApplicationMapper;
import com.campuscourt.backend.application.service.impl.ApplicationServiceImpl;
import com.campuscourt.backend.auth.service.AuthService;
import com.campuscourt.backend.booking.dto.BookingRequest;
import com.campuscourt.backend.booking.entity.Booking;
import com.campuscourt.backend.booking.mapper.BookingMapper;
import com.campuscourt.backend.booking.mapper.OccupancyMapper;
import com.campuscourt.backend.court.mapper.SlotAvailabilityMapper;
import com.campuscourt.backend.court.vo.SlotAvailabilityVO;
import com.campuscourt.backend.notification.mapper.NotificationMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ApplicationServiceImplTest {
    private AuthService auth;
    private SpecialApplicationMapper applications;
    private SpecialApplicationItemMapper items;
    private BookingMapper bookings;
    private OccupancyMapper occupancies;
    private SlotAvailabilityMapper slots;
    private NotificationMapper notifications;
    private ApplicationServiceImpl service;
    private LocalDate date;

    @BeforeEach
    void setUp() {
        auth = mock(AuthService.class);
        applications = mock(SpecialApplicationMapper.class);
        items = mock(SpecialApplicationItemMapper.class);
        bookings = mock(BookingMapper.class);
        occupancies = mock(OccupancyMapper.class);
        slots = mock(SlotAvailabilityMapper.class);
        notifications = mock(NotificationMapper.class);
        service = new ApplicationServiceImpl(auth, applications, items, bookings, occupancies, slots, notifications);
        date = LocalDate.now().plusDays(1);
        when(auth.requireRole("USER")).thenReturn(5L);
        when(auth.requireRole("ADMIN")).thenReturn(9L);
        when(bookings.lockUser(5L)).thenReturn(5L);
        when(bookings.lockNormalCourt(1L)).thenReturn(1L);
    }

    @Test
    void submittingTwoSlotsLocksBothForOneApplication() {
        available(2L, "AVAILABLE");
        available(3L, "AVAILABLE");
        when(applications.insert(any(SpecialApplication.class))).thenAnswer(invocation -> {
            SpecialApplication application = invocation.getArgument(0);
            application.setApplicationId(20L);
            return 1;
        });
        when(occupancies.insertLocked(1L, date, 2L, 20L)).thenReturn(1);
        when(occupancies.insertLocked(1L, date, 3L, 20L)).thenReturn(1);
        var result = service.submit(new SpecialApplicationRequest(List.of(
                new BookingRequest(1L, date, 2L), new BookingRequest(1L, date, 3L))));
        assertEquals("PENDING", result.status());
        verify(occupancies).insertLocked(1L, date, 2L, 20L);
        verify(occupancies).insertLocked(1L, date, 3L, 20L);
    }

    @Test
    void anyUnavailableSlotRejectsApplicationBeforeWriting() {
        available(2L, "AVAILABLE");
        available(3L, "BOOKED");
        assertThrows(ResponseStatusException.class, () -> service.submit(new SpecialApplicationRequest(List.of(
                new BookingRequest(1L, date, 2L), new BookingRequest(1L, date, 3L)))));
        verify(applications, never()).insert(any(SpecialApplication.class));
    }

    @Test
    void rejectingReleasesAllLocks() {
        when(applications.lock(20L)).thenReturn(application());
        when(applications.review(20L, "REJECTED", 9L, "活动取消")).thenReturn(1);
        var result = service.review(20L, new ReviewRequest(false, "活动取消"));
        assertEquals("REJECTED", result.status());
        verify(occupancies).releaseApplication(20L);
        verify(bookings, never()).insert(any(Booking.class));
    }

    @Test
    void expiredApplicationCannotBeApproved() {
        SpecialApplication application = application();
        application.setExpiresAt(LocalDateTime.now().minusSeconds(1));
        when(applications.lock(20L)).thenReturn(application);
        when(applications.expire(20L)).thenReturn(1);
        assertEquals("EXPIRED", service.review(20L, new ReviewRequest(true, null)).status());
        verify(occupancies).releaseApplication(20L);
        verify(bookings, never()).insert(any(Booking.class));
    }

    private SpecialApplication application() {
        SpecialApplication application = new SpecialApplication();
        application.setApplicationId(20L);
        application.setUserId(5L);
        application.setStatus("PENDING");
        application.setExpiresAt(LocalDateTime.now().plusHours(1));
        return application;
    }

    private void available(Long slotId, String status) {
        SlotAvailabilityVO slot = new SlotAvailabilityVO();
        slot.setSlotId(slotId);
        slot.setStartTime(LocalTime.of(slotId.intValue() + 8, 0));
        slot.setEndTime(slot.getStartTime().plusHours(2));
        slot.setStatus(status);
        when(slots.list(1L, date, date.getDayOfWeek().getValue()))
                .thenAnswer(invocation -> List.of(slotFor(2L, slotId.equals(2L) ? status : "AVAILABLE"),
                        slotFor(3L, slotId.equals(3L) ? status : "AVAILABLE")));
    }

    private SlotAvailabilityVO slotFor(Long id, String status) {
        SlotAvailabilityVO slot = new SlotAvailabilityVO();
        slot.setSlotId(id);
        slot.setStartTime(LocalTime.of(id.intValue() + 8, 0));
        slot.setEndTime(slot.getStartTime().plusHours(2));
        slot.setStatus(status);
        return slot;
    }
}
