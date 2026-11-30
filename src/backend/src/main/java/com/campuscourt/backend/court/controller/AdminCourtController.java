package com.campuscourt.backend.court.controller;

import com.campuscourt.backend.common.result.Result;
import com.campuscourt.backend.court.dto.CourtWriteRequest;
import com.campuscourt.backend.court.dto.OpeningRuleRequest;
import com.campuscourt.backend.court.dto.RestrictionRequest;
import com.campuscourt.backend.court.entity.Court;
import com.campuscourt.backend.court.entity.CourtOpeningRule;
import com.campuscourt.backend.court.entity.CourtSlotRestriction;
import com.campuscourt.backend.court.service.AdminCourtService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/admin/courts")
public class AdminCourtController {
    private final AdminCourtService service;

    public AdminCourtController(AdminCourtService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<Result<Court>> create(@Valid @RequestBody CourtWriteRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(Result.success(service.create(request)));
    }

    @PutMapping("/{id}")
    public Result<Court> update(@PathVariable Long id, @Valid @RequestBody CourtWriteRequest request) {
        return Result.success(service.update(id, request));
    }

    @GetMapping("/{id}/rules")
    public Result<List<CourtOpeningRule>> rules(@PathVariable Long id) {
        return Result.success(service.rules(id));
    }

    @PostMapping("/{id}/rules")
    public Result<CourtOpeningRule> addRule(@PathVariable Long id, @Valid @RequestBody OpeningRuleRequest request) {
        return Result.success(service.addRule(id, request));
    }

    @PostMapping("/rules/{id}/deactivate")
    public Result<Void> deactivateRule(@PathVariable Long id) {
        service.deactivateRule(id);
        return Result.success(null);
    }

    @GetMapping("/{id}/restrictions")
    public Result<List<CourtSlotRestriction>> restrictions(@PathVariable Long id) {
        return Result.success(service.restrictions(id));
    }

    @PostMapping("/{id}/restrictions")
    public Result<CourtSlotRestriction> addRestriction(@PathVariable Long id,
                                                       @Valid @RequestBody RestrictionRequest request) {
        return Result.success(service.addRestriction(id, request));
    }

    @PostMapping("/restrictions/{id}/release")
    public Result<Void> releaseRestriction(@PathVariable Long id) {
        service.releaseRestriction(id);
        return Result.success(null);
    }
}
