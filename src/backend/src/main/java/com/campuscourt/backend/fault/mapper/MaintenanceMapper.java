package com.campuscourt.backend.fault.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campuscourt.backend.fault.entity.MaintenanceRecord;
import org.apache.ibatis.annotations.*;
import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface MaintenanceMapper extends BaseMapper<MaintenanceRecord> {
    @Select("SELECT * FROM maintenance_record WHERE maintenance_id = #{id} FOR UPDATE")
    MaintenanceRecord lock(@Param("id") Long id);

    @Select("""
            SELECT b.* FROM booking b JOIN slot s ON s.slot_id = b.slot_id
            WHERE b.court_id = #{courtId} AND b.status = 'CONFIRMED'
              AND TIMESTAMP(b.booking_date, s.start_time) < #{end}
              AND TIMESTAMP(b.booking_date, s.end_time) > #{start}
            ORDER BY b.booking_id FOR UPDATE
            """)
    List<com.campuscourt.backend.booking.entity.Booking> overlappingBookings(
            @Param("courtId") Long courtId, @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);

    @Select("""
            SELECT DISTINCT a.application_id FROM special_application a
            JOIN special_application_item i ON i.application_id = a.application_id
            JOIN slot s ON s.slot_id = i.slot_id
            WHERE a.status = 'PENDING' AND i.court_id = #{courtId}
              AND TIMESTAMP(i.booking_date, s.start_time) < #{end}
              AND TIMESTAMP(i.booking_date, s.end_time) > #{start}
            ORDER BY a.application_id
            """)
    List<Long> overlappingApplicationIds(@Param("courtId") Long courtId,
                                         @Param("start") LocalDateTime start,
                                         @Param("end") LocalDateTime end);

    @Insert("INSERT INTO court_slot_restriction (court_id, maintenance_id, start_at, end_at, reason, restriction_type, status) VALUES (#{courtId}, #{maintenanceId}, #{start}, #{end}, #{reason}, 'MAINTENANCE', 'ACTIVE')")
    int restrict(@Param("courtId") Long courtId, @Param("maintenanceId") Long maintenanceId,
                 @Param("start") LocalDateTime start, @Param("end") LocalDateTime end,
                 @Param("reason") String reason);

    @Update("UPDATE maintenance_record SET end_time = #{newEnd}, description = #{description} WHERE maintenance_id = #{id} AND status = 'IN_PROGRESS' AND end_time = #{oldEnd}")
    int extend(@Param("id") Long id, @Param("oldEnd") LocalDateTime oldEnd,
               @Param("newEnd") LocalDateTime newEnd, @Param("description") String description);

    @Update("UPDATE court_slot_restriction SET end_at = #{newEnd} WHERE maintenance_id = #{id} AND restriction_type = 'MAINTENANCE' AND status = 'ACTIVE' AND end_at = #{oldEnd}")
    int extendRestriction(@Param("id") Long id, @Param("oldEnd") LocalDateTime oldEnd,
                          @Param("newEnd") LocalDateTime newEnd);

    @Update("UPDATE maintenance_record SET status = 'COMPLETED', completed_at = NOW() WHERE maintenance_id = #{id} AND status = 'IN_PROGRESS'")
    int complete(@Param("id") Long id);

    @Update("UPDATE court_slot_restriction SET status = 'RELEASED' WHERE maintenance_id = #{id} AND status = 'ACTIVE'")
    int releaseRestriction(@Param("id") Long id);

    @Update("UPDATE fault_report r JOIN inspection_record i ON i.report_id = r.report_id SET r.status = 'RESOLVED' WHERE i.inspection_id = #{inspectionId} AND r.status = 'MAINTENANCE'")
    int resolveReport(@Param("inspectionId") Long inspectionId);
}
