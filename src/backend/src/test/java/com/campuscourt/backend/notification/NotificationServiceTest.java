package com.campuscourt.backend.notification;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.campuscourt.backend.auth.service.AuthService;
import com.campuscourt.backend.auth.vo.UserVO;
import com.campuscourt.backend.notification.entity.Notification;
import com.campuscourt.backend.notification.mapper.NotificationMapper;
import com.campuscourt.backend.notification.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class NotificationServiceTest {
    @Test
    void cannotReadAnotherUsersNotification() {
        AuthService auth = mock(AuthService.class);
        NotificationMapper mapper = mock(NotificationMapper.class);
        when(auth.currentUser()).thenReturn(new UserVO(1L, "student", null, "USER"));
        Notification notification = new Notification();
        notification.setUserId(2L);
        when(mapper.selectById(5L)).thenReturn(notification);
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> new NotificationService(auth, mapper).markRead(5L));
        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
        verify(mapper, never()).markRead(any(), any());
    }

    @Test
    void listsOnlyCurrentUsersMessages() {
        AuthService auth = mock(AuthService.class);
        NotificationMapper mapper = mock(NotificationMapper.class);
        when(auth.currentUser()).thenReturn(new UserVO(1L, "student", null, "USER"));
        when(mapper.selectList(any(Wrapper.class))).thenReturn(List.of());
        assertEquals(List.of(), new NotificationService(auth, mapper).mine());
        verify(mapper).selectList(any(Wrapper.class));
    }
}
