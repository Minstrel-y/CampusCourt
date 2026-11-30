package com.campuscourt.backend.application.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campuscourt.backend.application.entity.SpecialApplication;
import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface SpecialApplicationMapper extends BaseMapper<SpecialApplication> {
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
}
