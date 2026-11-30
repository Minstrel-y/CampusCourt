package com.campuscourt.backend.court.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campuscourt.backend.court.entity.Court;
import com.campuscourt.backend.court.mapper.CourtMapper;
import com.campuscourt.backend.court.mapper.SlotAvailabilityMapper;
import com.campuscourt.backend.court.exception.CourtNotFoundException;
import com.campuscourt.backend.court.service.CourtService;
import com.campuscourt.backend.court.vo.SlotAvailabilityVO;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class CourtServiceImpl implements CourtService {
    private final CourtMapper courtMapper;
    private final SlotAvailabilityMapper slotAvailabilityMapper;

    public CourtServiceImpl(CourtMapper courtMapper, SlotAvailabilityMapper slotAvailabilityMapper){
        this.courtMapper = courtMapper;
        this.slotAvailabilityMapper = slotAvailabilityMapper;
    }

    @Override
    public List<Court> listCourts(String status) {
        LambdaQueryWrapper<Court> wrapper =
                new LambdaQueryWrapper<>();

        if (status != null && !status.isBlank()) {
            wrapper.eq(Court::getStatus, status);
        }

        wrapper.orderByAsc(Court::getCourtId);

        return courtMapper.selectList(wrapper);
    }

    @Override
    public Court getCourtById(Long id) {
        return courtMapper.selectById(id);
    }

    @Override
    public List<SlotAvailabilityVO> listSlots(Long courtId, LocalDate date) {
        if (date == null || date.isBefore(LocalDate.now()) || date.isAfter(LocalDate.now().plusDays(7))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "只能查询今天起未来七天的时段");
        }
        if (courtMapper.selectById(courtId) == null) {
            throw new CourtNotFoundException(courtId);
        }
        List<SlotAvailabilityVO> slots = slotAvailabilityMapper.list(courtId, date, date.getDayOfWeek().getValue());
        for (SlotAvailabilityVO slot : slots) {
            if ("AVAILABLE".equals(slot.getStatus())
                    && LocalDateTime.of(date, slot.getStartTime()).isBefore(LocalDateTime.now())) {
                slot.setStatus("PAST");
            }
        }
        return slots;
    }
}
