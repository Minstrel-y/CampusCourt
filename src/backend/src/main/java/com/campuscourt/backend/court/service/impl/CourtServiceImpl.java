package com.campuscourt.backend.court.service.impl;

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
    public List<Court> listCourts() {
        return courtMapper.selectList(null);
    }
}
