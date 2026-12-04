package com.campuscourt.backend.application.vo;

import com.campuscourt.backend.application.entity.SpecialApplication;
import java.time.LocalDateTime;

public record ApplicationVO(Long applicationId, Long userId, String applicantName, String contactPhone,
                            String organization, String activityName, Integer participantCount,
                            String applicationReason, String status, LocalDateTime createdAt,
                            LocalDateTime expiresAt, String rejectReason) {
    public static ApplicationVO from(SpecialApplication application) {
        return new ApplicationVO(application.getApplicationId(), application.getUserId(),
                application.getApplicantName(), application.getContactPhone(), application.getOrganization(),
                application.getActivityName(), application.getParticipantCount(), application.getApplicationReason(),
                application.getStatus(), application.getCreatedAt(), application.getExpiresAt(),
                application.getRejectReason());
    }
}
