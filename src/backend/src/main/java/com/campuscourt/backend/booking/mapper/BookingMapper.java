package com.campuscourt.backend.booking.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campuscourt.backend.booking.entity.Booking;
import com.campuscourt.backend.booking.vo.BookingDetailVO;
import org.apache.ibatis.annotations.*;
import java.time.LocalDate;

@Mapper
public interface BookingMapper extends BaseMapper<Booking> {
    @Select("""
            SELECT b.booking_id, b.court_id, c.court_name, c.location AS court_location,
                   b.booking_date, b.slot_id, s.start_time, s.end_time,
                   b.status, b.booking_type, b.application_id,
                   a.applicant_name, a.contact_phone, a.organization, a.activity_name,
                   a.participant_count, a.application_reason, a.created_at AS application_created_at,
                   b.created_at, b.cancelled_at
            FROM booking b
            JOIN court c ON c.court_id = b.court_id
            JOIN slot s ON s.slot_id = b.slot_id
            LEFT JOIN special_application a ON a.application_id = b.application_id
            WHERE b.booking_id = #{id} AND b.user_id = #{userId}
            """)
    @Results({
            @Result(property = "bookingId", column = "booking_id"),
            @Result(property = "courtId", column = "court_id"),
            @Result(property = "courtName", column = "court_name"),
            @Result(property = "courtLocation", column = "court_location"),
            @Result(property = "bookingDate", column = "booking_date"),
            @Result(property = "slotId", column = "slot_id"),
            @Result(property = "startTime", column = "start_time"),
            @Result(property = "endTime", column = "end_time"),
            @Result(property = "status", column = "status"),
            @Result(property = "bookingType", column = "booking_type"),
            @Result(property = "applicationId", column = "application_id"),
            @Result(property = "applicantName", column = "applicant_name"),
            @Result(property = "contactPhone", column = "contact_phone"),
            @Result(property = "organization", column = "organization"),
            @Result(property = "activityName", column = "activity_name"),
            @Result(property = "participantCount", column = "participant_count"),
            @Result(property = "applicationReason", column = "application_reason"),
            @Result(property = "applicationCreatedAt", column = "application_created_at"),
            @Result(property = "createdAt", column = "created_at"),
            @Result(property = "cancelledAt", column = "cancelled_at")
    })
    BookingDetailVO detailOwned(@Param("id") Long id, @Param("userId") Long userId);

    @Select("SELECT user_id FROM sys_user WHERE user_id = #{userId} AND status = 'ACTIVE' FOR UPDATE")
    Long lockUser(@Param("userId") Long userId);

    // 维修范围由 court_slot_restriction 判定；旧 TEMP_CLOSED/MAINTENANCE 不再全局拦截。
    @Select("SELECT court_id FROM court WHERE court_id = #{courtId} AND status <> 'DISABLED' FOR UPDATE")
    Long lockNormalCourt(@Param("courtId") Long courtId);

    @Select("SELECT court_id FROM court WHERE court_id = #{courtId} FOR UPDATE")
    Long lockCourt(@Param("courtId") Long courtId);

    @Select("SELECT COUNT(*) FROM booking WHERE user_id = #{userId} AND booking_date = #{date} AND booking_type = 'NORMAL' AND status = 'CONFIRMED'")
    int countNormalOnDate(@Param("userId") Long userId, @Param("date") LocalDate date);

    @Select("SELECT * FROM booking WHERE booking_id = #{id} FOR UPDATE")
    Booking lockBooking(@Param("id") Long id);

    @Update("UPDATE booking SET status = 'CANCELLED', cancelled_at = NOW() WHERE booking_id = #{id} AND status = 'CONFIRMED'")
    int cancel(@Param("id") Long id);
}
