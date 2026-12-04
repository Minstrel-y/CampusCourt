package com.campuscourt.backend.booking.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campuscourt.backend.auth.service.AuthService;
import com.campuscourt.backend.booking.dto.BookingRequest;
import com.campuscourt.backend.booking.entity.Booking;
import com.campuscourt.backend.booking.mapper.BookingMapper;
import com.campuscourt.backend.booking.mapper.OccupancyMapper;
import com.campuscourt.backend.booking.service.BookingService;
import com.campuscourt.backend.booking.vo.BookingVO;
import com.campuscourt.backend.booking.vo.BookingDetailVO;
import com.campuscourt.backend.court.mapper.SlotAvailabilityMapper;
import com.campuscourt.backend.court.vo.SlotAvailabilityVO;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class BookingServiceImpl implements BookingService {
    private static final Logger log = LoggerFactory.getLogger(BookingServiceImpl.class);
    private final AuthService authService;
    private final BookingMapper bookings;
    private final OccupancyMapper occupancies;
    private final SlotAvailabilityMapper slots;

    public BookingServiceImpl(AuthService authService, BookingMapper bookings,
                              OccupancyMapper occupancies, SlotAvailabilityMapper slots) {
        this.authService = authService;
        this.bookings = bookings;
        this.occupancies = occupancies;
        this.slots = slots;
    }

    @Override
    @Transactional
    public BookingVO create(BookingRequest request) {
        Long userId = authService.requireRole("USER");
        LocalDate today = LocalDate.now();
        if (request.bookingDate().isBefore(today) || request.bookingDate().isAfter(today.plusDays(7))) {
            throw badRequest("只能预约今天起未来七天的时段");
        }

        // 用户行锁串行化跨场地的每日上限；场地行锁串行化场地状态及同场地占用变更。
        if (bookings.lockUser(userId) == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "账号不可用");
        }
        if (bookings.lockNormalCourt(request.courtId()) == null) {
            throw conflict("场地不可预约");
        }
        if (bookings.countNormalOnDate(userId, request.bookingDate()) > 0) {
            throw conflict("当天已有普通预约；多个时段请提交特殊申请");
        }
        SlotAvailabilityVO slot = slots.list(request.courtId(), request.bookingDate(),
                request.bookingDate().getDayOfWeek().getValue()).stream()
                .filter(item -> request.slotId().equals(item.getSlotId()))
                .findFirst().orElseThrow(() -> badRequest("时段不存在"));
        if (Duration.between(slot.getStartTime(), slot.getEndTime()).toMinutes() != 120) {
            throw badRequest("普通预约仅支持标准两小时时段");
        }
        if (!LocalDateTime.of(request.bookingDate(), slot.getStartTime()).isAfter(LocalDateTime.now())) {
            throw conflict("时段已开始");
        }
        if (!"AVAILABLE".equals(slot.getStatus())) {
            throw conflict("时段不可预约：" + slot.getStatus());
        }

        Booking booking = new Booking();
        booking.setUserId(userId);
        booking.setCourtId(request.courtId());
        booking.setBookingDate(request.bookingDate());
        booking.setSlotId(request.slotId());
        booking.setStatus("CONFIRMED");
        booking.setBookingType("NORMAL");
        bookings.insert(booking);

        String status = occupancies.lockStatus(request.courtId(), request.bookingDate(), request.slotId());
        try {
            int claimed = status == null
                    ? occupancies.insertBooked(request.courtId(), request.bookingDate(), request.slotId(), booking.getBookingId())
                    : "AVAILABLE".equals(status)
                    ? occupancies.claimAvailable(request.courtId(), request.bookingDate(), request.slotId(), booking.getBookingId())
                    : 0;
            if (claimed != 1) {
                throw conflict("时段已被占用");
            }
        } catch (DuplicateKeyException e) {
            throw conflict("时段已被占用");
        }
        log.info("普通预约创建：bookingId={}, userId={}, courtId={}, date={}, slotId={}",
                booking.getBookingId(), userId, request.courtId(), request.bookingDate(), request.slotId());
        return BookingVO.from(booking);
    }

    @Override
    @Transactional
    public BookingVO cancel(Long bookingId) {
        Long userId = authService.requireRole("USER");
        Booking booking = bookings.lockBooking(bookingId);
        if (booking == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "预约不存在");
        }
        if (!userId.equals(booking.getUserId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "无权取消此预约");
        }
        if (!"CONFIRMED".equals(booking.getStatus())) {
            throw conflict("预约已取消或结束");
        }
        SlotAvailabilityVO slot = slots.list(booking.getCourtId(), booking.getBookingDate(),
                booking.getBookingDate().getDayOfWeek().getValue()).stream()
                .filter(item -> booking.getSlotId().equals(item.getSlotId()))
                .findFirst().orElseThrow(() -> new IllegalStateException("预约时段缺失"));
        if (LocalDateTime.now().isAfter(LocalDateTime.of(booking.getBookingDate(), slot.getStartTime()).minusMinutes(30))) {
            throw conflict("须在时段开始至少三十分钟前取消");
        }
        if (bookings.cancel(bookingId) != 1 || occupancies.releaseBooked(bookingId) != 1) {
            throw new IllegalStateException("取消预约与释放占用不一致");
        }
        booking.setStatus("CANCELLED");
        log.info("预约取消：bookingId={}, userId={}", bookingId, userId);
        return BookingVO.from(booking);
    }

    @Override
    public List<BookingVO> mine() {
        Long userId = authService.requireRole("USER");
        return bookings.selectList(new LambdaQueryWrapper<Booking>()
                .eq(Booking::getUserId, userId)
                .orderByDesc(Booking::getBookingDate, Booking::getBookingId))
                .stream().map(BookingVO::from).toList();
    }

    @Override
    public BookingDetailVO detail(Long bookingId) {
        Long userId = authService.requireRole("USER");
        BookingDetailVO detail = bookings.detailOwned(bookingId, userId);
        if (detail == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "预约不存在");
        return detail;
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
