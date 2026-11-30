package com.campuscourt.backend.booking.vo;

import com.campuscourt.backend.booking.entity.Booking;
import java.time.LocalDate;

public record BookingVO(Long bookingId, Long courtId, LocalDate bookingDate,
                        Long slotId, String status, String bookingType) {
    public static BookingVO from(Booking booking) {
        return new BookingVO(booking.getBookingId(), booking.getCourtId(), booking.getBookingDate(),
                booking.getSlotId(), booking.getStatus(), booking.getBookingType());
    }
}
