package com.example.sitp.coding.service.impl;

import com.example.sitp.coding.service.CodingService;
import com.example.sitp.activity.model.ActivityAction;
import com.example.sitp.activity.model.ActivityTargetType;
import com.example.sitp.activity.service.ActivityLogger;
import com.example.sitp.coding.dto.CodingDraftRequest;
import com.example.sitp.coding.dto.CodingDraftResponse;
import com.example.sitp.coding.dto.CodingExerciseRequest;
import com.example.sitp.coding.dto.CodingExerciseResponse;
import com.example.sitp.coding.exception.CodingDraftNotFoundException;
import com.example.sitp.coding.exception.CodingExerciseNotFoundException;
import com.example.sitp.coding.model.CodingDraft;
import com.example.sitp.coding.model.CodingExercise;
import com.example.sitp.coding.model.CodingLanguage;
import com.example.sitp.coding.repository.CodingDraftRepository;
import com.example.sitp.coding.repository.CodingExerciseRepository;
import com.example.sitp.common.NoAccessGrantedException;
import com.example.sitp.course.CourseAccessGuard;
import com.example.sitp.course.exception.ChapterNotFoundException;
import com.example.sitp.course.exception.CourseNotFoundException;
import com.example.sitp.course.model.Chapter;
import com.example.sitp.course.model.Course;
import com.example.sitp.course.model.CourseStatus;
import com.example.sitp.course.repository.ChapterRepository;
import com.example.sitp.course.service.CourseService;
import com.example.sitp.quiz.exception.QuizNotFoundException;
import com.example.sitp.quiz.model.Quiz;
import com.example.sitp.quiz.repository.QuizRepository;
import com.example.sitp.user.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;

@Service
public class CodingServiceImpl implements CodingService {

    private static final int MAX_TITLE = 200;

    private static final int MAX_PROMPT = 2000;

    private static final int MAX_CODE = 20000;

    private final CodingExerciseRepository exerciseRepository;
    private final CodingDraftRepository draftRepository;
    private final ChapterRepository chapterRepository;
    private final QuizRepository quizRepository;
    private final UserRepository userRepository;
    private final CourseAccessGuard guard;
    private final CourseService courseService;
    private final ActivityLogger activityLogger;

    public CodingServiceImpl(CodingExerciseRepository exerciseRepository,
                         CodingDraftRepository draftRepository,
                         ChapterRepository chapterRepository,
                         QuizRepository quizRepository,
                         UserRepository userRepository,
                         CourseAccessGuard guard,
                         CourseService courseService,
                         ActivityLogger activityLogger) {
        this.exerciseRepository = exerciseRepository;
        this.draftRepository = draftRepository;
        this.chapterRepository = chapterRepository;
        this.quizRepository = quizRepository;
        this.userRepository = userRepository;
        this.guard = guard;
        this.courseService = courseService;
        this.activityLogger = activityLogger;
    }

    @Transactional(readOnly = true)
    public CodingExerciseResponse trainerForChapter(Long chapterId, Long trainerId) {
        courseService.chapterForTrainer(chapterId, trainerId);
        CodingExercise exercise = exerciseRepository.findByChapterId(chapterId)
                .orElseThrow(CodingExerciseNotFoundException::new);
        return CodingExerciseResponse.from(exercise, true);
    }

    @Transactional(readOnly = true)
    public CodingExerciseResponse trainerForQuiz(Long chapterId, Long trainerId) {
        Chapter chapter = courseService.chapterForTrainer(chapterId, trainerId);
        Quiz quiz = requireQuiz(chapter);
        CodingExercise exercise = exerciseRepository.findByQuizId(quiz.getId())
                .orElseThrow(CodingExerciseNotFoundException::new);
        return CodingExerciseResponse.from(exercise, true);
    }

    @Transactional
    public CodingExerciseResponse saveForChapter(Long chapterId,
                                                 Long trainerId,
                                                 CodingExerciseRequest request) {
        Chapter chapter = courseService.chapterForTrainer(chapterId, trainerId);
        VerifiedCoding verified = verify(request);

        LocalDateTime now = LocalDateTime.now();
        CodingExercise exercise = exerciseRepository.findByChapterId(chapterId)
                .orElseGet(() -> CodingExercise.builder()
                        .chapter(chapter)
                        .createdAt(now)
                        .build());
        apply(exercise, verified, now);
        CodingExercise saved = exerciseRepository.save(exercise);

        courseService.markForReview(chapter.getCourse());
        activityLogger.recordAs(trainerId, ActivityAction.CODING_EXERCISE_UPDATED,
                ActivityTargetType.CHAPTER, chapterId, chapter.getTitle(),
                "Episode coding tool · " + chapter.getCourse().getTitle());
        return CodingExerciseResponse.from(saved, true);
    }

    @Transactional
    public CodingExerciseResponse saveForQuiz(Long chapterId,
                                              Long trainerId,
                                              CodingExerciseRequest request) {
        Chapter chapter = courseService.chapterForTrainer(chapterId, trainerId);
        Quiz quiz = requireQuiz(chapter);
        VerifiedCoding verified = verify(request);

        LocalDateTime now = LocalDateTime.now();
        CodingExercise exercise = exerciseRepository.findByQuizId(quiz.getId())
                .orElseGet(() -> CodingExercise.builder()
                        .quiz(quiz)
                        .createdAt(now)
                        .build());
        apply(exercise, verified, now);
        CodingExercise saved = exerciseRepository.save(exercise);

        courseService.markForReview(chapter.getCourse());
        activityLogger.recordAs(trainerId, ActivityAction.CODING_EXERCISE_UPDATED,
                ActivityTargetType.CHAPTER, chapterId, chapter.getTitle(),
                "Quiz coding tool · " + chapter.getCourse().getTitle());
        return CodingExerciseResponse.from(saved, true);
    }

    @Transactional
    public void deleteForChapter(Long chapterId, Long trainerId) {
        Chapter chapter = courseService.chapterForTrainer(chapterId, trainerId);
        CodingExercise exercise = exerciseRepository.findByChapterId(chapterId)
                .orElseThrow(CodingExerciseNotFoundException::new);

        draftRepository.deleteByExerciseId(exercise.getId());
        exerciseRepository.delete(exercise);
        courseService.markForReview(chapter.getCourse());
        activityLogger.recordAs(trainerId, ActivityAction.CODING_EXERCISE_DELETED,
                ActivityTargetType.CHAPTER, chapterId, chapter.getTitle(),
                "Episode coding tool · " + chapter.getCourse().getTitle());
    }

    @Transactional
    public void deleteForQuiz(Long chapterId, Long trainerId) {
        Chapter chapter = courseService.chapterForTrainer(chapterId, trainerId);
        Quiz quiz = requireQuiz(chapter);
        CodingExercise exercise = exerciseRepository.findByQuizId(quiz.getId())
                .orElseThrow(CodingExerciseNotFoundException::new);

        draftRepository.deleteByExerciseId(exercise.getId());
        exerciseRepository.delete(exercise);
        courseService.markForReview(chapter.getCourse());
        activityLogger.recordAs(trainerId, ActivityAction.CODING_EXERCISE_DELETED,
                ActivityTargetType.CHAPTER, chapterId, chapter.getTitle(),
                "Quiz coding tool · " + chapter.getCourse().getTitle());
    }

    @Transactional(readOnly = true)
    public CodingExerciseResponse learnerForChapter(Long chapterId, Long userId) {
        Chapter chapter = requireOpenChapter(chapterId);
        requireAccess(userId, chapter.getCourse().getId());
        CodingExercise exercise = exerciseRepository.findByChapterId(chapterId)
                .orElseThrow(CodingExerciseNotFoundException::new);
        return CodingExerciseResponse.from(exercise, false);
    }

    @Transactional(readOnly = true)
    public CodingExerciseResponse learnerForQuiz(Long chapterId, Long userId) {
        Chapter chapter = requireOpenChapter(chapterId);
        requireAccess(userId, chapter.getCourse().getId());
        Quiz quiz = requireQuiz(chapter);
        CodingExercise exercise = exerciseRepository.findByQuizId(quiz.getId())
                .orElseThrow(CodingExerciseNotFoundException::new);
        return CodingExerciseResponse.from(exercise, false);
    }

    @Transactional(readOnly = true)
    public CodingDraftResponse draft(Long exerciseId, Long userId) {
        CodingExercise exercise = requireLearnerExercise(exerciseId, userId);
        CodingDraft draft = draftRepository.findByExerciseIdAndLearnerId(exercise.getId(), userId)
                .orElseThrow(CodingDraftNotFoundException::new);
        return CodingDraftResponse.from(draft);
    }

    @Transactional
    public CodingDraftResponse saveDraft(Long exerciseId,
                                         Long userId,
                                         CodingDraftRequest request) {
        CodingExercise exercise = requireLearnerExercise(exerciseId, userId);

        String code = request.getCode() == null ? "" : request.getCode();
        if (code.length() > MAX_CODE) {
            throw bad("Keep the code under " + MAX_CODE + " characters.");
        }

        LocalDateTime now = LocalDateTime.now();
        CodingDraft draft = draftRepository.findByExerciseIdAndLearnerId(exercise.getId(), userId)
                .orElseGet(() -> CodingDraft.builder()
                        .exercise(exercise)
                        .learner(userRepository.getReferenceById(userId))
                        .build());
        draft.setCode(code);
        draft.setLastSavedAt(now);
        if (request.getCompleted() != null) {
            if (request.getCompleted()) {
                if (draft.getCompletedAt() == null) {
                    draft.setCompletedAt(now);
                }
            } else {
                draft.setCompletedAt(null);
            }
        }
        return CodingDraftResponse.from(draftRepository.save(draft));
    }

    private CodingExercise requireLearnerExercise(Long exerciseId, Long userId) {
        CodingExercise exercise = exerciseRepository.findById(exerciseId)
                .orElseThrow(CodingExerciseNotFoundException::new);
        Chapter chapter = targetChapter(exercise);
        requireOpenChapter(chapter.getId());
        requireAccess(userId, chapter.getCourse().getId());
        return exercise;
    }

    private Chapter targetChapter(CodingExercise exercise) {
        if (exercise.getChapter() != null && exercise.getQuiz() == null) {
            return exercise.getChapter();
        }
        if (exercise.getChapter() == null && exercise.getQuiz() != null) {
            return exercise.getQuiz().getChapter();
        }
        throw new CodingExerciseNotFoundException();
    }

    private Quiz requireQuiz(Chapter chapter) {
        return quizRepository.findByChapterId(chapter.getId())
                .orElseThrow(QuizNotFoundException::new);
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

    private VerifiedCoding verify(CodingExerciseRequest request) {
        String title = trimToNull(request.getTitle());
        if (title == null) {
            title = "Coding practice";
        }
        if (title.length() > MAX_TITLE) {
            throw bad("Keep the title under " + MAX_TITLE + " characters.");
        }

        String prompt = request.getPrompt() == null ? "" : request.getPrompt().trim();
        if (prompt.isEmpty()) {
            throw bad("Add the coding tool prompt.");
        }
        if (prompt.length() > MAX_PROMPT) {
            throw bad("Keep the prompt under " + MAX_PROMPT + " characters.");
        }

        CodingLanguage language = parseLanguage(request.getLanguage());

        String starterCode = request.getStarterCode() == null ? "" : request.getStarterCode();
        if (starterCode.isBlank()) {
            throw bad("Add the starter code.");
        }
        if (starterCode.length() > MAX_CODE) {
            throw bad("Keep the starter code under " + MAX_CODE + " characters.");
        }

        String expectedOutput = trimToNull(request.getExpectedOutput());
        if ((language == CodingLanguage.PYTHON || language == CodingLanguage.JAVA)
                && expectedOutput == null) {
            throw bad("Python and Java tools need the expected output.");
        }
        if (expectedOutput != null && expectedOutput.length() > MAX_CODE) {
            throw bad("Keep the expected output under " + MAX_CODE + " characters.");
        }

        String solutionCode = trimToNull(request.getSolutionCode());
        if (solutionCode != null && solutionCode.length() > MAX_CODE) {
            throw bad("Keep the solution under " + MAX_CODE + " characters.");
        }

        return new VerifiedCoding(title, prompt, language, starterCode, expectedOutput, solutionCode);
    }

    private void apply(CodingExercise exercise, VerifiedCoding verified, LocalDateTime now) {
        exercise.setTitle(verified.title());
        exercise.setPrompt(verified.prompt());
        exercise.setLanguage(verified.language());
        exercise.setStarterCode(verified.starterCode());
        exercise.setExpectedOutput(verified.expectedOutput());
        exercise.setSolutionCode(verified.solutionCode());
        exercise.setUpdatedAt(now);
    }

    private CodingLanguage parseLanguage(String raw) {
        if (raw == null || raw.isBlank()) {
            throw bad("Choose a language.");
        }
        String clean = raw.trim().toUpperCase();
        return switch (clean) {
            case "HTML_CSS", "HTML", "CSS" -> CodingLanguage.HTML_CSS;
            case "JAVASCRIPT", "JS" -> CodingLanguage.JAVASCRIPT;
            case "PYTHON", "PY" -> CodingLanguage.PYTHON;
            case "JAVA" -> CodingLanguage.JAVA;
            default -> throw bad("The language must be HTML_CSS, JAVASCRIPT, PYTHON or JAVA.");
        };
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

    private record VerifiedCoding(String title,
                                  String prompt,
                                  CodingLanguage language,
                                  String starterCode,
                                  String expectedOutput,
                                  String solutionCode) {
    }
}
