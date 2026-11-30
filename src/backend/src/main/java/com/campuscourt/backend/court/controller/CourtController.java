package com.campuscourt.backend.court.controller;

import com.campuscourt.backend.common.result.Result;
import com.campuscourt.backend.court.entity.Court;
import com.campuscourt.backend.court.exception.CourtNotFoundException;
import com.campuscourt.backend.court.service.CourtService;
import com.campuscourt.backend.court.vo.CourtVO;
import com.campuscourt.backend.court.vo.SlotAvailabilityVO;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;

@RestController
@RequestMapping("/api/courts")
public class CourtController {
    private final CourtService courtService;

    public CourtController(CourtService courtService) {
        this.courtService = courtService;
    }

    @GetMapping
    public Result<List<CourtVO>> listCourts(@RequestParam(required = false) String status) {

        List<CourtVO> courts = courtService.listCourts(status)
                .stream()
                .map(this::toVO)
                .toList();

        return Result.success(courts);
    }

    @GetMapping("/{id}")
    public Result<CourtVO> getCourt(@PathVariable Long id) {

        Court court = courtService.getCourtById(id);

        if (court == null) {
            throw new CourtNotFoundException(id);
        }

        return Result.success(toVO(court));
    }

    @GetMapping("/{id}/slots")
    public Result<List<SlotAvailabilityVO>> listSlots(
            @PathVariable Long id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return Result.success(courtService.listSlots(id, date));
    }

    private CourtVO toVO(Court court) {
        return new CourtVO(
                court.getCourtId(),
                court.getCourtName(),
                court.getLocation(),
                court.getStatus(),
                court.getDescription()
        );
    }
}
