package com.campuscourt.backend.application.service;

import com.campuscourt.backend.application.mapper.SpecialApplicationMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ApplicationExpiryJob {
    private static final Logger log = LoggerFactory.getLogger(ApplicationExpiryJob.class);
    private final SpecialApplicationMapper applications;
    private final ApplicationService service;

    public ApplicationExpiryJob(SpecialApplicationMapper applications, ApplicationService service) {
        this.applications = applications;
        this.service = service;
    }

    @Scheduled(fixedDelay = 60000)
    public void process() {
        for (Long id : applications.expiredIds()) {
            try {
                service.expire(id);
            } catch (RuntimeException e) {
                log.error("特殊申请过期处理失败：{}", id, e);
            }
        }
        for (Long id : applications.reminderIds()) {
            try {
                service.remind(id);
            } catch (RuntimeException e) {
                log.error("特殊申请提醒失败：{}", id, e);
            }
        }
    }
}
