package com.campuscourt.backend.booking.controller;

import com.campuscourt.backend.booking.dto.BookingRequest;
import com.campuscourt.backend.booking.service.BookingService;
import com.campuscourt.backend.booking.vo.BookingVO;
import com.campuscourt.backend.booking.vo.BookingDetailVO;
import com.campuscourt.backend.common.result.Result;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {
    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping
    public ResponseEntity<Result<BookingVO>> create(@Valid @RequestBody BookingRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(Result.success(bookingService.create(request)));
    }

    @GetMapping("/mine")
    public Result<List<BookingVO>> mine() {
        return Result.success(bookingService.mine());
    }

    @GetMapping("/{id}")
    public Result<BookingDetailVO> detail(@PathVariable Long id) {
        return Result.success(bookingService.detail(id));
    }

    @PostMapping("/{id}/cancel")
    public Result<BookingVO> cancel(@PathVariable Long id) {
        return Result.success(bookingService.cancel(id));
    }
}
