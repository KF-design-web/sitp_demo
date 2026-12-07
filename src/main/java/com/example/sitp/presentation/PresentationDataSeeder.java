package com.example.sitp.presentation;

import com.example.sitp.access.model.RedeemableCode;
import com.example.sitp.access.model.RedeemableCodeStatus;
import com.example.sitp.access.repository.RedeemableCodeRepository;
import com.example.sitp.certificate.model.Certificate;
import com.example.sitp.certificate.model.CertificateLogoMode;
import com.example.sitp.certificate.repository.CertificateRepository;
import com.example.sitp.course.model.Audience;
import com.example.sitp.course.model.Category;
import com.example.sitp.course.model.Chapter;
import com.example.sitp.course.model.Course;
import com.example.sitp.course.model.CourseStatus;
import com.example.sitp.course.repository.CategoryRepository;
import com.example.sitp.course.repository.ChapterRepository;
import com.example.sitp.course.repository.CourseRepository;
import com.example.sitp.exam.model.Exam;
import com.example.sitp.exam.model.ExamAnswer;
import com.example.sitp.exam.model.ExamAttempt;
import com.example.sitp.exam.model.ExamAttemptOption;
import com.example.sitp.exam.model.ExamAttemptQuestion;
import com.example.sitp.exam.model.ExamAttemptStatus;
import com.example.sitp.exam.model.ExamOption;
import com.example.sitp.exam.model.ExamQuestion;
import com.example.sitp.exam.repository.ExamAnswerRepository;
import com.example.sitp.exam.repository.ExamAttemptOptionRepository;
import com.example.sitp.exam.repository.ExamAttemptQuestionRepository;
import com.example.sitp.exam.repository.ExamAttemptRepository;
import com.example.sitp.exam.repository.ExamOptionRepository;
import com.example.sitp.exam.repository.ExamQuestionRepository;
import com.example.sitp.exam.repository.ExamRepository;
import com.example.sitp.progress.model.ChapterProgress;
import com.example.sitp.progress.model.Enrollment;
import com.example.sitp.progress.model.ProgressStatus;
import com.example.sitp.progress.repository.ChapterProgressRepository;
import com.example.sitp.progress.repository.EnrollmentRepository;
import com.example.sitp.quiz.model.QuestionType;
import com.example.sitp.quiz.model.Quiz;
import com.example.sitp.quiz.model.QuizAnswer;
import com.example.sitp.quiz.model.QuizAttempt;
import com.example.sitp.quiz.model.QuizOption;
import com.example.sitp.quiz.model.QuizQuestion;
import com.example.sitp.quiz.repository.QuizAnswerRepository;
import com.example.sitp.quiz.repository.QuizAttemptRepository;
import com.example.sitp.quiz.repository.QuizOptionRepository;
import com.example.sitp.quiz.repository.QuizQuestionRepository;
import com.example.sitp.quiz.repository.QuizRepository;
import com.example.sitp.rating.model.CourseRating;
import com.example.sitp.rating.repository.CourseRatingRepository;
import com.example.sitp.user.model.AccountType;
import com.example.sitp.user.model.Role;
import com.example.sitp.user.model.User;
import com.example.sitp.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Component
@ConditionalOnProperty(prefix = "app.presentation", name = "seed", havingValue = "true")
public class PresentationDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(PresentationDataSeeder.class);

    private static final String COURSE_TITLE = "Port Logistics & Freight Operations";
    private static final String TRAINER_EMAIL = "trainer@sitp.cm";
    private static final String DEMO_PASSWORD = "Demo1234!";
    private static final String[] CHAPTER_TITLES = {
            "The container journey: booking to terminal",
            "Bills of lading and the documents that rule freight",
            "Customs walks: declaration to release"
    };
    private static final String[] QUIZ_TITLES = {
            "Container journey checkpoint",
            "Freight documents checkpoint",
            "Customs release checkpoint"
    };
    private static final String EXAM_TITLE = "Port Logistics Final Exam";

    private final UserRepository userRepository;
    private final CourseRepository courseRepository;
    private final ChapterRepository chapterRepository;
    private final CategoryRepository categoryRepository;
    private final QuizRepository quizRepository;
    private final QuizQuestionRepository quizQuestionRepository;
    private final QuizOptionRepository quizOptionRepository;
    private final QuizAttemptRepository quizAttemptRepository;
    private final QuizAnswerRepository quizAnswerRepository;
    private final ExamRepository examRepository;
    private final ExamQuestionRepository examQuestionRepository;
    private final ExamOptionRepository examOptionRepository;
    private final ExamAttemptRepository examAttemptRepository;
    private final ExamAttemptQuestionRepository examAttemptQuestionRepository;
    private final ExamAttemptOptionRepository examAttemptOptionRepository;
    private final ExamAnswerRepository examAnswerRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final ChapterProgressRepository chapterProgressRepository;
    private final RedeemableCodeRepository redeemableCodeRepository;
    private final CertificateRepository certificateRepository;
    private final CourseRatingRepository courseRatingRepository;
    private final PasswordEncoder passwordEncoder;

    public PresentationDataSeeder(UserRepository userRepository,
                                  CourseRepository courseRepository,
                                  ChapterRepository chapterRepository,
                                  CategoryRepository categoryRepository,
                                  QuizRepository quizRepository,
                                  QuizQuestionRepository quizQuestionRepository,
                                  QuizOptionRepository quizOptionRepository,
                                  QuizAttemptRepository quizAttemptRepository,
                                  QuizAnswerRepository quizAnswerRepository,
                                  ExamRepository examRepository,
                                  ExamQuestionRepository examQuestionRepository,
                                  ExamOptionRepository examOptionRepository,
                                  ExamAttemptRepository examAttemptRepository,
                                  ExamAttemptQuestionRepository examAttemptQuestionRepository,
                                  ExamAttemptOptionRepository examAttemptOptionRepository,
                                  ExamAnswerRepository examAnswerRepository,
                                  EnrollmentRepository enrollmentRepository,
                                  ChapterProgressRepository chapterProgressRepository,
                                  RedeemableCodeRepository redeemableCodeRepository,
                                  CertificateRepository certificateRepository,
                                  CourseRatingRepository courseRatingRepository,
                                  PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.courseRepository = courseRepository;
        this.chapterRepository = chapterRepository;
        this.categoryRepository = categoryRepository;
        this.quizRepository = quizRepository;
        this.quizQuestionRepository = quizQuestionRepository;
        this.quizOptionRepository = quizOptionRepository;
        this.quizAttemptRepository = quizAttemptRepository;
        this.quizAnswerRepository = quizAnswerRepository;
        this.examRepository = examRepository;
        this.examQuestionRepository = examQuestionRepository;
        this.examOptionRepository = examOptionRepository;
        this.examAttemptRepository = examAttemptRepository;
        this.examAttemptQuestionRepository = examAttemptQuestionRepository;
        this.examAttemptOptionRepository = examAttemptOptionRepository;
        this.examAnswerRepository = examAnswerRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.chapterProgressRepository = chapterProgressRepository;
        this.redeemableCodeRepository = redeemableCodeRepository;
        this.certificateRepository = certificateRepository;
        this.courseRatingRepository = courseRatingRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        LocalDateTime now = LocalDateTime.now();
        User trainer = ensureTrainer(now);
        Course course = ensureCourse(trainer, now);
        List<Chapter> chapters = ensureChapters(course);

        List<Quiz> quizzes = new ArrayList<>();
        for (int i = 0; i < QUIZ_TITLES.length; i++) {
            quizzes.add(ensureQuiz(chapters.get(i), i, now));
        }
        Exam exam = ensureExam(course, now);

        for (LearnerSpec spec : learnerSpecs()) {
            User learner = ensureLearner(spec, now);
            if (learner == null) {
                log.warn("Could not prepare learner {}; skipping.", spec.email());
                continue;
            }

            ensureEnrollment(course, learner, now);
            LocalDateTime activity = now.minusDays(spec.activityDaysAgo());

            for (int i = 0; i < chapters.size(); i++) {
                ensureProgress(learner, chapters.get(i), i, spec.completedChapters(), activity);
            }

            for (int i = 0; i < quizzes.size(); i++) {
                Quiz quiz = quizzes.get(i);
                if (quiz != null) {
                    seedQuizAttempt(quiz, learner, spec.quizPercents()[i],
                            activity.minusDays(3 - i));
                }
            }

            if (exam != null) {
                seedExamAttempt(exam, learner, spec.examPercent(), activity);
            }

            if (spec.issueCertificate()) {
                ensureCertificate(course, learner, spec, activity.plusDays(1));
            }

            ensureRating(course, learner, spec, activity.minusDays(1));
        }

        log.info("Presentation seed ready: course '{}', {} chapters, {} quizzes, exam='{}', {} learners.",
                course.getTitle(),
                chapters.size(),
                quizzes.stream().filter(item -> item != null).count(),
                exam == null ? "skipped" : exam.getTitle(),
                learnerSpecs().size());
    }

    private User ensureTrainer(LocalDateTime now) {
        User trainer = userRepository.findByEmail(TRAINER_EMAIL)
                .orElseGet(() -> userRepository.findByRole(Role.TRAINER).stream()
                        .findFirst()
                        .orElse(null));
        if (trainer != null) {
            if (trainer.getRole() != Role.TRAINER) {
                trainer.setRole(Role.TRAINER);
            }
            if (!trainer.isEnabled()) {
                trainer.setEnabled(true);
            }
            return userRepository.save(trainer);
        }
        return userRepository.save(User.builder()
                .email("presentation.trainer@sitp.example")
                .username("presentation_trainer")
                .passwordHash(passwordEncoder.encode(DEMO_PASSWORD))
                .role(Role.TRAINER)
                .accountType(AccountType.OUTSIDER)
                .firstName("Samuel")
                .lastName("Njoya")
                .country("Cameroon")
                .bio("Presentation trainer account for the SITP demo.")
                .enabled(true)
                .build());
    }

    private Course ensureCourse(User trainer, LocalDateTime now) {
        Course course = courseRepository.findAll().stream()
                .filter(item -> COURSE_TITLE.equalsIgnoreCase(item.getTitle()))
                .findFirst()
                .orElse(null);
        if (course == null) {
            Category category = categoryRepository.findBySlugIgnoreCase("business").orElse(null);
            course = courseRepository.save(Course.builder()
                    .title(COURSE_TITLE)
                    .description("A presentation cohort through the container journey, freight documents and customs release. "
                            + "Built around the work teams do every day at the port.")
                    .labels("port, logistics, freight, customs, shipping")
                    .price(new BigDecimal("500000.00"))
                    .targetAudience(Audience.OUTSIDER)
                    .status(CourseStatus.APPROVED)
                    .trainer(trainer)
                    .category(category)
                    .createdAt(now.minusDays(40))
                    .reviewedAt(now.minusDays(35))
                    .build());
        } else {
            if (course.getTrainer() == null) {
                course.setTrainer(trainer);
            }
            if (course.getStatus() == null) {
                course.setStatus(CourseStatus.APPROVED);
            }
            if (course.getReviewedAt() == null) {
                course.setReviewedAt(now.minusDays(35));
            }
            course = courseRepository.save(course);
        }
        return course;
    }

    private List<Chapter> ensureChapters(Course course) {
        List<Chapter> chapters = new ArrayList<>(
                chapterRepository.findByCourseIdOrderByPositionAsc(course.getId()));
        if (chapters.size() >= CHAPTER_TITLES.length) {
            return chapters.subList(0, CHAPTER_TITLES.length);
        }
        for (int i = chapters.size(); i < CHAPTER_TITLES.length; i++) {
            chapters.add(chapterRepository.save(Chapter.builder()
                    .course(course)
                    .title(CHAPTER_TITLES[i])
                    .description("Presentation chapter " + (i + 1) + " for " + COURSE_TITLE + ".")
                    .labels("port, logistics, presentation")
                    .position(i + 1)
                    .build()));
        }
        return chapters;
    }

    private Quiz ensureQuiz(Chapter chapter, int index, LocalDateTime now) {
        Quiz quiz = quizRepository.findByChapterId(chapter.getId()).orElse(null);
        String title = QUIZ_TITLES[index];
        if (quiz == null) {
            quiz = quizRepository.save(Quiz.builder()
                    .chapter(chapter)
                    .title(title)
                    .passPercent(70)
                    .createdAt(now.minusDays(30))
                    .updatedAt(now.minusDays(30))
                    .build());
        } else if (!title.equals(quiz.getTitle())) {
            log.warn("Chapter {} already has quiz '{}'; presentation quiz was not created.",
                    chapter.getId(), quiz.getTitle());
            return null;
        }

        if (quizQuestionRepository.findByQuizIdOrderByPositionAsc(quiz.getId()).isEmpty()) {
            createQuizQuestions(quiz, quizBanks().get(index));
        }
        return quiz;
    }

    private void createQuizQuestions(Quiz quiz, List<QuestionSpec> specs) {
        int position = 1;
        for (QuestionSpec spec : specs) {
            QuizQuestion question = quizQuestionRepository.save(QuizQuestion.builder()
                    .quiz(quiz)
                    .prompt(spec.prompt())
                    .type(QuestionType.SINGLE_CHOICE)
                    .position(position++)
                    .build());
            int optionPosition = 1;
            for (OptionSpec option : spec.options()) {
                quizOptionRepository.save(QuizOption.builder()
                        .question(question)
                        .text(option.text())
                        .correct(option.correct())
                        .position(optionPosition++)
                        .build());
            }
        }
    }

    private Exam ensureExam(Course course, LocalDateTime now) {
        Exam exam = examRepository.findByCourseId(course.getId()).orElse(null);
        if (exam == null) {
            exam = examRepository.save(Exam.builder()
                    .course(course)
                    .title(EXAM_TITLE)
                    .questionCount(10)
                    .passPercent(70)
                    .timeLimitMinutes(45)
                    .maxAttempts(2)
                    .cooldownDays(0)
                    .randomise(false)
                    .version(1)
                    .createdAt(now.minusDays(30))
                    .updatedAt(now.minusDays(30))
                    .build());
        } else if (!EXAM_TITLE.equals(exam.getTitle())) {
            log.warn("Course {} already has exam '{}'; presentation exam was not created.",
                    course.getId(), exam.getTitle());
            return null;
        }

        if (examQuestionRepository.findByExamIdOrderByPositionAsc(exam.getId()).isEmpty()) {
            createExamQuestions(exam, examBank());
        }
        return exam;
    }

    private void createExamQuestions(Exam exam, List<QuestionSpec> specs) {
        int position = 1;
        for (QuestionSpec spec : specs) {
            ExamQuestion question = examQuestionRepository.save(ExamQuestion.builder()
                    .exam(exam)
                    .prompt(spec.prompt())
                    .type(QuestionType.SINGLE_CHOICE)
                    .position(position++)
                    .build());
            int optionPosition = 1;
            for (OptionSpec option : spec.options()) {
                examOptionRepository.save(ExamOption.builder()
                        .question(question)
                        .text(option.text())
                        .correct(option.correct())
                        .position(optionPosition++)
                        .build());
            }
        }
    }

    private User ensureLearner(LearnerSpec spec, LocalDateTime now) {
        Optional<User> existing = userRepository.findByEmail(spec.email());
        if (existing.isEmpty()) {
            existing = userRepository.findByUsername(spec.username());
        }
        if (existing.isPresent()) {
            User user = existing.get();
            if (user.getRole() == Role.TRAINEE || user.getRole() == Role.BOSS) {
                return user;
            }
            log.warn("User {} exists with role {}; skipping learner seed.",
                    spec.email(), user.getRole());
            return null;
        }
        return userRepository.save(User.builder()
                .email(spec.email())
                .username(spec.username())
                .passwordHash(passwordEncoder.encode(DEMO_PASSWORD))
                .role(Role.TRAINEE)
                .accountType(AccountType.OUTSIDER)
                .firstName(spec.firstName())
                .lastName(spec.lastName())
                .country("Cameroon")
                .bio("Presentation learner account for the SITP demo.")
                .enabled(true)
                .build());
    }

    private void ensureEnrollment(Course course, User learner, LocalDateTime now) {
        RedeemableCode code = ensureActiveCode(course, learner, now);
        Enrollment enrollment = enrollmentRepository
                .findByUserIdAndCourseId(learner.getId(), course.getId())
                .orElse(null);
        if (enrollment == null) {
            enrollmentRepository.save(Enrollment.builder()
                    .user(learner)
                    .course(course)
                    .codeId(code.getId())
                    .grantedAt(now.minusDays(20))
                    .build());
        } else if (enrollment.getCodeId() == null) {
            enrollment.setCodeId(code.getId());
            enrollmentRepository.save(enrollment);
        }
    }

    private RedeemableCode ensureActiveCode(Course course, User learner, LocalDateTime now) {
        List<RedeemableCode> active = redeemableCodeRepository
                .findByClaimantIdAndCourseIdAndStatus(
                        learner.getId(), course.getId(), RedeemableCodeStatus.ACTIVE);
        if (!active.isEmpty()) {
            return active.get(0);
        }
        String base = "POR-DEMO-" + String.format("%04d", learner.getId());
        String code = base;
        int suffix = 1;
        while (redeemableCodeRepository.findByCode(code).isPresent()) {
            code = base + "-" + suffix++;
        }
        return redeemableCodeRepository.save(RedeemableCode.builder()
                .code(code)
                .course(course)
                .claimant(learner)
                .status(RedeemableCodeStatus.ACTIVE)
                .redeemedAt(now.minusDays(20))
                .build());
    }

    private void ensureProgress(User learner,
                                Chapter chapter,
                                int index,
                                int completedChapters,
                                LocalDateTime activity) {
        if (chapterProgressRepository.findByUserIdAndChapterId(learner.getId(), chapter.getId())
                .isPresent()) {
            return;
        }
        ProgressStatus status;
        int positionSeconds;
        if (index < completedChapters) {
            status = ProgressStatus.COMPLETED;
            positionSeconds = 600;
        } else if (index == completedChapters) {
            status = ProgressStatus.IN_PROGRESS;
            positionSeconds = 180;
        } else {
            status = ProgressStatus.NOT_STARTED;
            positionSeconds = 0;
        }
        LocalDateTime watchedAt = status == ProgressStatus.NOT_STARTED
                ? null
                : activity.minusDays(1).plusHours(index);
        chapterProgressRepository.save(ChapterProgress.builder()
                .user(learner)
                .chapter(chapter)
                .status(status)
                .positionSeconds(positionSeconds)
                .lastWatchedAt(watchedAt)
                .build());
    }

    private void seedQuizAttempt(Quiz quiz, User learner, int targetPercent, LocalDateTime when) {
        if (!quizAttemptRepository
                .findByUserIdAndQuizIdOrderBySubmittedAtAsc(learner.getId(), quiz.getId())
                .isEmpty()) {
            return;
        }
        List<QuizQuestion> questions = quizQuestionRepository
                .findByQuizIdOrderByPositionAsc(quiz.getId());
        int targetCorrect = targetCorrect(questions.size(), targetPercent);
        int correctCount = 0;
        List<QuizAnswer> answers = new ArrayList<>();

        for (int i = 0; i < questions.size(); i++) {
            QuizQuestion question = questions.get(i);
            List<QuizOption> options = quizOptionRepository
                    .findByQuestionIdOrderByPositionAsc(question.getId());
            List<Long> correctIds = options.stream()
                    .filter(QuizOption::isCorrect)
                    .map(QuizOption::getId)
                    .toList();
            List<Long> selected = i < targetCorrect
                    ? correctIds
                    : options.stream()
                            .filter(option -> !option.isCorrect())
                            .map(QuizOption::getId)
                            .limit(1)
                            .toList();
            boolean correct = !selected.isEmpty()
                    && new LinkedHashSet<>(selected).equals(new LinkedHashSet<>(correctIds));
            if (correct) {
                correctCount++;
            }
            answers.add(QuizAnswer.builder()
                    .questionId(question.getId())
                    .selectedOptionIds(csv(selected))
                    .correct(correct)
                    .build());
        }

        int score = percent(correctCount, questions.size());
        QuizAttempt attempt = quizAttemptRepository.save(QuizAttempt.builder()
                .quiz(quiz)
                .user(learner)
                .scorePercent(score)
                .correctCount(correctCount)
                .questionCount(questions.size())
                .passed(score >= quiz.getPassPercent())
                .graded(true)
                .startedAt(when.minusMinutes(10))
                .submittedAt(when)
                .build());
        for (QuizAnswer answer : answers) {
            answer.setAttempt(attempt);
            quizAnswerRepository.save(answer);
        }
    }

    private void seedExamAttempt(Exam exam, User learner, int targetPercent, LocalDateTime when) {
        if (!examAttemptRepository
                .findByExamIdAndUserIdOrderByAttemptNumberAsc(exam.getId(), learner.getId())
                .isEmpty()) {
            return;
        }
        List<ExamQuestion> bank = examQuestionRepository
                .findByExamIdOrderByPositionAsc(exam.getId());
        List<ExamQuestion> drawn = bank.subList(0, Math.min(exam.getQuestionCount(), bank.size()));
        int targetCorrect = targetCorrect(drawn.size(), targetPercent);
        int correctCount = 0;

        ExamAttempt attempt = examAttemptRepository.save(ExamAttempt.builder()
                .exam(exam)
                .user(learner)
                .attemptNumber(1)
                .cycleNumber(1)
                .examVersion(exam.getVersion())
                .status(ExamAttemptStatus.SUBMITTED)
                .questionCount(drawn.size())
                .correctCount(0)
                .scorePercent(0)
                .passed(false)
                .late(false)
                .startedAt(when.minusMinutes(10))
                .expiresAt(when.plusMinutes(exam.getTimeLimitMinutes()))
                .submittedAt(when)
                .build());

        for (int i = 0; i < drawn.size(); i++) {
            ExamQuestion question = drawn.get(i);
            ExamAttemptQuestion snapshot = examAttemptQuestionRepository.save(
                    ExamAttemptQuestion.builder()
                            .attempt(attempt)
                            .sourceQuestionId(question.getId())
                            .prompt(question.getPrompt())
                            .type(question.getType())
                            .position(question.getPosition())
                            .build());

            List<ExamOption> options = examOptionRepository
                    .findByQuestionIdOrderByPositionAsc(question.getId());
            List<ExamAttemptOption> savedOptions = new ArrayList<>();
            for (ExamOption option : options) {
                savedOptions.add(examAttemptOptionRepository.save(ExamAttemptOption.builder()
                        .attemptQuestion(snapshot)
                        .sourceOptionId(option.getId())
                        .text(option.getText())
                        .correct(option.isCorrect())
                        .position(option.getPosition())
                        .build()));
            }

            List<Long> correctIds = savedOptions.stream()
                    .filter(ExamAttemptOption::isCorrect)
                    .map(ExamAttemptOption::getId)
                    .toList();
            List<Long> selected = i < targetCorrect
                    ? correctIds
                    : savedOptions.stream()
                            .filter(option -> !option.isCorrect())
                            .map(ExamAttemptOption::getId)
                            .limit(1)
                            .toList();
            boolean correct = !selected.isEmpty()
                    && new LinkedHashSet<>(selected).equals(new LinkedHashSet<>(correctIds));
            if (correct) {
                correctCount++;
            }

            examAnswerRepository.save(ExamAnswer.builder()
                    .attemptQuestion(snapshot)
                    .selectedOptionIds(csv(selected))
                    .correct(correct)
                    .build());
        }

        int score = percent(correctCount, drawn.size());
        attempt.setCorrectCount(correctCount);
        attempt.setScorePercent(score);
        attempt.setPassed(score >= exam.getPassPercent());
        examAttemptRepository.save(attempt);
    }

    private void ensureCertificate(Course course,
                                   User learner,
                                   LearnerSpec spec,
                                   LocalDateTime issuedAt) {
        if (certificateRepository.findByHolderIdAndCourseId(learner.getId(), course.getId())
                .isPresent()) {
            return;
        }
        double quizAverage = average(spec.quizPercents());
        double finalGrade = round1(0.4 * quizAverage + 0.6 * spec.examPercent());
        String serial = spec.certificateSerial();
        if (serial == null || certificateRepository.findBySerial(serial).isPresent()) {
            serial = "SITP-2026-000" + String.format("%03d", learner.getId() % 1000);
        }
        if (certificateRepository.findBySerial(serial).isPresent()) {
            serial = "SITP-DEMO-" + String.format("%04d", learner.getId());
        }
        if (certificateRepository.findBySerial(serial).isPresent()) {
            log.warn("Certificate serial collision for learner {}; skipping certificate.",
                    learner.getId());
            return;
        }
        certificateRepository.save(Certificate.builder()
                .serial(serial)
                .holder(learner)
                .course(course)
                .courseTitle(course.getTitle())
                .issuedAt(issuedAt)
                .issuedByName("SITP Academic Office")
                .institutionLine("SITP · Servoo Infinity")
                .certificateTitle("Certificate of Completion")
                .signatoryName("SITP Director")
                .signatoryTitle("Director of Field Training")
                .footerNote("This certificate can be verified online at SITP.")
                .logoMode(CertificateLogoMode.BOTH)
                .finalGradePercent(finalGrade)
                .examPercent((double) spec.examPercent())
                .quizAveragePercent(quizAverage)
                .requirementPercent(70)
                .issuedByOverride(false)
                .build());
    }

    private void ensureRating(Course course, User learner, LearnerSpec spec, LocalDateTime when) {
        if (courseRatingRepository.findByUserIdAndCourseId(learner.getId(), course.getId())
                .isPresent()) {
            return;
        }
        courseRatingRepository.save(CourseRating.builder()
                .user(learner)
                .course(course)
                .stars(spec.stars())
                .comment(spec.ratingComment())
                .createdAt(when)
                .updatedAt(when)
                .build());
    }

    private static int targetCorrect(int questionCount, int targetPercent) {
        int target = (int) Math.round(questionCount * (targetPercent / 100.0));
        return Math.max(0, Math.min(questionCount, target));
    }

    private static int percent(int correct, int total) {
        return total == 0 ? 0 : (int) Math.round(100.0 * correct / total);
    }

    private static String csv(List<Long> ids) {
        if (ids.isEmpty()) {
            return null;
        }
        return ids.stream().map(String::valueOf).collect(Collectors.joining(","));
    }

    private static double average(int[] values) {
        return values.length == 0
                ? 0
                : round1(java.util.Arrays.stream(values).average().orElse(0));
    }

    private static double round1(double value) {
        return Math.round(value * 10.0) / 10.0;
    }

    private static List<LearnerSpec> learnerSpecs() {
        return List.of(
                new LearnerSpec("amina.ngo@sitp.example", "amina_ngo", "Amina", "Ngo",
                        new int[]{100, 100, 100}, 90, 3, true, "SITP-2026-000001", 5,
                        "Clear, practical and built around real port work.", 6),
                new LearnerSpec("cynthia.ewane@sitp.example", "cynthia_ewane", "Cynthia", "Ewane",
                        new int[]{100, 100, 100}, 80, 3, false, null, 5,
                        "The documents finally make sense. I use what I learned every week.", 7),
                new LearnerSpec("kengne.fongang@ictuniversity.edu.cm", "naira", "Naira", "Saint",
                        new int[]{100, 100, 100}, 90, 3, true, "SITP-2026-000002", 5,
                        "As a developer, this course gave me the language of the people I build for.", 5),
                new LearnerSpec("brice.tchoumi@sitp.example", "brice_tchoumi", "Brice", "Tchoumi",
                        new int[]{67, 67, 67}, 70, 2, false, null, 4,
                        "Solid field examples. I am finishing the last chapter now.", 8),
                new LearnerSpec("samuel.mbarga@sitp.example", "samuel_mbarga", "Samuel", "Mbarga",
                        new int[]{33, 33, 33}, 50, 1, false, null, 4,
                        "Useful start. I need another pass at the customs section.", 9)
        );
    }

    private static List<List<QuestionSpec>> quizBanks() {
        return List.of(
                List.of(
                        question("A shipper has confirmed an ocean booking. What is the next operational step before the container reaches the terminal?",
                                1,
                                "Wait for the vessel to arrive at destination",
                                "Allocate the container and arrange inland haulage to the terminal",
                                "Request customs release at destination",
                                "Issue the certificate of origin"),
                        question("Which document tells the terminal that the consignee is authorised to collect the cargo?",
                                2,
                                "Booking note",
                                "Packing list",
                                "Delivery order",
                                "Proforma invoice"),
                        question("What does a terminal receipt usually record when a container is dropped off?",
                                1,
                                "The vessel's sailing schedule",
                                "The container condition and the time it entered the yard",
                                "The customs duty paid",
                                "The shipper's bank details")
                ),
                List.of(
                        question("Which document is both a receipt for the goods and evidence of the contract of carriage?",
                                1,
                                "Commercial invoice",
                                "Bill of lading",
                                "Packing list",
                                "Certificate of origin"),
                        question("A bill of lading marked 'clean on board' means...",
                                0,
                                "The goods were loaded without visible damage, on the stated date",
                                "The freight is still unpaid",
                                "The cargo is exempt from customs duty",
                                "The container is empty"),
                        question("Who normally issues a certificate of origin?",
                                1,
                                "The shipping line",
                                "The chamber of commerce or another authorised body",
                                "The terminal operator",
                                "The freight forwarder's driver")
                ),
                List.of(
                        question("What is the main purpose of a customs declaration?",
                                1,
                                "Reserve container space",
                                "Declare the goods and pay applicable duties and taxes",
                                "Prove the vessel is seaworthy",
                                "Book inland trucking"),
                        question("Which document is most useful for establishing the customs value of imported goods?",
                                0,
                                "Commercial invoice",
                                "Bill of lading",
                                "Delivery order",
                                "Terminal receipt"),
                        question("What can the consignee do once customs releases the shipment?",
                                1,
                                "Load the vessel",
                                "Clear the goods from the terminal",
                                "Cancel the bill of lading",
                                "Return the container to the shipper")
                )
        );
    }

    private static List<QuestionSpec> examBank() {
        return List.of(
                question("Incoterms mainly define...",
                        1,
                        "The dimensions of a standard container",
                        "The division of costs, risks and responsibilities between buyer and seller",
                        "The customs tariff code for each product",
                        "The vessel's sailing schedule"),
                question("A booking note is used to...",
                        2,
                        "Declare goods to customs",
                        "Prove that cargo is insured",
                        "Confirm the space reserved with the carrier",
                        "Release cargo to the consignee"),
                question("The bill of lading is best described as...",
                        0,
                        "A receipt, a contract of carriage and a document of title",
                        "A customs valuation form",
                        "A terminal equipment inventory",
                        "A marketing brochure for the shipping line"),
                question("A 'dirty' bill of lading usually signals...",
                        3,
                        "That freight has been prepaid",
                        "That the cargo is duty free",
                        "That the vessel has already sailed",
                        "Visible damage or remarks about the goods or container"),
                question("The packing list tells the terminal and customs...",
                        1,
                        "The exact customs duty rate",
                        "What each package contains, its weight and its dimensions",
                        "The name of the vessel's captain",
                        "The payment terms agreed with the bank"),
                question("In most import operations, who prepares or lodges the customs declaration?",
                        2,
                        "Terminal security",
                        "The shipping line",
                        "The importer or a licensed customs broker",
                        "The port authority"),
                question("Demurrage is charged when...",
                        0,
                        "A container stays at the terminal beyond the free period",
                        "The vessel arrives late at the port",
                        "Cargo is damaged during loading",
                        "The freight invoice is unpaid"),
                question("A certificate of origin is used mainly to...",
                        3,
                        "Prove that the cargo is insured",
                        "Confirm that freight has been paid",
                        "Reserve space on a vessel",
                        "Support preferential duty treatment by proving origin"),
                question("A delivery order authorises...",
                        1,
                        "The loading of the vessel",
                        "The release of the cargo to the consignee",
                        "The export declaration",
                        "A container inspection"),
                question("If the original bill of lading is missing at destination, the main risk is...",
                        2,
                        "The vessel cannot sail",
                        "Customs cancels the entry",
                        "The cargo cannot be released to the consignee",
                        "The container is not weighed")
        );
    }

    private static QuestionSpec question(String prompt, int correctIndex, String... optionTexts) {
        List<OptionSpec> options = new ArrayList<>();
        for (int i = 0; i < optionTexts.length; i++) {
            options.add(new OptionSpec(optionTexts[i], i == correctIndex));
        }
        return new QuestionSpec(prompt, options);
    }

    private record OptionSpec(String text, boolean correct) {
    }

    private record QuestionSpec(String prompt, List<OptionSpec> options) {
    }

    private record LearnerSpec(String email,
                               String username,
                               String firstName,
                               String lastName,
                               int[] quizPercents,
                               int examPercent,
                               int completedChapters,
                               boolean issueCertificate,
                               String certificateSerial,
                               int stars,
                               String ratingComment,
                               int activityDaysAgo) {
    }
}
