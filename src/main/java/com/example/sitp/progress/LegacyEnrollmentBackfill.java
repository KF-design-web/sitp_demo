package com.example.sitp.progress;

import com.example.sitp.progress.service.EnrollmentService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class LegacyEnrollmentBackfill {

    private static final Logger log = LoggerFactory.getLogger(LegacyEnrollmentBackfill.class);

    private final EnrollmentService enrollmentService;

    public LegacyEnrollmentBackfill(EnrollmentService enrollmentService) {
        this.enrollmentService = enrollmentService;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void backfillRedeemedCodes() {
        try {
            enrollmentService.backfillFromRedeemedCodes();
        } catch (RuntimeException ex) {
            log.warn("Could not backfill enrollments from redeemed codes; enrollment history starts fresh.", ex);
        }
    }
}
