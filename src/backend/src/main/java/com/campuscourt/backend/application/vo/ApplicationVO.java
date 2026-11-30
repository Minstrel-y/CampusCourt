package com.campuscourt.backend.application.vo;

import com.campuscourt.backend.application.entity.SpecialApplication;
import java.time.LocalDateTime;

public record ApplicationVO(Long applicationId, String status, LocalDateTime expiresAt,
                            String rejectReason) {
    public static ApplicationVO from(SpecialApplication application) {
        return new ApplicationVO(application.getApplicationId(), application.getStatus(),
                application.getExpiresAt(), application.getRejectReason());
    }
}
