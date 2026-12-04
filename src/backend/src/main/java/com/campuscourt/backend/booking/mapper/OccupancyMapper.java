package com.campuscourt.backend.booking.mapper;

import org.apache.ibatis.annotations.*;
import java.time.LocalDate;

@Mapper
public interface OccupancyMapper {
    @Select("SELECT status FROM court_slot_occupancy WHERE court_id = #{courtId} AND booking_date = #{date} AND slot_id = #{slotId} FOR UPDATE")
    String lockStatus(@Param("courtId") Long courtId, @Param("date") LocalDate date, @Param("slotId") Long slotId);

    @Insert("INSERT INTO court_slot_occupancy (court_id, booking_date, slot_id, status, booking_id) VALUES (#{courtId}, #{date}, #{slotId}, 'BOOKED', #{bookingId})")
    int insertBooked(@Param("courtId") Long courtId, @Param("date") LocalDate date,
                     @Param("slotId") Long slotId, @Param("bookingId") Long bookingId);

    @Update("UPDATE court_slot_occupancy SET status = 'BOOKED', application_id = NULL, booking_id = #{bookingId} WHERE court_id = #{courtId} AND booking_date = #{date} AND slot_id = #{slotId} AND status = 'AVAILABLE' AND application_id IS NULL AND booking_id IS NULL")
    int claimAvailable(@Param("courtId") Long courtId, @Param("date") LocalDate date,
                       @Param("slotId") Long slotId, @Param("bookingId") Long bookingId);

    @Update("UPDATE court_slot_occupancy SET status = 'AVAILABLE', application_id = NULL, booking_id = NULL WHERE booking_id = #{bookingId} AND status = 'BOOKED'")
    int releaseBooked(@Param("bookingId") Long bookingId);

    @Insert("INSERT INTO court_slot_occupancy (court_id, booking_date, slot_id, status, application_id) VALUES (#{courtId}, #{date}, #{slotId}, 'LOCKED', #{applicationId})")
    int insertLocked(@Param("courtId") Long courtId, @Param("date") LocalDate date,
                     @Param("slotId") Long slotId, @Param("applicationId") Long applicationId);

    @Update("UPDATE court_slot_occupancy SET status = 'LOCKED', application_id = #{applicationId} WHERE court_id = #{courtId} AND booking_date = #{date} AND slot_id = #{slotId} AND status = 'AVAILABLE' AND booking_id IS NULL")
    int claimLock(@Param("courtId") Long courtId, @Param("date") LocalDate date,
                  @Param("slotId") Long slotId, @Param("applicationId") Long applicationId);

    @Update("UPDATE court_slot_occupancy SET status = 'AVAILABLE', application_id = NULL WHERE application_id = #{applicationId} AND status = 'LOCKED'")
    int releaseApplication(@Param("applicationId") Long applicationId);

    @Update("UPDATE court_slot_occupancy SET status = 'AVAILABLE', application_id = NULL WHERE court_id = #{courtId} AND booking_date = #{date} AND slot_id = #{slotId} AND application_id = #{applicationId} AND status = 'LOCKED'")
    int releaseApplicationSlot(@Param("courtId") Long courtId, @Param("date") LocalDate date,
                               @Param("slotId") Long slotId, @Param("applicationId") Long applicationId);

    @Select("SELECT application_id FROM court_slot_occupancy WHERE court_id = #{courtId} AND booking_date = #{date} AND slot_id = #{slotId} AND status = 'LOCKED' FOR UPDATE")
    Long lockApplicationId(@Param("courtId") Long courtId, @Param("date") LocalDate date,
                           @Param("slotId") Long slotId);

    @Update("UPDATE court_slot_occupancy SET status = 'BOOKED', booking_id = #{bookingId} WHERE court_id = #{courtId} AND booking_date = #{date} AND slot_id = #{slotId} AND status = 'LOCKED' AND application_id = #{applicationId} AND booking_id IS NULL")
    int bookLocked(@Param("courtId") Long courtId, @Param("date") LocalDate date,
                   @Param("slotId") Long slotId, @Param("applicationId") Long applicationId,
                   @Param("bookingId") Long bookingId);
}
