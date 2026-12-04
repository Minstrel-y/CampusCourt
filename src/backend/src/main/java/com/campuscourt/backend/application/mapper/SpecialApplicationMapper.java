package com.campuscourt.backend.application.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campuscourt.backend.application.entity.SpecialApplication;
import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface SpecialApplicationMapper extends BaseMapper<SpecialApplication> {
    @Select("""
            SELECT COUNT(*) FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'special_application'
              AND COLUMN_NAME IN ('applicant_name', 'contact_phone', 'organization',
                                  'activity_name', 'participant_count', 'application_reason')
            """)
    int writtenFormColumnCount();

    // SELECT * 兼容尚未补充申请书字段的旧库；新增字段存在时仍会映射到实体。
    @Select("SELECT * FROM special_application WHERE user_id = #{userId} ORDER BY created_at DESC, application_id DESC")
    List<SpecialApplication> byUser(@Param("userId") Long userId);

    @Select("SELECT * FROM special_application WHERE status = 'PENDING' ORDER BY expires_at ASC, application_id ASC")
    List<SpecialApplication> pending();

    @Select("SELECT * FROM special_application WHERE application_id = #{id}")
    SpecialApplication findById(@Param("id") Long id);

    @Select("SELECT * FROM special_application WHERE application_id = #{id} FOR UPDATE")
    SpecialApplication lock(@Param("id") Long id);

    @Select("SELECT application_id FROM special_application WHERE status = 'PENDING' AND expires_at <= NOW() ORDER BY application_id LIMIT 100")
    List<Long> expiredIds();

    @Select("SELECT application_id FROM special_application WHERE status = 'PENDING' AND expires_at > NOW() AND expires_at <= DATE_ADD(NOW(), INTERVAL 30 MINUTE) ORDER BY application_id LIMIT 100")
    List<Long> reminderIds();

    @Update("UPDATE special_application SET status = #{status}, reviewed_by = #{reviewer}, reviewed_at = NOW(), reject_reason = #{reason} WHERE application_id = #{id} AND status = 'PENDING'")
    int review(@Param("id") Long id, @Param("status") String status,
               @Param("reviewer") Long reviewer, @Param("reason") String reason);

    @Update("UPDATE special_application SET status = 'EXPIRED' WHERE application_id = #{id} AND status = 'PENDING'")
    int expire(@Param("id") Long id);

    @Update("UPDATE special_application SET status = 'CANCELLED' WHERE application_id = #{id} AND user_id = #{userId} AND status = 'PENDING'")
    int cancelByUser(@Param("id") Long id, @Param("userId") Long userId);

    @Update("""
            UPDATE special_application SET applicant_name = TRIM(#{request.applicantName}),
              contact_phone = #{request.contactPhone}, organization = TRIM(#{request.organization}),
              activity_name = TRIM(#{request.activityName}), participant_count = #{request.participantCount},
              application_reason = TRIM(#{request.applicationReason})
            WHERE application_id = #{id} AND user_id = #{userId} AND status = 'PENDING'
            """)
    int updateWrittenForm(@Param("id") Long id, @Param("userId") Long userId,
                          @Param("request") com.campuscourt.backend.application.dto.SpecialApplicationRequest request);
}
