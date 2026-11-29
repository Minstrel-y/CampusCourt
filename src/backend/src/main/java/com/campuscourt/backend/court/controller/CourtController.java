package com.campuscourt.backend.court.controller;

import com.campuscourt.backend.common.result.Result;
import com.campuscourt.backend.court.entity.Court;
import com.campuscourt.backend.court.service.CourtService;
import com.campuscourt.backend.court.vo.CourtVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/courts")
public class CourtController {
    private final CourtService courtService;

    public CourtController(CourtService courtService){
        this.courtService = courtService;
    }

    @GetMapping
    public Result<List<CourtVO>> listCourt() {
        List<Court> courts = courtService.listCourts();

        List<CourtVO> result = courts.stream()
                .map(court -> new CourtVO(
                        court.getCourtId(),
                        court.getCourtName(),
                        court.getLocation(),
                        court.getStatus(),
                        court.getDescription()
                ))
                .toList();

        return Result.success(result);
    }
}
