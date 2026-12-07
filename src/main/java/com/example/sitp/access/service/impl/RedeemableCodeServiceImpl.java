package com.example.sitp.access.service.impl;

import com.example.sitp.access.service.RedeemableCodeService;
import com.example.sitp.access.dto.RedeemResponse;
import com.example.sitp.access.dto.CodeResponse;
import com.example.sitp.access.exception.CodeAlreadyUsedException;
import com.example.sitp.access.exception.CodeNotFoundException;
import com.example.sitp.access.exception.CodeRevokedException;
import com.example.sitp.access.exception.CourseAlreadyHeldException;
import com.example.sitp.access.model.RedeemableCode;
import com.example.sitp.access.model.RedeemableCodeStatus;
import com.example.sitp.access.repository.RedeemableCodeRepository;
import com.example.sitp.activity.model.ActivityAction;
import com.example.sitp.activity.model.ActivityTargetType;
import com.example.sitp.activity.service.ActivityLogger;
import com.example.sitp.common.SecureCodeGenerator;
import com.example.sitp.course.exception.CourseNotFoundException;
import com.example.sitp.course.model.Audience;
import com.example.sitp.course.model.Course;
import com.example.sitp.course.repository.CourseRepository;
import com.example.sitp.progress.service.EnrollmentService;
import com.example.sitp.user.model.AccountType;
import com.example.sitp.user.model.User;
import com.example.sitp.user.repository.UserRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Service
public class RedeemableCodeServiceImpl implements RedeemableCodeService {

    private final RedeemableCodeRepository codeRepository;
    private final CourseRepository courseRepository;
    private final SecureCodeGenerator codeGenerator;
    private final UserRepository userRepository;
    private final ActivityLogger activityLogger;
    private final EnrollmentService enrollmentService;

    public RedeemableCodeServiceImpl(RedeemableCodeRepository codeRepository,
                                  CourseRepository courseRepository,
                                  SecureCodeGenerator codeGenerator,
                                  UserRepository userRepository,
                                  ActivityLogger activityLogger,
                                  EnrollmentService enrollmentService) {
        this.codeRepository = codeRepository;
        this.courseRepository = courseRepository;
        this.codeGenerator = codeGenerator;
        this.userRepository = userRepository;
        this.activityLogger = activityLogger;
        this.enrollmentService = enrollmentService;
    }

    @Transactional
    public List<RedeemableCode> generateCodes(Long courseId, int count) {
        return generateCodes(courseId, count, null);
    }

    @Transactional
    public List<RedeemableCode> generateCodes(Long courseId, int count, Integer validityDays) {
        if (count < 1 || count > 500) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Count must be between 1 and 500.");
        }

        Course course = courseRepository.findById(courseId)
                .orElseThrow(CourseNotFoundException::new);

        Integer timeBox = validityDays;
        if (course.getTargetAudience() == Audience.INTERN) {
            if (timeBox == null || timeBox < 1 || timeBox > 3650) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Intern codes need a validity between 1 and 3650 days.");
            }
        } else {
            timeBox = null;
        }

        List<RedeemableCode> codes = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            String codeString;
            do {
                codeString = codeGenerator.generate(course.getTitle());
            } while (codeRepository.findByCode(codeString).isPresent());

            codes.add(RedeemableCode.builder()
                    .code(codeString)
                    .course(course)
                    .validityDays(timeBox)
                    .status(RedeemableCodeStatus.ACTIVE)
                    .build());
        }

        List<RedeemableCode> saved = codeRepository.saveAll(codes);
        activityLogger.record(ActivityAction.CODE_MINTED, ActivityTargetType.CODE, null,
                saved.size() + (saved.size() == 1 ? " code" : " codes"),
                course.getTitle() + " · "
                        + (timeBox == null ? "lifetime" : timeBox + " days"));
        return saved;
    }

    @Transactional(readOnly = true)
    public List<RedeemableCode> listCodes(Long courseId,
                                          RedeemableCodeStatus status,
                                          Boolean claimed,
                                          LocalDate createdFrom,
                                          LocalDate createdTo,
                                          LocalDate revokedFrom,
                                          LocalDate revokedTo,
                                          String search,
                                          String claimant,
                                          String sort) {
        if (createdFrom != null && createdTo != null && createdFrom.isAfter(createdTo)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "The created-from date must not be after the created-to date.");
        }
        if (revokedFrom != null && revokedTo != null && revokedFrom.isAfter(revokedTo)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "The revoked-from date must not be after the revoked-to date.");
        }

        boolean oldestFirst = "oldest".equalsIgnoreCase(sort == null ? "" : sort.trim());
        if (sort != null && !sort.isBlank() && !oldestFirst
                && !"newest".equalsIgnoreCase(sort.trim())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Sort must be newest or oldest.");
        }

        Specification<RedeemableCode> filter = (root, query, cb) -> {
            List<Predicate> where = new ArrayList<>();
            if (courseId != null) {
                where.add(cb.equal(root.get("course").get("id"), courseId));
            }
            if (status != null) {
                where.add(cb.equal(root.get("status"), status));
            }
            if (claimed != null) {
                where.add(claimed ? cb.isNotNull(root.get("claimant")) : cb.isNull(root.get("claimant")));
            }
            if (createdFrom != null) {
                where.add(cb.greaterThanOrEqualTo(root.get("createdAt"),
                        createdFrom.atStartOfDay()));
            }
            if (createdTo != null) {
                where.add(cb.lessThan(root.get("createdAt"),
                        createdTo.plusDays(1).atStartOfDay()));
            }
            if (revokedFrom != null) {
                where.add(cb.greaterThanOrEqualTo(root.get("revokedAt"),
                        revokedFrom.atStartOfDay()));
            }
            if (revokedTo != null) {
                where.add(cb.lessThan(root.get("revokedAt"),
                        revokedTo.plusDays(1).atStartOfDay()));
            }
            if (search != null && !search.isBlank()) {
                where.add(cb.like(cb.lower(root.get("code")),
                        "%" + search.trim().toLowerCase() + "%"));
            }
            if (claimant != null && !claimant.isBlank()) {
                where.add(cb.like(cb.lower(root.get("claimant").get("username")),
                        "%" + claimant.trim().toLowerCase() + "%"));
            }
            return cb.and(where.toArray(new Predicate[0]));
        };

        Sort order = oldestFirst
                ? Sort.by(Sort.Direction.ASC, "createdAt")
                : Sort.by(Sort.Direction.DESC, "createdAt");
        return codeRepository.findAll(filter, order);
    }

    @Transactional
    public RedeemResponse redeem(String codeString, Long userId) {
        RedeemableCode code = codeRepository.findByCode(codeString)
                .orElseThrow(CodeNotFoundException::new);

        if (code.getStatus() == RedeemableCodeStatus.REVOKED) {
            throw new CodeRevokedException();
        }

        if (code.getClaimant() != null) {
            throw new CodeAlreadyUsedException();
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                        "Not authenticated."));

        if (user.getAccountType() == AccountType.OUTSIDER
                && coversTheUsersHeldCourse(user, code.getCourse())) {
            throw new CourseAlreadyHeldException();
        }

        code.setClaimant(user);
        code.setRedeemedAt(LocalDateTime.now());

        RedeemableCode saved = codeRepository.save(code);
        enrollmentService.enrollFromCode(saved);
        activityLogger.recordAs(userId, ActivityAction.CODE_REDEEMED, ActivityTargetType.CODE,
                saved.getId(), saved.getCode(), saved.getCourse().getTitle());

        return RedeemResponse.of(
                saved.getCourse().getId(),
                saved.getCourse().getTitle(),
                computeAccessUntil(user, saved)
        );
    }

    private boolean coversTheUsersHeldCourse(User user, Course course) {
        return !codeRepository
                .findByClaimantIdAndCourseIdAndStatus(user.getId(), course.getId(),
                        RedeemableCodeStatus.ACTIVE)
                .isEmpty();
    }

    @Transactional
    public CodeResponse revoke(String codeString) {
        return revoke(codeString, activityLogger.currentUserId());
    }

    @Transactional
    public CodeResponse revoke(String codeString, Long actorId) {
        RedeemableCode code = codeRepository.findByCode(codeString)
                .orElseThrow(CodeNotFoundException::new);

        if (code.getStatus() == RedeemableCodeStatus.REVOKED) {
            throw new CodeRevokedException();
        }

        code.setStatus(RedeemableCodeStatus.REVOKED);
        code.setRevokedAt(LocalDateTime.now());
        if (actorId != null) {
            code.setRevokedBy(userRepository.findById(actorId).orElse(null));
        }
        RedeemableCode saved = codeRepository.save(code);
        activityLogger.recordAs(actorId, ActivityAction.CODE_REVOKED, ActivityTargetType.CODE,
                saved.getId(), saved.getCode(), saved.getCourse().getTitle());
        return CodeResponse.fromEntity(saved);
    }

    private String computeAccessUntil(User user, RedeemableCode code) {
        if (user.getAccountType() == AccountType.OUTSIDER || code.getValidityDays() == null) {
            return "lifetime";
        }
        LocalDateTime expiresAt = code.getRedeemedAt().plusDays(code.getValidityDays());
        long daysLeft = ChronoUnit.DAYS.between(LocalDateTime.now(), expiresAt);
        return daysLeft + " days left";
    }
}
