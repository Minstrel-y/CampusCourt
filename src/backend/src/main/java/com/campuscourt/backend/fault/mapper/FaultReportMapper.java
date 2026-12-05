package com.campuscourt.backend.fault.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campuscourt.backend.fault.entity.FaultReport;
import org.apache.ibatis.annotations.*;

@Mapper
public interface FaultReportMapper extends BaseMapper<FaultReport> {
    @Select("SELECT * FROM fault_report WHERE report_id = #{id} FOR UPDATE")
    FaultReport lock(@Param("id") Long id);

    @Update("UPDATE fault_report SET status = #{next} WHERE report_id = #{id} AND status = #{current}")
    int transition(@Param("id") Long id, @Param("current") String current, @Param("next") String next);

    @Update("UPDATE fault_report SET status = 'CLOSED', admin_reason = #{reason}, reviewed_by = #{adminId}, reviewed_at = NOW() WHERE report_id = #{id} AND status = 'PENDING_ADMIN'")
    int rejectMaintenance(@Param("id") Long id, @Param("adminId") Long adminId, @Param("reason") String reason);

    @Update("UPDATE fault_report SET status = 'MAINTENANCE', reviewed_by = #{adminId}, reviewed_at = NOW() WHERE report_id = #{id} AND status = 'PENDING_ADMIN'")
    int confirmMaintenance(@Param("id") Long id, @Param("adminId") Long adminId);

    @Select("SELECT court_id FROM court WHERE court_id = #{courtId} FOR UPDATE")
    Long lockCourt(@Param("courtId") Long courtId);

    @Select("SELECT status FROM court WHERE court_id = #{courtId}")
    String courtStatus(@Param("courtId") Long courtId);

}
