package com.campuscourt.backend.notification.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campuscourt.backend.auth.service.AuthService;
import com.campuscourt.backend.notification.entity.Notification;
import com.campuscourt.backend.notification.mapper.NotificationMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@Service
public class NotificationService {
    private final AuthService auth;
    private final NotificationMapper mapper;

    public NotificationService(AuthService auth, NotificationMapper mapper) {
        this.auth = auth;
        this.mapper = mapper;
    }

    public List<Notification> mine() {
        Long userId = auth.currentUser().userId();
        return mapper.selectList(new LambdaQueryWrapper<Notification>()
                .eq(Notification::getUserId, userId)
                .orderByDesc(Notification::getCreatedAt));
    }

    public void markRead(Long id) {
        Long userId = auth.currentUser().userId();
        Notification notification = mapper.selectById(id);
        if (notification == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "通知不存在");
        if (!userId.equals(notification.getUserId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "无权查看此通知");
        }
        if (Boolean.TRUE.equals(notification.getIsRead())) return;
        mapper.markRead(id, userId);
    }
}
