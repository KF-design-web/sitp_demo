package com.example.sitp.quiz.service.impl;

import com.example.sitp.quiz.service.QuizService;
import com.example.sitp.activity.model.ActivityAction;
import com.example.sitp.activity.model.ActivityTargetType;
import com.example.sitp.activity.service.ActivityLogger;
import com.example.sitp.assessment.model.AssessmentGrant;
import com.example.sitp.assessment.model.AssessmentGrantKind;
import com.example.sitp.assessment.repository.AssessmentGrantRepository;
import com.example.sitp.common.NoAccessGrantedException;
import com.example.sitp.course.CourseAccessGuard;
import com.example.sitp.course.exception.ChapterNotFoundException;
import com.example.sitp.course.exception.CourseNotFoundException;
import com.example.sitp.course.model.Chapter;
import com.example.sitp.course.model.Course;
import com.example.sitp.course.model.CourseStatus;
import com.example.sitp.course.repository.ChapterRepository;
import com.example.sitp.course.service.CourseService;
import com.example.sitp.quiz.AssessmentStandards;
import com.example.sitp.quiz.dto.AnswerRequest;
import com.example.sitp.quiz.dto.OptionRequest;
import com.example.sitp.quiz.dto.QuestionRequest;
import com.example.sitp.quiz.dto.QuizAttemptResponse;
import com.example.sitp.quiz.dto.QuizOptionResponse;
import com.example.sitp.quiz.dto.QuizQuestionResponse;
import com.example.sitp.quiz.dto.QuizQuestionResult;
import com.example.sitp.quiz.dto.QuizRequest;
import com.example.sitp.quiz.dto.QuizResponse;
import com.example.sitp.quiz.dto.QuizResultResponse;
import com.example.sitp.quiz.dto.QuizSubmissionRequest;
import com.example.sitp.quiz.exception.QuizNotFoundException;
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
import com.example.sitp.notification.model.NotificationType;
import com.example.sitp.notification.service.NotificationPublisher;
import com.example.sitp.user.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class QuizServiceImpl implements QuizService {

    private static final int MAX_QUESTIONS = 50;

    private static final int MIN_OPTIONS = 2;

    private static final int MAX_OPTIONS = 6;

    private final QuizRepository quizRepository;
    private final QuizQuestionRepository questionRepository;
    private final QuizOptionRepository optionRepository;
    private final QuizAttemptRepository attemptRepository;
    private final QuizAnswerRepository answerRepository;
    private final ChapterRepository chapterRepository;
    private final UserRepository userRepository;
    private final CourseAccessGuard guard;
    private final CourseService courseService;
    private final ActivityLogger activityLogger;
    private final AssessmentGrantRepository grantRepository;
    private final NotificationPublisher notificationPublisher;

    public QuizServiceImpl(QuizRepository quizRepository,
                       QuizQuestionRepository questionRepository,
                       QuizOptionRepository optionRepository,
                       QuizAttemptRepository attemptRepository,
                       QuizAnswerRepository answerRepository,
                       ChapterRepository chapterRepository,
                       UserRepository userRepository,
                       CourseAccessGuard guard,
                       CourseService courseService,
                       ActivityLogger activityLogger,
                       AssessmentGrantRepository grantRepository,
                       NotificationPublisher notificationPublisher) {
        this.quizRepository = quizRepository;
        this.questionRepository = questionRepository;
        this.optionRepository = optionRepository;
        this.attemptRepository = attemptRepository;
        this.answerRepository = answerRepository;
        this.chapterRepository = chapterRepository;
        this.userRepository = userRepository;
        this.guard = guard;
        this.courseService = courseService;
        this.activityLogger = activityLogger;
        this.grantRepository = grantRepository;
        this.notificationPublisher = notificationPublisher;
    }

    @Transactional(readOnly = true)
    public QuizResponse forTrainer(Long chapterId, Long trainerId) {
        courseService.chapterForTrainer(chapterId, trainerId);
        Quiz quiz = quizRepository.findByChapterId(chapterId)
                .orElseThrow(QuizNotFoundException::new);
        return response(quiz, true);
    }

    @Transactional(readOnly = true)
    public QuizResponse forLearner(Long chapterId, Long userId) {
        Chapter chapter = requireOpenChapter(chapterId);
        requireAccess(userId, chapter.getCourse().getId());
        Quiz quiz = quizRepository.findByChapterId(chapterId)
                .orElseThrow(QuizNotFoundException::new);
        return response(quiz, false);
    }

    @Transactional
    public QuizResponse save(Long chapterId, Long trainerId, QuizRequest request) {
        Chapter chapter = courseService.chapterForTrainer(chapterId, trainerId);

        List<QuestionRequest> questions = request.getQuestions() == null
                ? List.of()
                : request.getQuestions();
        if (questions.isEmpty()) {
            throw bad("Add at least one question.");
        }
        if (questions.size() > MAX_QUESTIONS) {
            throw bad("A quiz holds at most " + MAX_QUESTIONS + " questions.");
        }

        int passPercent = request.getPassPercent() == null
                ? AssessmentStandards.QUIZ_PASS_PERCENT
                : request.getPassPercent();
        if (passPercent < 1 || passPercent > 100) {
            throw bad("The pass mark must be between 1 and 100.");
        }

        LocalDateTime now = LocalDateTime.now();
        Quiz quiz = quizRepository.findByChapterId(chapterId).orElse(null);
        if (quiz == null) {
            quiz = Quiz.builder()
                    .chapter(chapter)
                    .createdAt(now)
                    .build();
        }
        String title = trimToNull(request.getTitle());
        quiz.setTitle(title == null ? "Chapter quiz" : title);
        quiz.setPassPercent(passPercent);
        quiz.setUpdatedAt(now);
        Quiz savedQuiz = quizRepository.save(quiz);

        optionRepository.deleteByQuizId(savedQuiz.getId());
        questionRepository.deleteByQuizId(savedQuiz.getId());

        List<QuizQuestion> built = new ArrayList<>();
        int position = 1;
        for (QuestionRequest item : questions) {
            built.add(saveQuestion(savedQuiz, item, position++));
        }

        courseService.markForReview(chapter.getCourse());
        activityLogger.recordAs(trainerId, ActivityAction.QUIZ_UPDATED,
                ActivityTargetType.CHAPTER, chapterId, chapter.getTitle(),
                built.size() + " questions on " + chapter.getCourse().getTitle());

        return response(savedQuiz, true);
    }

    @Transactional
    public void delete(Long chapterId, Long trainerId) {
        Chapter chapter = courseService.chapterForTrainer(chapterId, trainerId);
        Quiz quiz = quizRepository.findByChapterId(chapterId)
                .orElseThrow(QuizNotFoundException::new);

        optionRepository.deleteByQuizId(quiz.getId());
        questionRepository.deleteByQuizId(quiz.getId());
        quizRepository.delete(quiz);

        courseService.markForReview(chapter.getCourse());
        activityLogger.recordAs(trainerId, ActivityAction.QUIZ_DELETED,
                ActivityTargetType.CHAPTER, chapterId, chapter.getTitle(),
                chapter.getCourse().getTitle());
    }

    @Transactional
    public QuizResultResponse submit(Long chapterId, Long userId, QuizSubmissionRequest request) {
        Chapter chapter = requireOpenChapter(chapterId);
        requireAccess(userId, chapter.getCourse().getId());

        Quiz quiz = quizRepository.findByChapterId(chapterId)
                .orElseThrow(QuizNotFoundException::new);

        List<QuizQuestion> questions = questionRepository.findByQuizIdOrderByPositionAsc(quiz.getId());
        List<AnswerRequest> answers = request.getAnswers() == null ? List.of() : request.getAnswers();
        Map<Long, AnswerRequest> answersByQuestion = answers.stream()
                .filter(answer -> answer.getQuestionId() != null)
                .collect(Collectors.toMap(AnswerRequest::getQuestionId, Function.identity(), (first, second) -> second));

        List<QuizQuestionResult> results = new ArrayList<>();
        int correctCount = 0;
        for (QuizQuestion question : questions) {
            List<QuizOption> options = optionRepository.findByQuestionIdOrderByPositionAsc(question.getId());
            Set<Long> correctIds = options.stream()
                    .filter(QuizOption::isCorrect)
                    .map(QuizOption::getId)
                    .collect(Collectors.toCollection(LinkedHashSet::new));

            AnswerRequest answer = answersByQuestion.get(question.getId());
            List<Long> selected = answer == null || answer.getOptionIds() == null
                    ? List.of()
                    : answer.getOptionIds().stream()
                            .filter(id -> id != null && options.stream().anyMatch(option -> option.getId().equals(id)))
                            .distinct()
                            .toList();

            boolean correct = !selected.isEmpty() && new LinkedHashSet<>(selected).equals(correctIds);
            if (correct) {
                correctCount++;
            }
            results.add(QuizQuestionResult.builder()
                    .questionId(question.getId())
                    .prompt(question.getPrompt())
                    .selectedOptionIds(selected)
                    .correctOptionIds(new ArrayList<>(correctIds))
                    .correct(correct)
                    .build());
        }

        int questionCount = questions.size();
        int scorePercent = questionCount == 0 ? 0 : (int) Math.round(100.0 * correctCount / questionCount);
        boolean passed = questionCount > 0 && scorePercent >= quiz.getPassPercent();

        LocalDateTime now = LocalDateTime.now();
        List<QuizAttempt> priorAttempts = attemptRepository
                .findByUserIdAndQuizIdOrderBySubmittedAtAsc(userId, quiz.getId());
        QuizAttempt gradedPrior = gradedAttempt(priorAttempts);
        AssessmentGrant grant = grantRepository
                .findFirstByLearnerIdAndQuizIdAndKindAndConsumedAtIsNullOrderByGrantedAtAsc(
                        userId, quiz.getId(), AssessmentGrantKind.QUIZ_GRADED_RETAKE)
                .orElse(null);
        boolean graded = grant != null || gradedPrior == null;
        if (grant != null) {
            grant.setConsumedAt(now);
            grantRepository.save(grant);
        }
        if (graded && gradedPrior != null) {
            gradedPrior.setSupersededAt(now);
            attemptRepository.save(gradedPrior);
        }

        QuizAttempt attempt = attemptRepository.save(QuizAttempt.builder()
                .quiz(quiz)
                .user(userRepository.getReferenceById(userId))
                .scorePercent(scorePercent)
                .correctCount(correctCount)
                .questionCount(questionCount)
                .passed(passed)
                .graded(graded)
                .startedAt(now)
                .submittedAt(now)
                .build());

        for (QuizQuestionResult result : results) {
            answerRepository.save(QuizAnswer.builder()
                    .attempt(attempt)
                    .questionId(result.getQuestionId())
                    .selectedOptionIds(result.getSelectedOptionIds().isEmpty()
                            ? null
                            : result.getSelectedOptionIds().stream()
                                    .map(String::valueOf)
                                    .collect(Collectors.joining(",")))
                    .correct(result.isCorrect())
                    .build());
        }

        if (graded) {
            Chapter quizChapter = quiz.getChapter();
            Course course = quizChapter.getCourse();
            activityLogger.recordAs(userId, ActivityAction.QUIZ_SUBMITTED,
                    ActivityTargetType.QUIZ, quiz.getId(), quiz.getTitle(),
                    quizChapter.getTitle() + " - " + scorePercent + "%");
            notificationPublisher.publish(NotificationType.QUIZ_SUBMITTED,
                    userId, course.getId(), quizChapter.getId(), attempt.getId(), null, scorePercent);
        }

        return QuizResultResponse.builder()
                .attemptId(attempt.getId())
                .scorePercent(scorePercent)
                .passPercent(quiz.getPassPercent())
                .passed(passed)
                .graded(graded)
                .correctCount(correctCount)
                .questionCount(questionCount)
                .submittedAt(now)
                .questions(results)
                .build();
    }

    private QuizAttempt gradedAttempt(List<QuizAttempt> attempts) {
        QuizAttempt graded = attempts.stream()
                .filter(attempt -> attempt.isGraded() && attempt.getSupersededAt() == null)
                .findFirst()
                .orElse(null);
        if (graded == null) {
            graded = attempts.stream()
                    .filter(QuizAttempt::isGraded)
                    .findFirst()
                    .orElse(null);
        }
        if (graded == null && !attempts.isEmpty()) {
            graded = attempts.get(0);
        }
        return graded;
    }

    @Transactional(readOnly = true)
    public List<QuizAttemptResponse> myAttempts(Long chapterId, Long userId) {
        Chapter chapter = requireOpenChapter(chapterId);
        requireAccess(userId, chapter.getCourse().getId());
        Quiz quiz = quizRepository.findByChapterId(chapterId)
                .orElseThrow(QuizNotFoundException::new);

        return attemptRepository.findByUserIdAndQuizIdOrderBySubmittedAtDesc(userId, quiz.getId())
                .stream()
                .map(QuizAttemptResponse::from)
                .toList();
    }

    private QuizQuestion saveQuestion(Quiz quiz, QuestionRequest item, int position) {
        String prompt = item.getPrompt() == null ? "" : item.getPrompt().trim();
        if (prompt.isEmpty()) {
            throw bad("Every question needs a prompt.");
        }
        if (prompt.length() > 1000) {
            throw bad("Keep each question under 1000 characters.");
        }

        QuestionType type = parseType(item.getType());
        List<OptionRequest> options = item.getOptions() == null ? List.of() : item.getOptions();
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

        QuizQuestion question = questionRepository.save(QuizQuestion.builder()
                .quiz(quiz)
                .prompt(prompt)
                .type(type)
                .position(position)
                .build());

        int optionPosition = 1;
        for (OptionRequest item2 : options) {
            String text = item2.getText() == null ? "" : item2.getText().trim();
            if (text.isEmpty()) {
                throw bad("Every choice needs text.");
            }
            if (text.length() > 500) {
                throw bad("Keep each choice under 500 characters.");
            }
            optionRepository.save(QuizOption.builder()
                    .question(question)
                    .text(text)
                    .correct(Boolean.TRUE.equals(item2.getCorrect()))
                    .position(optionPosition++)
                    .build());
        }
        return question;
    }

    private QuizResponse response(Quiz quiz, boolean revealAnswers) {
        List<QuizQuestionResponse> questions = questionRepository
                .findByQuizIdOrderByPositionAsc(quiz.getId())
                .stream()
                .map(question -> QuizQuestionResponse.from(question,
                        optionRepository.findByQuestionIdOrderByPositionAsc(question.getId())
                                .stream()
                                .map(option -> QuizOptionResponse.from(option, revealAnswers))
                                .toList()))
                .toList();

        Long attemptCount = null;
        Long passCount = null;
        if (revealAnswers) {
            attemptCount = attemptRepository.countByQuizId(quiz.getId());
            passCount = attemptRepository.countByQuizIdAndPassedTrue(quiz.getId());
        }

        return QuizResponse.builder()
                .id(quiz.getId())
                .chapterId(quiz.getChapter().getId())
                .title(quiz.getTitle())
                .passPercent(quiz.getPassPercent())
                .questions(questions)
                .attemptCount(attemptCount)
                .passCount(passCount)
                .build();
    }

    private Chapter requireOpenChapter(Long chapterId) {
        Chapter chapter = chapterRepository.findById(chapterId)
                .orElseThrow(ChapterNotFoundException::new);
        Course course = chapter.getCourse();
        if (course.effectiveStatus() != CourseStatus.APPROVED) {
            throw new CourseNotFoundException();
        }
        return chapter;
    }

    private void requireAccess(Long userId, Long courseId) {
        if (!guard.canAccess(userId, courseId)) {
            throw new NoAccessGrantedException();
        }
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
}
