package com.campuscourt.backend.court.mapper;

import com.campuscourt.backend.court.vo.SlotAvailabilityVO;
import org.apache.ibatis.annotations.*;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface SlotAvailabilityMapper {
    @Select("""
            SELECT s.slot_id, s.start_time, s.end_time,
              CASE
                -- 维修只由下面的时间限制判定；旧场地状态不可造成全天关闭。
                WHEN c.status = 'DISABLED' THEN 'COURT_CLOSED'
                WHEN NOT EXISTS (
                  SELECT 1 FROM court_opening_rule r
                  WHERE r.court_id = c.court_id AND r.weekday = #{weekday}
                    AND r.status = 'ACTIVE'
                    AND r.start_time <= s.start_time AND r.end_time >= s.end_time
                ) THEN 'NOT_OPEN'
                WHEN EXISTS (
                  SELECT 1 FROM court_slot_restriction x
                  WHERE x.court_id = c.court_id AND x.status = 'ACTIVE'
                    AND x.start_at < TIMESTAMP(#{date}, s.end_time)
                    AND x.end_at > TIMESTAMP(#{date}, s.start_time)
                ) THEN 'RESTRICTED'
                WHEN o.status = 'LOCKED' THEN 'LOCKED'
                WHEN o.status = 'BOOKED' THEN 'BOOKED'
                ELSE 'AVAILABLE'
              END AS status
            FROM court c CROSS JOIN slot s
            LEFT JOIN court_slot_occupancy o ON o.court_id = c.court_id
              AND o.booking_date = #{date} AND o.slot_id = s.slot_id
            WHERE c.court_id = #{courtId}
            ORDER BY s.start_time
            """)
    @Results({
            @Result(property = "slotId", column = "slot_id"),
            @Result(property = "startTime", column = "start_time"),
            @Result(property = "endTime", column = "end_time"),
            @Result(property = "status", column = "status")
    })
    List<SlotAvailabilityVO> list(@Param("courtId") Long courtId,
                                  @Param("date") LocalDate date,
                                  @Param("weekday") int weekday);
}
