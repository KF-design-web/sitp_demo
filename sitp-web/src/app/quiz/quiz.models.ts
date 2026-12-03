export type QuestionType = 'SINGLE_CHOICE' | 'MULTIPLE_CHOICE';

export interface QuizOption {
  id: number;
  text: string;
  correct: boolean | null;
}

export interface QuizQuestion {
  id: number;
  prompt: string;
  type: QuestionType;
  position: number;
  options: QuizOption[];
}

export interface Quiz {
  id: number;
  chapterId: number;
  title: string;
  passPercent: number;
  questions: QuizQuestion[];
  attemptCount: number | null;
  passCount: number | null;
}

export interface QuizAttempt {
  id: number;
  scorePercent: number;
  passed: boolean;
  graded: boolean;
  superseded: boolean;
  correctCount: number;
  questionCount: number;
  submittedAt: string;
}

export interface QuizQuestionResult {
  questionId: number;
  prompt: string;
  selectedOptionIds: number[];
  correctOptionIds: number[];
  correct: boolean;
}

export interface QuizResult {
  attemptId: number;
  scorePercent: number;
  passPercent: number;
  passed: boolean;
  graded: boolean;
  correctCount: number;
  questionCount: number;
  submittedAt: string;
  questions: QuizQuestionResult[];
}

export interface QuizOptionDraft {
  text: string;
  correct: boolean;
}

export interface QuizQuestionDraft {
  prompt: string;
  type: QuestionType;
  options: QuizOptionDraft[];
}

export interface QuizDraft {
  title: string;
  passPercent: number;
  questions: QuizQuestionDraft[];
}
