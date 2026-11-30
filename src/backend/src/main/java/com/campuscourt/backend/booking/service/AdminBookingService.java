package com.campuscourt.backend.booking.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campuscourt.backend.auth.service.AuthService;
import com.campuscourt.backend.booking.entity.Booking;
import com.campuscourt.backend.booking.mapper.BookingMapper;
import com.campuscourt.backend.booking.mapper.OccupancyMapper;
import com.campuscourt.backend.booking.vo.AdminBookingVO;
import com.campuscourt.backend.fault.mapper.FaultReportMapper;
import com.campuscourt.backend.notification.mapper.NotificationMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@Service
public class AdminBookingService {
    private final AuthService auth;
    private final BookingMapper mapper;
    private final OccupancyMapper occupancies;
    private final FaultReportMapper courts;
    private final NotificationMapper notifications;

    public AdminBookingService(AuthService auth, BookingMapper mapper, OccupancyMapper occupancies,
                               FaultReportMapper courts, NotificationMapper notifications) {
        this.auth = auth;
        this.mapper = mapper;
        this.occupancies = occupancies;
        this.courts = courts;
        this.notifications = notifications;
    }

    public List<AdminBookingVO> list() {
        auth.requireRole("ADMIN");
        return mapper.selectList(new LambdaQueryWrapper<Booking>()
                .orderByDesc(Booking::getBookingDate, Booking::getBookingId))
                .stream().map(AdminBookingVO::from).toList();
    }

    @Transactional
    public AdminBookingVO cancel(Long id) {
        auth.requireRole("ADMIN");
        Booking initial = mapper.selectById(id);
        if (initial == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "预约不存在");
        if (courts.lockCourt(initial.getCourtId()) == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "场地不存在");
        }
        Booking booking = mapper.lockBooking(id);
        if (!"CONFIRMED".equals(booking.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "预约已取消或结束");
        }
        if (mapper.cancel(id) != 1 || occupancies.releaseBooked(id) != 1) {
            throw new IllegalStateException("取消预约与释放占用不一致");
        }
        notifications.send(booking.getUserId(), "预约已取消", "管理员取消了预约 #" + id);
        booking.setStatus("CANCELLED");
        return AdminBookingVO.from(booking);
    }
}
