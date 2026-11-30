package com.campuscourt.backend.fault.controller;

import com.campuscourt.backend.common.result.Result;
import com.campuscourt.backend.fault.dto.FaultReportRequest;
import com.campuscourt.backend.fault.dto.InspectionRequest;
import com.campuscourt.backend.fault.dto.MaintenanceRequest;
import com.campuscourt.backend.fault.entity.FaultReport;
import com.campuscourt.backend.fault.entity.InspectionRecord;
import com.campuscourt.backend.fault.entity.MaintenanceRecord;
import com.campuscourt.backend.fault.service.FaultService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/faults")
public class FaultController {
    private final FaultService service;

    public FaultController(FaultService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<Result<FaultReport>> report(@Valid @RequestBody FaultReportRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(Result.success(service.report(request)));
    }

    @GetMapping
    public Result<List<FaultReport>> reports() {
        return Result.success(service.reports());
    }

    @PostMapping("/{id}/inspect")
    public Result<InspectionRecord> inspect(@PathVariable Long id, @Valid @RequestBody InspectionRequest request) {
        return Result.success(service.inspect(id, request));
    }

    @GetMapping("/{id}/inspections")
    public Result<List<InspectionRecord>> inspections(@PathVariable Long id) {
        return Result.success(service.inspections(id));
    }

    @PostMapping("/maintenance")
    public Result<MaintenanceRecord> confirm(@Valid @RequestBody MaintenanceRequest request) {
        return Result.success(service.confirmMaintenance(request));
    }

    @GetMapping("/maintenance")
    public Result<List<MaintenanceRecord>> maintenances() {
        return Result.success(service.maintenances());
    }

    @PostMapping("/maintenance/{id}/complete")
    public Result<MaintenanceRecord> complete(@PathVariable Long id) {
        return Result.success(service.completeMaintenance(id));
    }
}
