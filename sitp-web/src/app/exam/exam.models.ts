export type ExamQuestionType = 'SINGLE_CHOICE' | 'MULTIPLE_CHOICE';

export interface ExamOption {
  id: number;
  text: string;
  correct: boolean | null;
  position: number;
}

export interface ExamQuestion {
  id: number;
  prompt: string;
  type: ExamQuestionType;
  position: number;
  options: ExamOption[];
}

export interface ExamBank {
  id: number;
  courseId: number;
  title: string;
  questionCount: number;
  passPercent: number;
  timeLimitMinutes: number;
  maxAttempts: number;
  cooldownDays: number;
  randomise: boolean;
  version: number;
  questions: ExamQuestion[];
  attemptCount: number | null;
  passCount: number | null;
}

export interface ExamSummary {
  id: number;
  courseId: number;
  title: string;
  questionCount: number;
  passPercent: number;
  timeLimitMinutes: number;
  maxAttempts: number;
  cooldownDays: number;
  randomise: boolean;
  bankSize: number;
  bankReady: boolean;
  attemptsUsed: number;
  attemptsLeft: number;
  extraAttemptGranted: boolean;
  cooldownEndsAt: string | null;
  passed: boolean;
}

export interface ExamStartOption {
  id: number;
  text: string;
  position: number;
}

export interface ExamStartQuestion {
  id: number;
  prompt: string;
  type: ExamQuestionType;
  position: number;
  selectedOptionIds: number[];
  options: ExamStartOption[];
}

export interface ExamStart {
  attemptId: number;
  examId: number;
  title: string;
  attemptNumber: number;
  cycleNumber: number;
  passPercent: number;
  timeLimitMinutes: number;
  startedAt: string;
  expiresAt: string;
  serverNow: string;
  attemptsLeft: number;
  questions: ExamStartQuestion[];
}

export interface ExamQuestionResult {
  questionId: number;
  prompt: string;
  selectedOptionIds: number[];
  correct: boolean;
}

export type ExamAttemptStatus = 'IN_PROGRESS' | 'SUBMITTED' | 'EXPIRED';

export interface ExamResult {
  attemptId: number;
  attemptNumber: number;
  cycleNumber: number;
  status: ExamAttemptStatus;
  scorePercent: number;
  passPercent: number;
  passed: boolean;
  correctCount: number;
  questionCount: number;
  submittedAt: string;
  late: boolean;
  attemptsLeft: number;
  cooldownEndsAt: string | null;
  questions: ExamQuestionResult[];
}

export interface ExamAttempt {
  id: number;
  attemptNumber: number;
  cycleNumber: number;
  status: ExamAttemptStatus;
  scorePercent: number | null;
  passPercent: number;
  passed: boolean | null;
  correctCount: number | null;
  questionCount: number;
  startedAt: string;
  submittedAt: string | null;
  expiresAt: string;
  late: boolean;
}

export interface ExamDraftOption {
  text: string;
  correct: boolean;
}

export interface ExamDraftQuestion {
  prompt: string;
  type: ExamQuestionType;
  options: ExamDraftOption[];
}

export interface ExamDraft {
  title: string;
  questionCount: number;
  passPercent: number;
  timeLimitMinutes: number;
  maxAttempts: number;
  cooldownDays: number;
  randomise: boolean;
  questions: ExamDraftQuestion[];
}
