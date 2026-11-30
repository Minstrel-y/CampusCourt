package com.campuscourt.backend.booking.controller;

import com.campuscourt.backend.booking.service.AdminBookingService;
import com.campuscourt.backend.booking.vo.AdminBookingVO;
import com.campuscourt.backend.common.result.Result;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/admin/bookings")
public class AdminBookingController {
    private final AdminBookingService service;

    public AdminBookingController(AdminBookingService service) {
        this.service = service;
    }

    @GetMapping
    public Result<List<AdminBookingVO>> list() {
        return Result.success(service.list());
    }

    @PostMapping("/{id}/cancel")
    public Result<AdminBookingVO> cancel(@PathVariable Long id) {
        return Result.success(service.cancel(id));
    }
}
