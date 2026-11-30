package com.campuscourt.backend.court.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campuscourt.backend.court.entity.Court;
import com.campuscourt.backend.court.mapper.CourtMapper;
import com.campuscourt.backend.court.service.CourtService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CourtServiceImpl implements CourtService {
    private final CourtMapper courtMapper;

    public CourtServiceImpl(CourtMapper courtMapper){
        this.courtMapper = courtMapper;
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
}
