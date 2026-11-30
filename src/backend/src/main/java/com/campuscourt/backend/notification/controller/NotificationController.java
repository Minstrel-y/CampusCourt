package com.campuscourt.backend.notification.controller;

import com.campuscourt.backend.common.result.Result;
import com.campuscourt.backend.notification.entity.Notification;
import com.campuscourt.backend.notification.service.NotificationService;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
    private final NotificationService service;

    public NotificationController(NotificationService service) {
        this.service = service;
    }

    @GetMapping("/mine")
    public Result<List<Notification>> mine() {
        return Result.success(service.mine());
    }

    @PostMapping("/{id}/read")
    public Result<Void> markRead(@PathVariable Long id) {
        service.markRead(id);
        return Result.success(null);
    }
}
