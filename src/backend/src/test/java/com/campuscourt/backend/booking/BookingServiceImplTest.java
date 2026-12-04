package com.campuscourt.backend.booking;

import com.campuscourt.backend.auth.service.AuthService;
import com.campuscourt.backend.booking.dto.BookingRequest;
import com.campuscourt.backend.booking.entity.Booking;
import com.campuscourt.backend.booking.mapper.BookingMapper;
import com.campuscourt.backend.booking.mapper.OccupancyMapper;
import com.campuscourt.backend.booking.service.impl.BookingServiceImpl;
import com.campuscourt.backend.booking.vo.BookingDetailVO;
import com.campuscourt.backend.court.mapper.SlotAvailabilityMapper;
import com.campuscourt.backend.court.vo.SlotAvailabilityVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class BookingServiceImplTest {
    private AuthService auth;
    private BookingMapper bookings;
    private OccupancyMapper occupancies;
    private SlotAvailabilityMapper slots;
    private BookingServiceImpl service;
    private LocalDate date;

    @BeforeEach
    void setUp() {
        auth = mock(AuthService.class);
        bookings = mock(BookingMapper.class);
        occupancies = mock(OccupancyMapper.class);
        slots = mock(SlotAvailabilityMapper.class);
        service = new BookingServiceImpl(auth, bookings, occupancies, slots);
        date = LocalDate.now().plusDays(1);
        when(auth.requireRole("USER")).thenReturn(5L);
        when(bookings.lockUser(5L)).thenReturn(5L);
        when(bookings.lockNormalCourt(1L)).thenReturn(1L);
    }

    @Test
    void createsBookingAndClaimsUniqueOccupancy() {
        when(slots.list(1L, date, date.getDayOfWeek().getValue()))
                .thenReturn(List.of(slot("AVAILABLE")));
        when(bookings.insert(any(Booking.class))).thenAnswer(invocation -> {
            Booking booking = invocation.getArgument(0);
            booking.setBookingId(11L);
            return 1;
        });
        when(occupancies.insertBooked(1L, date, 2L, 11L)).thenReturn(1);
        var result = service.create(new BookingRequest(1L, date, 2L));
        assertEquals(11L, result.bookingId());
        assertEquals("CONFIRMED", result.status());
        verify(occupancies).insertBooked(1L, date, 2L, 11L);
    }

    @Test
    void dailyLimitRejectsBeforeInserting() {
        when(bookings.countNormalOnDate(5L, date)).thenReturn(1);
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.create(new BookingRequest(1L, date, 2L)));
        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verify(bookings, never()).insert(any(Booking.class));
    }

    @Test
    void occupiedSlotRejectsBeforeInserting() {
        when(slots.list(1L, date, date.getDayOfWeek().getValue()))
                .thenReturn(List.of(slot("BOOKED")));
        assertThrows(ResponseStatusException.class,
                () -> service.create(new BookingRequest(1L, date, 2L)));
        verify(bookings, never()).insert(any(Booking.class));
    }

    @Test
    void cannotCancelOtherUsersBooking() {
        Booking booking = booking();
        booking.setUserId(8L);
        when(bookings.lockBooking(11L)).thenReturn(booking);
        ResponseStatusException error = assertThrows(ResponseStatusException.class, () -> service.cancel(11L));
        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
        verify(occupancies, never()).releaseBooked(any());
    }

    @Test
    void cancellationReleasesOccupancy() {
        when(bookings.lockBooking(11L)).thenReturn(booking());
        when(slots.list(1L, date, date.getDayOfWeek().getValue()))
                .thenReturn(List.of(slot("BOOKED")));
        when(bookings.cancel(11L)).thenReturn(1);
        when(occupancies.releaseBooked(11L)).thenReturn(1);
        assertEquals("CANCELLED", service.cancel(11L).status());
        verify(occupancies).releaseBooked(11L);
    }

    @Test
    void detailReturnsNamedCourtAndTimeForCurrentUser() {
        BookingDetailVO detail = new BookingDetailVO();
        detail.setBookingId(11L);
        detail.setCourtName("一号场");
        detail.setStartTime(LocalTime.of(10, 0));
        detail.setEndTime(LocalTime.of(12, 0));
        when(bookings.detailOwned(11L, 5L)).thenReturn(detail);
        BookingDetailVO result = service.detail(11L);
        assertEquals("一号场", result.getCourtName());
        assertEquals(LocalTime.NOON, result.getEndTime());
        verify(bookings).detailOwned(11L, 5L);
    }

    @Test
    void detailHidesOtherUsersBooking() {
        assertEquals(HttpStatus.NOT_FOUND,
                assertThrows(ResponseStatusException.class, () -> service.detail(99L)).getStatusCode());
        verify(bookings).detailOwned(99L, 5L);
    }

    private SlotAvailabilityVO slot(String status) {
        SlotAvailabilityVO slot = new SlotAvailabilityVO();
        slot.setSlotId(2L);
        slot.setStartTime(LocalTime.of(10, 0));
        slot.setEndTime(LocalTime.of(12, 0));
        slot.setStatus(status);
        return slot;
    }

    private Booking booking() {
        Booking booking = new Booking();
        booking.setBookingId(11L);
        booking.setUserId(5L);
        booking.setCourtId(1L);
        booking.setSlotId(2L);
        booking.setBookingDate(date);
        booking.setStatus("CONFIRMED");
        booking.setBookingType("NORMAL");
        return booking;
    }
}
