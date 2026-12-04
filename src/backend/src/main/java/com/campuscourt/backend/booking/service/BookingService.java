package com.campuscourt.backend.booking.service;

import com.campuscourt.backend.booking.dto.BookingRequest;
import com.campuscourt.backend.booking.vo.BookingVO;
import com.campuscourt.backend.booking.vo.BookingDetailVO;
import java.util.List;

public interface BookingService {
    BookingVO create(BookingRequest request);
    BookingVO cancel(Long bookingId);
    List<BookingVO> mine();
    BookingDetailVO detail(Long bookingId);
}
