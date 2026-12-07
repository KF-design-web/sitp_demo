package com.example.sitp.progress.service.impl;

import com.example.sitp.progress.service.EnrollmentService;
import com.example.sitp.access.model.RedeemableCode;
import com.example.sitp.access.model.RedeemableCodeStatus;
import com.example.sitp.access.repository.RedeemableCodeRepository;
import com.example.sitp.course.model.Course;
import com.example.sitp.progress.model.Enrollment;
import com.example.sitp.progress.repository.EnrollmentRepository;
import com.example.sitp.user.model.User;
import com.example.sitp.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class EnrollmentServiceImpl implements EnrollmentService {

    private static final Logger log = LoggerFactory.getLogger(EnrollmentServiceImpl.class);

    private final EnrollmentRepository enrollmentRepository;
    private final RedeemableCodeRepository codeRepository;
    private final UserRepository userRepository;

    public EnrollmentServiceImpl(EnrollmentRepository enrollmentRepository,
                             RedeemableCodeRepository codeRepository,
                             UserRepository userRepository) {
        this.enrollmentRepository = enrollmentRepository;
        this.codeRepository = codeRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public Enrollment enroll(User user, Course course, RedeemableCode code, LocalDateTime accessUntil) {
        return enrollmentRepository.findByUserIdAndCourseId(user.getId(), course.getId())
                .orElseGet(() -> enrollmentRepository.save(Enrollment.builder()
                        .user(user)
                        .course(course)
                        .codeId(code == null ? null : code.getId())
                        .grantedAt(LocalDateTime.now())
                        .accessUntil(accessUntil)
                        .build()));
    }

    @Transactional
    public void enrollFromCode(RedeemableCode code) {
        if (code.getClaimant() == null || code.getRedeemedAt() == null) {
            return;
        }
        enroll(code.getClaimant(), code.getCourse(), code, accessUntil(code));
    }

    @Transactional
    public Enrollment ensureForCourse(Long userId, Course course) {
        return enrollmentRepository.findByUserIdAndCourseId(userId, course.getId())
                .orElseGet(() -> {
                    RedeemableCode grant = bestActiveGrant(userId, course);
                    User user = userRepository.findById(userId).orElse(null);
                    if (user == null) {
                        return null;
                    }
                    return enroll(user, course, grant, grant == null ? null : accessUntil(grant));
                });
    }

    @Transactional
    public int backfillFromRedeemedCodes() {
        int created = 0;
        for (RedeemableCode code : codeRepository.findAll()) {
            if (code.getClaimant() == null || code.getRedeemedAt() == null) {
                continue;
            }
            if (enrollmentRepository.findByUserIdAndCourseId(
                    code.getClaimant().getId(), code.getCourse().getId()).isPresent()) {
                continue;
            }
            enrollFromCode(code);
            created++;
        }
        if (created > 0) {
            log.info("Backfilled {} enrollment row(s) from redeemed codes.", created);
        }
        return created;
    }

    private RedeemableCode bestActiveGrant(Long userId, Course course) {
        List<RedeemableCode> exact = codeRepository
                .findByClaimantIdAndCourseIdAndStatus(userId, course.getId(), RedeemableCodeStatus.ACTIVE);
        RedeemableCode best = bestOf(exact);
        if (best != null) {
            return best;
        }
        return bestOf(codeRepository.findByClaimantIdAndStatus(userId, RedeemableCodeStatus.ACTIVE));
    }

    private RedeemableCode bestOf(List<RedeemableCode> codes) {
        RedeemableCode best = null;
        for (RedeemableCode candidate : codes) {
            if (best == null || isBetterGrant(candidate, best)) {
                best = candidate;
            }
        }
        return best;
    }

    private boolean isBetterGrant(RedeemableCode candidate, RedeemableCode current) {
        if (candidate.getValidityDays() == null) {
            return current.getValidityDays() != null;
        }
        if (current.getValidityDays() == null) {
            return false;
        }
        if (candidate.getRedeemedAt() == null) {
            return false;
        }
        if (current.getRedeemedAt() == null) {
            return true;
        }
        return candidate.getRedeemedAt().plusDays(candidate.getValidityDays())
                .isAfter(current.getRedeemedAt().plusDays(current.getValidityDays()));
    }

    private LocalDateTime accessUntil(RedeemableCode code) {
        if (code.getValidityDays() == null || code.getRedeemedAt() == null) {
            return null;
        }
        return code.getRedeemedAt().plusDays(code.getValidityDays());
    }
}
