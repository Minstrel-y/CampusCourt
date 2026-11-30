package com.campuscourt.backend.booking.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campuscourt.backend.booking.entity.Booking;
import org.apache.ibatis.annotations.*;
import java.time.LocalDate;

@Mapper
public interface BookingMapper extends BaseMapper<Booking> {
    @Select("SELECT user_id FROM sys_user WHERE user_id = #{userId} AND status = 'ACTIVE' FOR UPDATE")
    Long lockUser(@Param("userId") Long userId);

    @Select("SELECT court_id FROM court WHERE court_id = #{courtId} AND status = 'NORMAL' FOR UPDATE")
    Long lockNormalCourt(@Param("courtId") Long courtId);

    @Select("SELECT COUNT(*) FROM booking WHERE user_id = #{userId} AND booking_date = #{date} AND booking_type = 'NORMAL' AND status = 'CONFIRMED'")
    int countNormalOnDate(@Param("userId") Long userId, @Param("date") LocalDate date);

    @Select("SELECT * FROM booking WHERE booking_id = #{id} FOR UPDATE")
    Booking lockBooking(@Param("id") Long id);

    @Update("UPDATE booking SET status = 'CANCELLED', cancelled_at = NOW() WHERE booking_id = #{id} AND status = 'CONFIRMED'")
    int cancel(@Param("id") Long id);
}
