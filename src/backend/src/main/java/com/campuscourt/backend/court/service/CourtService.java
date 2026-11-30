
package com.campuscourt.backend.court.service;

import com.campuscourt.backend.court.entity.Court;
import java.util.List;

public interface CourtService {

    List<Court> listCourts(String status);
    Court getCourtById(Long id);

}
