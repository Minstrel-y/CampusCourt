package com.campuscourt.backend.notification.mapper;

import org.apache.ibatis.annotations.*;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campuscourt.backend.notification.entity.Notification;
import java.util.List;

@Mapper
public interface NotificationMapper extends BaseMapper<Notification> {
    @Insert("INSERT INTO notification (user_id, title, content) VALUES (#{userId}, #{title}, #{content})")
    int send(@Param("userId") Long userId, @Param("title") String title, @Param("content") String content);

    @Select("SELECT user_id FROM sys_user WHERE role = 'ADMIN' AND status = 'ACTIVE'")
    List<Long> adminIds();

    @Select("SELECT user_id FROM sys_user WHERE role = 'INSPECTOR' AND status = 'ACTIVE'")
    List<Long> inspectorIds();

    @Select("SELECT COUNT(*) FROM notification WHERE user_id = #{userId} AND title = #{title} AND content = #{content}")
    int countExact(@Param("userId") Long userId, @Param("title") String title, @Param("content") String content);

    @Update("UPDATE notification SET is_read = TRUE WHERE notification_id = #{id} AND user_id = #{userId} AND is_read = FALSE")
    int markRead(@Param("id") Long id, @Param("userId") Long userId);
}
