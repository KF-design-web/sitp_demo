package com.example.sitp.exam.service.impl;

import com.example.sitp.exam.service.ExamService;
import com.example.sitp.activity.model.ActivityAction;
import com.example.sitp.activity.model.ActivityTargetType;
import com.example.sitp.activity.service.ActivityLogger;
import com.example.sitp.assessment.model.AssessmentGrant;
import com.example.sitp.assessment.model.AssessmentGrantKind;
import com.example.sitp.assessment.model.AssessmentSettings;
import com.example.sitp.assessment.repository.AssessmentGrantRepository;
import com.example.sitp.assessment.service.AssessmentSettingsService;
import com.example.sitp.common.NoAccessGrantedException;
import com.example.sitp.course.CourseAccessGuard;
import com.example.sitp.course.exception.CourseNotFoundException;
import com.example.sitp.course.model.Course;
import com.example.sitp.course.model.CourseStatus;
import com.example.sitp.course.repository.CourseRepository;
import com.example.sitp.course.service.CourseService;
import com.example.sitp.exam.dto.ExamAnswerRequest;
import com.example.sitp.exam.dto.ExamAttemptResponse;
import com.example.sitp.exam.dto.ExamOptionRequest;
import com.example.sitp.exam.dto.ExamOptionResponse;
import com.example.sitp.exam.dto.ExamQuestionRequest;
import com.example.sitp.exam.dto.ExamQuestionResponse;
import com.example.sitp.exam.dto.ExamQuestionResult;
import com.example.sitp.exam.dto.ExamRequest;
import com.example.sitp.exam.dto.ExamResponse;
import com.example.sitp.exam.dto.ExamResultResponse;
import com.example.sitp.exam.dto.ExamStartResponse;
import com.example.sitp.exam.dto.ExamStartResponse.ExamStartOptionResponse;
import com.example.sitp.exam.dto.ExamStartResponse.ExamStartQuestionResponse;
import com.example.sitp.exam.dto.ExamSubmissionRequest;
import com.example.sitp.exam.dto.ExamSummaryResponse;
import com.example.sitp.exam.exception.ExamAttemptNotFoundException;
import com.example.sitp.exam.exception.ExamDeletionBlockedException;
import com.example.sitp.exam.exception.ExamNotFoundException;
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
import com.example.sitp.notification.model.NotificationType;
import com.example.sitp.notification.service.NotificationPublisher;
import com.example.sitp.quiz.model.QuestionType;
import com.example.sitp.user.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ExamServiceImpl implements ExamService {

    private static final int GRACE_SECONDS = 60;

    private static final int MAX_QUESTIONS = 200;

    private static final int MIN_OPTIONS = 2;

    private static final int MAX_OPTIONS = 6;

    private final ExamRepository examRepository;
    private final ExamQuestionRepository questionRepository;
    private final ExamOptionRepository optionRepository;
    private final ExamAttemptRepository attemptRepository;
    private final ExamAttemptQuestionRepository attemptQuestionRepository;
    private final ExamAttemptOptionRepository attemptOptionRepository;
    private final ExamAnswerRepository answerRepository;
    private final CourseRepository courseRepository;
    private final UserRepository userRepository;
    private final CourseAccessGuard guard;
    private final CourseService courseService;
    private final ActivityLogger activityLogger;
    private final AssessmentSettingsService settingsService;
    private final AssessmentGrantRepository grantRepository;
    private final NotificationPublisher notificationPublisher;

    public ExamServiceImpl(ExamRepository examRepository,
                       ExamQuestionRepository questionRepository,
                       ExamOptionRepository optionRepository,
                       ExamAttemptRepository attemptRepository,
                       ExamAttemptQuestionRepository attemptQuestionRepository,
                       ExamAttemptOptionRepository attemptOptionRepository,
                       ExamAnswerRepository answerRepository,
                       CourseRepository courseRepository,
                       UserRepository userRepository,
                       CourseAccessGuard guard,
                       CourseService courseService,
                       ActivityLogger activityLogger,
                       AssessmentSettingsService settingsService,
                       AssessmentGrantRepository grantRepository,
                       NotificationPublisher notificationPublisher) {
        this.examRepository = examRepository;
        this.questionRepository = questionRepository;
        this.optionRepository = optionRepository;
        this.attemptRepository = attemptRepository;
        this.attemptQuestionRepository = attemptQuestionRepository;
        this.attemptOptionRepository = attemptOptionRepository;
        this.answerRepository = answerRepository;
        this.courseRepository = courseRepository;
        this.userRepository = userRepository;
        this.guard = guard;
        this.courseService = courseService;
        this.activityLogger = activityLogger;
        this.settingsService = settingsService;
        this.grantRepository = grantRepository;
        this.notificationPublisher = notificationPublisher;
    }

    @Transactional(readOnly = true)
    public ExamResponse forTrainer(Long courseId, Long trainerId) {
        courseService.getCourseForTrainer(courseId, trainerId);
        Exam exam = requireExam(courseId);
        return response(exam);
    }

    @Transactional
    public ExamResponse save(Long courseId, Long trainerId, ExamRequest request) {
        Course course = courseService.getCourseForTrainer(courseId, trainerId);

        List<ExamQuestionRequest> questions = request.getQuestions() == null
                ? List.of()
                : request.getQuestions();
        if (questions.isEmpty()) {
            throw bad("Add at least one question.");
        }
        if (questions.size() > MAX_QUESTIONS) {
            throw bad("An exam bank holds at most " + MAX_QUESTIONS + " questions.");
        }

        AssessmentSettings settings = settingsService.current();
        int questionCount = request.getQuestionCount() == null
                ? settings.getExamQuestionCount()
                : request.getQuestionCount();
        if (questionCount < 1 || questionCount > MAX_QUESTIONS) {
            throw bad("The exam must draw between 1 and " + MAX_QUESTIONS + " questions.");
        }

        int passPercent = request.getPassPercent() == null
                ? settings.getExamPassPercent()
                : request.getPassPercent();
        if (passPercent < 1 || passPercent > 100) {
            throw bad("The pass mark must be between 1 and 100.");
        }

        int timeLimitMinutes = request.getTimeLimitMinutes() == null
                ? settings.getExamTimeLimitMinutes()
                : request.getTimeLimitMinutes();
        if (timeLimitMinutes < 1 || timeLimitMinutes > 600) {
            throw bad("The time limit must be between 1 and 600 minutes.");
        }

        int maxAttempts = request.getMaxAttempts() == null
                ? settings.getExamMaxAttempts()
                : request.getMaxAttempts();
        if (maxAttempts < 1 || maxAttempts > 10) {
            throw bad("The exam must allow between 1 and 10 attempts.");
        }

        int cooldownDays = request.getCooldownDays() == null
                ? settings.getExamCooldownDays()
                : request.getCooldownDays();
        if (cooldownDays < 0 || cooldownDays > 365) {
            throw bad("The cool-down must be between 0 and 365 days.");
        }

        LocalDateTime now = LocalDateTime.now();
        Exam exam = examRepository.findByCourseId(courseId).orElse(null);
        if (exam == null) {
            exam = Exam.builder()
                    .course(course)
                    .createdAt(now)
                    .version(1)
                    .build();
        } else {
            exam.setVersion(exam.getVersion() + 1);
        }

        String title = trimToNull(request.getTitle());
        exam.setTitle(title == null ? "Final exam" : title);
        exam.setQuestionCount(questionCount);
        exam.setPassPercent(passPercent);
        exam.setTimeLimitMinutes(timeLimitMinutes);
        exam.setMaxAttempts(maxAttempts);
        exam.setCooldownDays(cooldownDays);
        exam.setRandomise(request.getRandomise() == null || request.getRandomise());
        exam.setUpdatedAt(now);
        Exam savedExam = examRepository.save(exam);

        optionRepository.deleteByExamId(savedExam.getId());
        questionRepository.deleteByExamId(savedExam.getId());

        int position = 1;
        for (ExamQuestionRequest item : questions) {
            saveQuestion(savedExam, item, position++);
        }

        courseService.markForReview(course);
        activityLogger.recordAs(trainerId, ActivityAction.EXAM_UPDATED,
                ActivityTargetType.COURSE, courseId, course.getTitle(),
                questions.size() + " questions in the final exam");

        return response(savedExam);
    }

    @Transactional
    public void delete(Long courseId, Long trainerId) {
        Course course = courseService.getCourseForTrainer(courseId, trainerId);
        Exam exam = requireExam(courseId);

        if (attemptRepository.countByExamId(exam.getId()) > 0) {
            throw new ExamDeletionBlockedException();
        }

        optionRepository.deleteByExamId(exam.getId());
        questionRepository.deleteByExamId(exam.getId());
        examRepository.delete(exam);

        courseService.markForReview(course);
        activityLogger.recordAs(trainerId, ActivityAction.EXAM_DELETED,
                ActivityTargetType.COURSE, courseId, course.getTitle(),
                "Final exam deleted");
    }

    @Transactional
    public ExamSummaryResponse forLearner(Long courseId, Long userId) {
        Course course = requireOpenCourse(courseId);
        requireAccess(userId, courseId);
        Exam exam = requireExam(courseId);
        settleExpired(exam, userId);
        return summary(exam, userId);
    }

    @Transactional
    public ExamStartResponse start(Long courseId, Long userId) {
        requireOpenCourse(courseId);
        requireAccess(userId, courseId);
        Exam exam = requireExam(courseId);
        settleExpired(exam, userId);

        List<ExamAttempt> attempts = attemptRepository
                .findByExamIdAndUserIdOrderByAttemptNumberAsc(exam.getId(), userId);

        if (attempts.stream().anyMatch(ExamAttempt::isPassed)) {
            throw conflict("You already passed this exam.");
        }

        for (ExamAttempt attempt : attempts) {
            if (attempt.getStatus() == ExamAttemptStatus.IN_PROGRESS) {
                return startResponse(attempt);
            }
        }

        final int activeCycle = currentCycle(attempts);
        int cycle = activeCycle;
        List<ExamAttempt> cycleAttempts = attempts.stream()
                .filter(attempt -> attempt.getCycleNumber() == activeCycle)
                .toList();
        long completed = completedCount(cycleAttempts);
        if (completed >= exam.getMaxAttempts()) {
            ExamAttempt last = cycleAttempts.stream()
                    .filter(attempt -> attempt.getStatus() != ExamAttemptStatus.IN_PROGRESS)
                    .max(Comparator.comparingInt(ExamAttempt::getAttemptNumber))
                    .orElse(null);
            if (last != null) {
                LocalDateTime cooldownEnds = last.getSubmittedAt().plusDays(exam.getCooldownDays());
                if (LocalDateTime.now().isBefore(cooldownEnds)) {
                    AssessmentGrant grant = grantRepository
                            .findFirstByLearnerIdAndExamIdAndKindAndConsumedAtIsNullOrderByGrantedAtAsc(
                                    userId, exam.getId(), AssessmentGrantKind.EXAM_EXTRA_ATTEMPT)
                            .orElse(null);
                    if (grant == null) {
                        throw conflict("The next attempt opens on " + cooldownEnds.toLocalDate() + ".");
                    }
                    grant.setConsumedAt(LocalDateTime.now());
                    grantRepository.save(grant);
                } else {
                    cycle++;
                }
            } else {
                cycle++;
            }
        }

        long bankSize = questionRepository.countByExamId(exam.getId());
        if (bankSize < exam.getQuestionCount()) {
            throw bad("The exam bank needs at least " + exam.getQuestionCount() + " questions.");
        }

        List<ExamQuestion> bank = new ArrayList<>(
                questionRepository.findByExamIdOrderByPositionAsc(exam.getId()));
        if (exam.isRandomise()) {
            Collections.shuffle(bank);
        }
        List<ExamQuestion> drawn = new ArrayList<>(bank.subList(0, exam.getQuestionCount()));

        LocalDateTime now = LocalDateTime.now();
        ExamAttempt attempt = attemptRepository.save(ExamAttempt.builder()
                .exam(exam)
                .user(userRepository.getReferenceById(userId))
                .attemptNumber(attempts.size() + 1)
                .cycleNumber(cycle)
                .examVersion(exam.getVersion())
                .status(ExamAttemptStatus.IN_PROGRESS)
                .questionCount(drawn.size())
                .correctCount(0)
                .scorePercent(0)
                .passed(false)
                .late(false)
                .startedAt(now)
                .expiresAt(now.plusMinutes(exam.getTimeLimitMinutes()))
                .build());

        int position = 1;
        for (ExamQuestion question : drawn) {
            ExamAttemptQuestion snapshot = attemptQuestionRepository.save(ExamAttemptQuestion.builder()
                    .attempt(attempt)
                    .sourceQuestionId(question.getId())
                    .prompt(question.getPrompt())
                    .type(question.getType())
                    .position(position++)
                    .build());

            int optionPosition = 1;
            for (ExamOption option : optionRepository.findByQuestionIdOrderByPositionAsc(question.getId())) {
                attemptOptionRepository.save(ExamAttemptOption.builder()
                        .attemptQuestion(snapshot)
                        .sourceOptionId(option.getId())
                        .text(option.getText())
                        .correct(option.isCorrect())
                        .position(optionPosition++)
                        .build());
            }
        }

        return startResponse(attempt);
    }

    @Transactional
    public void autosave(Long attemptId, Long userId, ExamSubmissionRequest request) {
        ExamAttempt attempt = requireAttempt(attemptId, userId);
        if (attempt.getStatus() != ExamAttemptStatus.IN_PROGRESS) {
            throw conflict("This attempt is no longer open.");
        }
        if (LocalDateTime.now().isAfter(attempt.getExpiresAt().plusSeconds(GRACE_SECONDS))) {
            throw conflict("This attempt has expired.");
        }
        saveAnswers(attempt, request);
    }

    @Transactional
    public ExamResultResponse submit(Long attemptId, Long userId, ExamSubmissionRequest request) {
        ExamAttempt attempt = requireAttempt(attemptId, userId);
        if (attempt.getStatus() == ExamAttemptStatus.SUBMITTED
                || attempt.getStatus() == ExamAttemptStatus.EXPIRED) {
            return resultResponse(attempt);
        }

        LocalDateTime now = LocalDateTime.now();
        if (now.isAfter(attempt.getExpiresAt().plusSeconds(GRACE_SECONDS))) {
            return grade(attempt, true, ExamAttemptStatus.EXPIRED);
        }

        if (request != null && request.getAnswers() != null && !request.getAnswers().isEmpty()) {
            saveAnswers(attempt, request);
        }
        boolean late = now.isAfter(attempt.getExpiresAt());
        return grade(attempt, late, ExamAttemptStatus.SUBMITTED);
    }

    @Transactional
    public List<ExamAttemptResponse> myAttempts(Long courseId, Long userId) {
        requireOpenCourse(courseId);
        requireAccess(userId, courseId);
        Exam exam = requireExam(courseId);
        settleExpired(exam, userId);

        List<ExamAttempt> attempts = new ArrayList<>(attemptRepository
                .findByExamIdAndUserIdOrderByAttemptNumberAsc(exam.getId(), userId));
        Collections.reverse(attempts);
        return attempts.stream()
                .map(attempt -> attemptResponse(attempt, exam))
                .toList();
    }

    private ExamQuestion saveQuestion(Exam exam, ExamQuestionRequest item, int position) {
        String prompt = item.getPrompt() == null ? "" : item.getPrompt().trim();
        if (prompt.isEmpty()) {
            throw bad("Every question needs a prompt.");
        }
        if (prompt.length() > 1000) {
            throw bad("Keep each question under 1000 characters.");
        }

        QuestionType type = parseType(item.getType());
        List<ExamOptionRequest> options = item.getOptions() == null ? List.of() : item.getOptions();
        if (options.size() < MIN_OPTIONS) {
            throw bad("Each question needs at least two choices.");
        }
        if (options.size() > MAX_OPTIONS) {
            throw bad("Each question holds at most " + MAX_OPTIONS + " choices.");
        }

        long correct = options.stream()
                .filter(option -> Boolean.TRUE.equals(option.getCorrect()))
                .count();
        if (type == QuestionType.SINGLE_CHOICE && correct != 1) {
            throw bad("A single-choice question needs exactly one correct choice.");
        }
        if (type == QuestionType.MULTIPLE_CHOICE && correct < 2) {
            throw bad("A multiple-choice question needs at least two correct choices.");
        }

        ExamQuestion question = questionRepository.save(ExamQuestion.builder()
                .exam(exam)
                .prompt(prompt)
                .type(type)
                .position(position)
                .build());

        int optionPosition = 1;
        for (ExamOptionRequest item2 : options) {
            String text = item2.getText() == null ? "" : item2.getText().trim();
            if (text.isEmpty()) {
                throw bad("Every choice needs text.");
            }
            if (text.length() > 500) {
                throw bad("Keep each choice under 500 characters.");
            }
            optionRepository.save(ExamOption.builder()
                    .question(question)
                    .text(text)
                    .correct(Boolean.TRUE.equals(item2.getCorrect()))
                    .position(optionPosition++)
                    .build());
        }
        return question;
    }

    private ExamResponse response(Exam exam) {
        List<ExamQuestionResponse> questions = questionRepository
                .findByExamIdOrderByPositionAsc(exam.getId())
                .stream()
                .map(question -> ExamQuestionResponse.from(question,
                        optionRepository.findByQuestionIdOrderByPositionAsc(question.getId())
                                .stream()
                                .map(option -> ExamOptionResponse.from(option, true))
                                .toList()))
                .toList();

        return ExamResponse.builder()
                .id(exam.getId())
                .courseId(exam.getCourse().getId())
                .title(exam.getTitle())
                .questionCount(exam.getQuestionCount())
                .passPercent(exam.getPassPercent())
                .timeLimitMinutes(exam.getTimeLimitMinutes())
                .maxAttempts(exam.getMaxAttempts())
                .cooldownDays(exam.getCooldownDays())
                .randomise(exam.isRandomise())
                .version(exam.getVersion())
                .questions(questions)
                .attemptCount(attemptRepository.countByExamId(exam.getId()))
                .passCount(attemptRepository.countByExamIdAndPassedTrue(exam.getId()))
                .build();
    }

    private ExamSummaryResponse summary(Exam exam, Long userId) {
        List<ExamAttempt> attempts = attemptRepository
                .findByExamIdAndUserIdOrderByAttemptNumberAsc(exam.getId(), userId);
        AttemptState state = state(exam, attempts, LocalDateTime.now());
        long bankSize = questionRepository.countByExamId(exam.getId());
        boolean extraAttemptGranted = grantRepository
                .findFirstByLearnerIdAndExamIdAndKindAndConsumedAtIsNullOrderByGrantedAtAsc(
                        userId, exam.getId(), AssessmentGrantKind.EXAM_EXTRA_ATTEMPT)
                .isPresent();

        return ExamSummaryResponse.builder()
                .id(exam.getId())
                .courseId(exam.getCourse().getId())
                .title(exam.getTitle())
                .questionCount(exam.getQuestionCount())
                .passPercent(exam.getPassPercent())
                .timeLimitMinutes(exam.getTimeLimitMinutes())
                .maxAttempts(exam.getMaxAttempts())
                .cooldownDays(exam.getCooldownDays())
                .randomise(exam.isRandomise())
                .bankSize(bankSize)
                .bankReady(bankSize >= exam.getQuestionCount())
                .attemptsUsed(state.attemptsUsed())
                .attemptsLeft(state.attemptsLeft())
                .extraAttemptGranted(extraAttemptGranted)
                .cooldownEndsAt(state.cooldownEndsAt())
                .passed(state.passed())
                .build();
    }

    private ExamStartResponse startResponse(ExamAttempt attempt) {
        Exam exam = attempt.getExam();
        List<ExamStartQuestionResponse> questions = new ArrayList<>();
        for (ExamAttemptQuestion question : attemptQuestionRepository
                .findByAttemptIdOrderByPositionAsc(attempt.getId())) {
            List<ExamStartOptionResponse> options = attemptOptionRepository
                    .findByAttemptQuestionIdOrderByPositionAsc(question.getId())
                    .stream()
                    .map(option -> ExamStartOptionResponse.builder()
                            .id(option.getId())
                            .text(option.getText())
                            .position(option.getPosition())
                            .build())
                    .toList();
            ExamAnswer answer = answerRepository.findByAttemptQuestionId(question.getId()).orElse(null);
            List<Long> selected = answer == null
                    ? List.of()
                    : parseIds(answer.getSelectedOptionIds());
            questions.add(ExamStartQuestionResponse.builder()
                    .id(question.getId())
                    .prompt(question.getPrompt())
                    .type(question.getType())
                    .position(question.getPosition())
                    .selectedOptionIds(selected)
                    .options(options)
                    .build());
        }

        List<ExamAttempt> attempts = attemptRepository
                .findByExamIdAndUserIdOrderByAttemptNumberAsc(exam.getId(), attempt.getUser().getId());
        AttemptState state = state(exam, attempts, LocalDateTime.now());
        LocalDateTime now = LocalDateTime.now();

        return ExamStartResponse.builder()
                .attemptId(attempt.getId())
                .examId(exam.getId())
                .title(exam.getTitle())
                .attemptNumber(attempt.getAttemptNumber())
                .cycleNumber(attempt.getCycleNumber())
                .passPercent(exam.getPassPercent())
                .timeLimitMinutes(exam.getTimeLimitMinutes())
                .startedAt(attempt.getStartedAt())
                .expiresAt(attempt.getExpiresAt())
                .serverNow(now)
                .attemptsLeft(state.attemptsLeft())
                .questions(questions)
                .build();
    }

    private ExamResultResponse grade(ExamAttempt attempt, boolean late, ExamAttemptStatus status) {
        Exam exam = attempt.getExam();
        List<ExamQuestionResult> results = new ArrayList<>();
        int correctCount = 0;

        for (ExamAttemptQuestion question : attemptQuestionRepository
                .findByAttemptIdOrderByPositionAsc(attempt.getId())) {
            List<ExamAttemptOption> options = attemptOptionRepository
                    .findByAttemptQuestionIdOrderByPositionAsc(question.getId());
            Set<Long> correctIds = options.stream()
                    .filter(ExamAttemptOption::isCorrect)
                    .map(ExamAttemptOption::getId)
                    .collect(Collectors.toCollection(LinkedHashSet::new));

            ExamAnswer answer = answerRepository.findByAttemptQuestionId(question.getId()).orElse(null);
            List<Long> selected = answer == null
                    ? List.of()
                    : parseIds(answer.getSelectedOptionIds()).stream()
                            .filter(id -> options.stream().anyMatch(option -> option.getId().equals(id)))
                            .distinct()
                            .toList();
            boolean correct = !selected.isEmpty()
                    && new LinkedHashSet<>(selected).equals(correctIds);
            if (correct) {
                correctCount++;
            }

            if (answer == null) {
                answer = ExamAnswer.builder()
                        .attemptQuestion(question)
                        .build();
            }
            answer.setSelectedOptionIds(selected.isEmpty() ? null : joinIds(selected));
            answer.setCorrect(correct);
            answerRepository.save(answer);

            results.add(ExamQuestionResult.builder()
                    .questionId(question.getId())
                    .prompt(question.getPrompt())
                    .selectedOptionIds(selected)
                    .correct(correct)
                    .build());
        }

        int questionCount = results.size();
        int scorePercent = questionCount == 0
                ? 0
                : (int) Math.round(100.0 * correctCount / questionCount);
        boolean passed = questionCount > 0 && scorePercent >= exam.getPassPercent();

        LocalDateTime now = LocalDateTime.now();
        attempt.setStatus(status);
        attempt.setLate(late);
        attempt.setCorrectCount(correctCount);
        attempt.setQuestionCount(questionCount);
        attempt.setScorePercent(scorePercent);
        attempt.setPassed(passed);
        attempt.setSubmittedAt(now);
        attemptRepository.save(attempt);

        Course course = exam.getCourse();
        Long learnerId = attempt.getUser().getId();
        activityLogger.recordAs(learnerId, ActivityAction.EXAM_SUBMITTED,
                ActivityTargetType.EXAM, exam.getId(), exam.getTitle(),
                status.name() + " - " + scorePercent + "%");
        notificationPublisher.publish(NotificationType.EXAM_SUBMITTED,
                learnerId, course.getId(), null, null, attempt.getId(), scorePercent);

        List<ExamAttempt> attempts = attemptRepository
                .findByExamIdAndUserIdOrderByAttemptNumberAsc(exam.getId(), attempt.getUser().getId());
        AttemptState state = state(exam, attempts, now);

        return ExamResultResponse.builder()
                .attemptId(attempt.getId())
                .attemptNumber(attempt.getAttemptNumber())
                .cycleNumber(attempt.getCycleNumber())
                .status(status)
                .scorePercent(scorePercent)
                .passPercent(exam.getPassPercent())
                .passed(passed)
                .correctCount(correctCount)
                .questionCount(questionCount)
                .submittedAt(now)
                .late(late)
                .attemptsLeft(state.attemptsLeft())
                .cooldownEndsAt(state.cooldownEndsAt())
                .questions(results)
                .build();
    }

    private ExamResultResponse resultResponse(ExamAttempt attempt) {
        Exam exam = attempt.getExam();
        List<ExamQuestionResult> results = new ArrayList<>();
        for (ExamAttemptQuestion question : attemptQuestionRepository
                .findByAttemptIdOrderByPositionAsc(attempt.getId())) {
            ExamAnswer answer = answerRepository.findByAttemptQuestionId(question.getId()).orElse(null);
            List<Long> selected = answer == null
                    ? List.of()
                    : parseIds(answer.getSelectedOptionIds());
            results.add(ExamQuestionResult.builder()
                    .questionId(question.getId())
                    .prompt(question.getPrompt())
                    .selectedOptionIds(selected)
                    .correct(answer != null && answer.isCorrect())
                    .build());
        }

        List<ExamAttempt> attempts = attemptRepository
                .findByExamIdAndUserIdOrderByAttemptNumberAsc(exam.getId(), attempt.getUser().getId());
        AttemptState state = state(exam, attempts, LocalDateTime.now());

        return ExamResultResponse.builder()
                .attemptId(attempt.getId())
                .attemptNumber(attempt.getAttemptNumber())
                .cycleNumber(attempt.getCycleNumber())
                .status(attempt.getStatus())
                .scorePercent(attempt.getScorePercent())
                .passPercent(exam.getPassPercent())
                .passed(attempt.isPassed())
                .correctCount(attempt.getCorrectCount())
                .questionCount(attempt.getQuestionCount())
                .submittedAt(attempt.getSubmittedAt())
                .late(attempt.isLate())
                .attemptsLeft(state.attemptsLeft())
                .cooldownEndsAt(state.cooldownEndsAt())
                .questions(results)
                .build();
    }

    private ExamAttemptResponse attemptResponse(ExamAttempt attempt, Exam exam) {
        boolean inProgress = attempt.getStatus() == ExamAttemptStatus.IN_PROGRESS;
        return ExamAttemptResponse.builder()
                .id(attempt.getId())
                .attemptNumber(attempt.getAttemptNumber())
                .cycleNumber(attempt.getCycleNumber())
                .status(attempt.getStatus())
                .scorePercent(inProgress ? null : attempt.getScorePercent())
                .passPercent(exam.getPassPercent())
                .passed(inProgress ? null : attempt.isPassed())
                .correctCount(inProgress ? null : attempt.getCorrectCount())
                .questionCount(attempt.getQuestionCount())
                .startedAt(attempt.getStartedAt())
                .submittedAt(attempt.getSubmittedAt())
                .expiresAt(attempt.getExpiresAt())
                .late(attempt.isLate())
                .build();
    }

    private void saveAnswers(ExamAttempt attempt, ExamSubmissionRequest request) {
        if (request == null || request.getAnswers() == null) {
            return;
        }
        Map<Long, ExamAnswerRequest> answersByQuestion = request.getAnswers().stream()
                .filter(answer -> answer.getQuestionId() != null)
                .collect(Collectors.toMap(
                        ExamAnswerRequest::getQuestionId,
                        Function.identity(),
                        (first, second) -> second));

        for (ExamAttemptQuestion question : attemptQuestionRepository
                .findByAttemptIdOrderByPositionAsc(attempt.getId())) {
            ExamAnswerRequest item = answersByQuestion.get(question.getId());
            if (item == null) {
                continue;
            }
            List<ExamAttemptOption> options = attemptOptionRepository
                    .findByAttemptQuestionIdOrderByPositionAsc(question.getId());
            Set<Long> validIds = options.stream()
                    .map(ExamAttemptOption::getId)
                    .collect(Collectors.toSet());
            List<Long> selected = item.getOptionIds() == null
                    ? List.of()
                    : item.getOptionIds().stream()
                            .filter(id -> id != null && validIds.contains(id))
                            .distinct()
                            .toList();
            Set<Long> correctIds = options.stream()
                    .filter(ExamAttemptOption::isCorrect)
                    .map(ExamAttemptOption::getId)
                    .collect(Collectors.toCollection(LinkedHashSet::new));
            boolean correct = !selected.isEmpty()
                    && new LinkedHashSet<>(selected).equals(correctIds);

            ExamAnswer answer = answerRepository.findByAttemptQuestionId(question.getId())
                    .orElseGet(() -> ExamAnswer.builder()
                            .attemptQuestion(question)
                            .build());
            answer.setSelectedOptionIds(selected.isEmpty() ? null : joinIds(selected));
            answer.setCorrect(correct);
            answerRepository.save(answer);
        }
    }

    private void settleExpired(Exam exam, Long userId) {
        LocalDateTime now = LocalDateTime.now();
        for (ExamAttempt attempt : attemptRepository
                .findByExamIdAndUserIdAndStatusOrderByAttemptNumberAsc(
                        exam.getId(), userId, ExamAttemptStatus.IN_PROGRESS)) {
            if (attempt.getExpiresAt().plusSeconds(GRACE_SECONDS).isBefore(now)) {
                grade(attempt, true, ExamAttemptStatus.EXPIRED);
            }
        }
    }

    private AttemptState state(Exam exam, List<ExamAttempt> attempts, LocalDateTime now) {
        boolean passed = attempts.stream().anyMatch(ExamAttempt::isPassed);
        int cycle = currentCycle(attempts);
        List<ExamAttempt> cycleAttempts = attempts.stream()
                .filter(attempt -> attempt.getCycleNumber() == cycle)
                .toList();
        long completed = completedCount(cycleAttempts);

        int attemptsUsed = (int) completed;
        int attemptsLeft;
        LocalDateTime cooldownEndsAt = null;

        if (passed) {
            attemptsLeft = 0;
        } else if (completed < exam.getMaxAttempts()) {
            attemptsLeft = exam.getMaxAttempts() - (int) completed;
        } else {
            ExamAttempt last = cycleAttempts.stream()
                    .filter(attempt -> attempt.getStatus() != ExamAttemptStatus.IN_PROGRESS)
                    .max(Comparator.comparingInt(ExamAttempt::getAttemptNumber))
                    .orElse(null);
            if (last != null) {
                LocalDateTime cooldownEnds = last.getSubmittedAt().plusDays(exam.getCooldownDays());
                if (now.isBefore(cooldownEnds)) {
                    attemptsLeft = 0;
                    cooldownEndsAt = cooldownEnds;
                } else {
                    attemptsLeft = exam.getMaxAttempts();
                    attemptsUsed = 0;
                }
            } else {
                attemptsLeft = exam.getMaxAttempts();
            }
        }

        return new AttemptState(attemptsUsed, attemptsLeft, cooldownEndsAt, passed, cycle);
    }

    private int currentCycle(List<ExamAttempt> attempts) {
        return attempts.stream()
                .mapToInt(ExamAttempt::getCycleNumber)
                .max()
                .orElse(1);
    }

    private long completedCount(List<ExamAttempt> attempts) {
        return attempts.stream()
                .filter(attempt -> attempt.getStatus() != ExamAttemptStatus.IN_PROGRESS)
                .count();
    }

    private List<Long> parseIds(String raw) {
        if (raw == null || raw.isBlank()) {
            return List.of();
        }
        return Arrays.stream(raw.split(","))
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .map(Long::valueOf)
                .distinct()
                .toList();
    }

    private String joinIds(List<Long> ids) {
        return ids.stream()
                .map(String::valueOf)
                .collect(Collectors.joining(","));
    }

    private Course requireOpenCourse(Long courseId) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(CourseNotFoundException::new);
        if (course.effectiveStatus() != CourseStatus.APPROVED) {
            throw new CourseNotFoundException();
        }
        return course;
    }

    private void requireAccess(Long userId, Long courseId) {
        if (!guard.canAccess(userId, courseId)) {
            throw new NoAccessGrantedException();
        }
    }

    private Exam requireExam(Long courseId) {
        return examRepository.findByCourseId(courseId)
                .orElseThrow(ExamNotFoundException::new);
    }

    private ExamAttempt requireAttempt(Long attemptId, Long userId) {
        return attemptRepository.findByIdAndUserId(attemptId, userId)
                .orElseThrow(ExamAttemptNotFoundException::new);
    }

    private QuestionType parseType(String raw) {
        if (raw == null || raw.isBlank()) {
            return QuestionType.SINGLE_CHOICE;
        }
        try {
            return QuestionType.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw bad("Question type must be SINGLE_CHOICE or MULTIPLE_CHOICE.");
        }
    }

    private String trimToNull(String raw) {
        if (raw == null) {
            return null;
        }
        String clean = raw.trim();
        return clean.isEmpty() ? null : clean;
    }

    private ResponseStatusException bad(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }

    private record AttemptState(int attemptsUsed,
                                int attemptsLeft,
                                LocalDateTime cooldownEndsAt,
                                boolean passed,
                                int cycleNumber) {
    }
}
