package com.campuscourt.backend.booking;

import com.campuscourt.backend.auth.service.AuthService;
import com.campuscourt.backend.booking.entity.Booking;
import com.campuscourt.backend.booking.mapper.BookingMapper;
import com.campuscourt.backend.booking.mapper.OccupancyMapper;
import com.campuscourt.backend.booking.service.AdminBookingService;
import com.campuscourt.backend.fault.mapper.FaultReportMapper;
import com.campuscourt.backend.notification.mapper.NotificationMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AdminBookingServiceTest {
    @Test
    void cancelReleasesOccupancyAndNotifiesOwner() {
        AuthService auth = mock(AuthService.class);
        BookingMapper bookings = mock(BookingMapper.class);
        OccupancyMapper occupancies = mock(OccupancyMapper.class);
        FaultReportMapper courts = mock(FaultReportMapper.class);
        NotificationMapper notifications = mock(NotificationMapper.class);
        Booking booking = new Booking();
        booking.setBookingId(12L);
        booking.setCourtId(2L);
        booking.setUserId(5L);
        booking.setStatus("CONFIRMED");
        when(bookings.selectById(12L)).thenReturn(booking);
        when(courts.lockCourt(2L)).thenReturn(2L);
        when(bookings.lockBooking(12L)).thenReturn(booking);
        when(bookings.cancel(12L)).thenReturn(1);
        when(occupancies.releaseBooked(12L)).thenReturn(1);
        var service = new AdminBookingService(auth, bookings, occupancies, courts, notifications);
        assertEquals("CANCELLED", service.cancel(12L).status());
        verify(occupancies).releaseBooked(12L);
        verify(notifications).send(eq(5L), anyString(), anyString());
    }
}
