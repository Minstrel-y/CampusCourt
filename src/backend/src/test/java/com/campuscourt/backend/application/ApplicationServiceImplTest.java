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
import jakarta.validation.Validation;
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
        when(applications.writtenFormColumnCount()).thenReturn(6);
    }

    @Test
    void submittingTwoSlotsLocksBothForOneApplication() {
        available(2L, "AVAILABLE");
        available(3L, "AVAILABLE");
        when(applications.insert(any(SpecialApplication.class))).thenAnswer(invocation -> {
            SpecialApplication application = invocation.getArgument(0);
            assertEquals(5L, application.getUserId());
            assertEquals("张同学", application.getApplicantName());
            assertEquals("13800138000", application.getContactPhone());
            assertEquals("羽毛球社", application.getOrganization());
            assertEquals("社团训练", application.getActivityName());
            assertEquals(8, application.getParticipantCount());
            assertEquals("组织社团成员进行集中训练", application.getApplicationReason());
            application.setApplicationId(20L);
            return 1;
        });
        when(occupancies.insertLocked(1L, date, 2L, 20L)).thenReturn(1);
        when(occupancies.insertLocked(1L, date, 3L, 20L)).thenReturn(1);
        var result = service.submit(request());
        assertEquals("PENDING", result.status());
        assertEquals("张同学", result.applicantName());
        assertEquals("组织社团成员进行集中训练", result.applicationReason());
        verify(occupancies).insertLocked(1L, date, 2L, 20L);
        verify(occupancies).insertLocked(1L, date, 3L, 20L);
    }

    @Test
    void anyUnavailableSlotRejectsApplicationBeforeWriting() {
        available(2L, "AVAILABLE");
        available(3L, "BOOKED");
        assertThrows(ResponseStatusException.class, () -> service.submit(request()));
        verify(applications, never()).insert(any(SpecialApplication.class));
    }

    @Test
    void writtenApplicationRequiresContactAndReason() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            var invalid = new SpecialApplicationRequest("张同学", "123", null, "社团训练", 8,
                    "太短", request().items());
            assertTrue(validator.validate(invalid).stream()
                    .anyMatch(violation -> violation.getPropertyPath().toString().equals("contactPhone")));
            assertTrue(validator.validate(invalid).stream()
                    .anyMatch(violation -> violation.getPropertyPath().toString().equals("applicationReason")));
        }
    }

    @Test
    void blankPaddedReasonIsRejectedBeforeLockingSlots() {
        var invalid = new SpecialApplicationRequest("张同学", "13800138000", null, "社团训练", 8,
                "          不足", request().items());
        assertThrows(ResponseStatusException.class, () -> service.submit(invalid));
        verify(applications, never()).insert(any(SpecialApplication.class));
    }

    @Test
    void missingWrittenFormColumnsReturnActionableErrorBeforeWriting() {
        when(applications.writtenFormColumnCount()).thenReturn(0);
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.submit(request()));
        assertEquals(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE, error.getStatusCode());
        assertTrue(error.getReason().contains("重启新版后端"));
        verify(applications, never()).insert(any(SpecialApplication.class));
    }

    @Test
    void mineUsesLegacyCompatibleQuery() {
        SpecialApplication oldApplication = application();
        when(applications.byUser(5L)).thenReturn(List.of(oldApplication));
        var result = service.mine();
        assertEquals(1, result.size());
        assertEquals(20L, result.get(0).applicationId());
        assertNull(result.get(0).applicantName());
        verify(applications, never()).selectList(any());
    }

    @Test
    void pendingUsesLegacyCompatibleQuery() {
        when(applications.pending()).thenReturn(List.of(application()));
        assertEquals(1, service.pending().size());
        verify(applications, never()).selectList(any());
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

    @Test
    void ownerCancelsPendingApplicationAndReleasesItsLocks() {
        when(bookings.lockCourt(1L)).thenReturn(1L);
        when(items.byApplication(20L)).thenReturn(List.of(item(1L, 2L), item(2L, 3L)));
        when(applications.lock(20L)).thenReturn(application());
        when(applications.cancelByUser(20L, 5L)).thenReturn(1);
        when(occupancies.releaseApplication(20L)).thenReturn(2);
        assertEquals("CANCELLED", service.cancel(20L).status());
        verify(occupancies).releaseApplication(20L);
        verify(applications).cancelByUser(20L, 5L);
    }

    @Test
    void anotherUserCannotCancelOrEditApplication() {
        SpecialApplication other = application();
        other.setUserId(6L);
        when(applications.lock(20L)).thenReturn(other);
        assertEquals(org.springframework.http.HttpStatus.NOT_FOUND,
                assertThrows(ResponseStatusException.class, () -> service.cancel(20L)).getStatusCode());
        assertEquals(org.springframework.http.HttpStatus.NOT_FOUND,
                assertThrows(ResponseStatusException.class, () -> service.update(20L, request())).getStatusCode());
        verify(occupancies, never()).releaseApplication(20L);
    }

    @Test
    void processedApplicationCannotBeCancelledAgain() {
        SpecialApplication processed = application();
        processed.setStatus("CANCELLED");
        when(applications.lock(20L)).thenReturn(processed);
        assertEquals(org.springframework.http.HttpStatus.CONFLICT,
                assertThrows(ResponseStatusException.class, () -> service.cancel(20L)).getStatusCode());
        verify(applications, never()).cancelByUser(anyLong(), anyLong());
        verify(occupancies, never()).releaseApplication(anyLong());
    }

    @Test
    void editingSlotsReleasesRemovedAndClaimsAddedInOneOperation() {
        when(bookings.lockCourt(1L)).thenReturn(1L);
        when(items.byApplication(20L)).thenReturn(List.of(item(1L, 2L), item(2L, 3L)));
        when(applications.lock(20L)).thenReturn(application());
        when(slots.list(1L, date, date.getDayOfWeek().getValue()))
                .thenReturn(List.of(slotFor(2L, "LOCKED"), slotFor(4L, "AVAILABLE")));
        when(occupancies.lockApplicationId(1L, date, 2L)).thenReturn(20L);
        when(occupancies.releaseApplicationSlot(1L, date, 3L, 20L)).thenReturn(1);
        when(items.deleteOwned(2L, 20L)).thenReturn(1);
        when(occupancies.insertLocked(1L, date, 4L, 20L)).thenReturn(1);
        when(items.insert(any(SpecialApplicationItem.class))).thenReturn(1);
        when(applications.updateWrittenForm(eq(20L), eq(5L), any())).thenReturn(1);
        var edited = new SpecialApplicationRequest("新姓名", "13800138000", null, "新活动", 6,
                "修改后的活动安排需要两个时段", List.of(new BookingRequest(1L, date, 2L), new BookingRequest(1L, date, 4L)));
        assertEquals("新活动", service.update(20L, edited).activityName());
        verify(occupancies).releaseApplicationSlot(1L, date, 3L, 20L);
        verify(items).deleteOwned(2L, 20L);
        verify(occupancies).insertLocked(1L, date, 4L, 20L);
        verify(occupancies, never()).releaseApplication(20L);
    }

    @Test
    void reviewRejectsStaleItemSnapshotAfterConcurrentEdit() {
        when(bookings.lockNormalCourt(1L)).thenReturn(1L);
        when(items.byApplication(20L)).thenReturn(List.of(item(1L, 2L)), List.of(item(2L, 3L)));
        when(applications.lock(20L)).thenReturn(application());
        assertEquals(org.springframework.http.HttpStatus.CONFLICT,
                assertThrows(ResponseStatusException.class,
                        () -> service.review(20L, new ReviewRequest(true, null))).getStatusCode());
        verify(applications, never()).review(anyLong(), anyString(), anyLong(), any());
    }

    private SpecialApplicationItem item(Long itemId, Long slotId) {
        SpecialApplicationItem item = new SpecialApplicationItem();
        item.setItemId(itemId);
        item.setApplicationId(20L);
        item.setCourtId(1L);
        item.setBookingDate(date);
        item.setSlotId(slotId);
        return item;
    }

    private SpecialApplication application() {
        SpecialApplication application = new SpecialApplication();
        application.setApplicationId(20L);
        application.setUserId(5L);
        application.setStatus("PENDING");
        application.setExpiresAt(LocalDateTime.now().plusHours(1));
        return application;
    }

    private SpecialApplicationRequest request() {
        return new SpecialApplicationRequest("张同学", "13800138000", "羽毛球社", "社团训练", 8,
                "组织社团成员进行集中训练", List.of(
                new BookingRequest(1L, date, 2L), new BookingRequest(1L, date, 3L)));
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
