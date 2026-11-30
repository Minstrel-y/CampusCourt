
package com.campuscourt.backend.court.service;

import com.campuscourt.backend.court.entity.Court;
import com.campuscourt.backend.court.vo.SlotAvailabilityVO;
import java.time.LocalDate;
import java.util.List;

public interface CourtService {

    List<Court> listCourts(String status);
    Court getCourtById(Long id);
    List<SlotAvailabilityVO> listSlots(Long courtId, LocalDate date);

}
