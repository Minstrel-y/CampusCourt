package com.campuscourt.backend.application.controller;

import com.campuscourt.backend.application.dto.SpecialApplicationRequest;
import com.campuscourt.backend.application.dto.ReviewRequest;
import com.campuscourt.backend.application.entity.SpecialApplicationItem;
import com.campuscourt.backend.application.service.ApplicationService;
import com.campuscourt.backend.application.vo.ApplicationVO;
import com.campuscourt.backend.common.result.Result;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/applications")
public class ApplicationController {
    private final ApplicationService service;

    public ApplicationController(ApplicationService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<Result<ApplicationVO>> submit(@Valid @RequestBody SpecialApplicationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(Result.success(service.submit(request)));
    }

    @GetMapping("/mine")
    public Result<List<ApplicationVO>> mine() {
        return Result.success(service.mine());
    }

    @PutMapping("/{id}")
    public Result<ApplicationVO> update(@PathVariable Long id, @Valid @RequestBody SpecialApplicationRequest request) {
        return Result.success(service.update(id, request));
    }

    @PostMapping("/{id}/cancel")
    public Result<ApplicationVO> cancel(@PathVariable Long id) {
        return Result.success(service.cancel(id));
    }

    @GetMapping("/pending")
    public Result<List<ApplicationVO>> pending() {
        return Result.success(service.pending());
    }

    @GetMapping("/{id}/items")
    public Result<List<SpecialApplicationItem>> items(@PathVariable Long id) {
        return Result.success(service.items(id));
    }

    @PostMapping("/{id}/review")
    public Result<ApplicationVO> review(@PathVariable Long id, @Valid @RequestBody ReviewRequest request) {
        return Result.success(service.review(id, request));
    }
}
