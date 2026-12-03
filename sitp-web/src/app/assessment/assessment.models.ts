export interface AssessmentSettings {
  quizWeightPercent: number;
  examWeightPercent: number;
  passGradePercent: number;
  examPassPercent: number;
  examQuestionCount: number;
  examMaxAttempts: number;
  examCooldownDays: number;
  examTimeLimitMinutes: number;
  certificateThresholdPercent: number;
  updatedAt: string | null;
  updatedByName: string | null;
}

export interface QuizResultRow {
  chapterId: number;
  chapterTitle: string;
  chapterPosition: number;
  quizId: number;
  quizTitle: string;
  passPercent: number;
  questionCount: number;
  gradedScorePercent: number | null;
  gradedPassed: boolean | null;
  gradedAttemptId: number | null;
  gradedAt: string | null;
  practiceBestPercent: number | null;
  attemptCount: number;
  grantedRetakeAvailable: boolean;
}

export interface ExamAttemptRow {
  id: number;
  attemptNumber: number;
  cycleNumber: number;
  status: 'IN_PROGRESS' | 'SUBMITTED' | 'EXPIRED';
  scorePercent: number;
  passed: boolean;
  late: boolean;
  startedAt: string;
  submittedAt: string | null;
}

export interface CertificateResultRow {
  id: number;
  serial: string;
  issuedAt: string;
  issuedByOverride: boolean;
  overrideReason: string | null;
  finalGradePercent: number | null;
  examPercent: number | null;
  quizAveragePercent: number | null;
  requirementPercent: number | null;
}

export interface CourseResult {
  courseId: number;
  courseTitle: string;
  courseStatus: string;
  trainerName: string | null;
  learnerId: number | null;
  learnerName: string | null;
  learnerEmail: string | null;
  chaptersTotal: number;
  chaptersCompleted: number;
  chaptersComplete: boolean;
  quizCount: number;
  gradedQuizCount: number;
  quizAveragePercent: number | null;
  examExists: boolean;
  examId: number | null;
  examBestPercent: number | null;
  examPassed: boolean | null;
  examAttemptsUsed: number;
  examAttemptsMax: number;
  extraAttemptGranted: boolean;
  finalGradePercent: number | null;
  passed: boolean;
  eligible: boolean;
  eligibilityReasons: string[];
  quizzes: QuizResultRow[];
  examAttempts: ExamAttemptRow[];
  certificate: CertificateResultRow | null;
  quizWeightPercent: number;
  examWeightPercent: number;
  passGradePercent: number;
  certificateThresholdPercent: number;
  generatedAt: string;
}

export interface LearnerResults {
  learnerId: number;
  learnerName: string;
  learnerEmail: string;
  accountType: string;
  results: CourseResult[];
}

export interface CourseResults {
  courseId: number;
  courseTitle: string;
  trainerName: string | null;
  learners: CourseResult[];
}

export type AssessmentGrantKind = 'QUIZ_GRADED_RETAKE' | 'EXAM_EXTRA_ATTEMPT';

export interface AssessmentGrantRequest {
  learnerId: number;
  courseId: number;
  kind: AssessmentGrantKind;
  quizId?: number | null;
  examId?: number | null;
  reason: string;
}

export interface AssessmentGrantRow {
  id: number;
  learnerId: number;
  learnerName: string;
  courseId: number;
  courseTitle: string;
  kind: AssessmentGrantKind;
  quizId: number | null;
  examId: number | null;
  reason: string;
  grantedAt: string;
  grantedByName: string | null;
  consumedAt: string | null;
}
