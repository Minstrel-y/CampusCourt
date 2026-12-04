package com.campuscourt.backend.application.service;

import com.campuscourt.backend.application.dto.SpecialApplicationRequest;
import com.campuscourt.backend.application.dto.ReviewRequest;
import com.campuscourt.backend.application.entity.SpecialApplicationItem;
import com.campuscourt.backend.application.vo.ApplicationVO;
import java.util.List;

public interface ApplicationService {
    ApplicationVO submit(SpecialApplicationRequest request);
    ApplicationVO update(Long id, SpecialApplicationRequest request);
    ApplicationVO cancel(Long id);
    ApplicationVO review(Long id, ReviewRequest request);
    List<ApplicationVO> mine();
    List<ApplicationVO> pending();
    List<SpecialApplicationItem> items(Long id);
    void expire(Long id);
    void remind(Long id);
}
