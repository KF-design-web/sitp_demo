package com.example.sitp.course;

import com.example.sitp.course.service.CourseService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Stamps courses decided before reviewed_at existed. Runs at boot, not as a one-off script, so a
 * restored or re-seeded database gets the same treatment as the current one.
 */
@Component
public class LegacyReviewBackfill {

    private static final Logger log = LoggerFactory.getLogger(LegacyReviewBackfill.class);

    private final CourseService courseService;

    public LegacyReviewBackfill(CourseService courseService) {
        this.courseService = courseService;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void stampLegacyDecisions() {
        try {
            courseService.backfillLegacyReviewedAt();
        } catch (RuntimeException ex) {
            log.warn("Could not backfill reviewed_at for legacy courses; the review history stays as is.", ex);
        }
    }
}
