package com.campuscourt.backend.booking.vo;

import com.campuscourt.backend.booking.entity.Booking;
import java.time.LocalDate;

public record AdminBookingVO(Long bookingId, Long userId, Long courtId,
                             LocalDate bookingDate, Long slotId, String status, String bookingType) {
    public static AdminBookingVO from(Booking booking) {
        return new AdminBookingVO(booking.getBookingId(), booking.getUserId(), booking.getCourtId(),
                booking.getBookingDate(), booking.getSlotId(), booking.getStatus(), booking.getBookingType());
    }
}
