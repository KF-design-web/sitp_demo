export type CodingLanguage = 'HTML_CSS' | 'JAVASCRIPT' | 'PYTHON' | 'JAVA';

export type CodingTargetType = 'CHAPTER' | 'QUIZ';

export interface CodingExercise {
  id: number;
  targetType: CodingTargetType;
  chapterId: number;
  quizId: number | null;
  title: string;
  prompt: string;
  language: CodingLanguage;
  starterCode: string;
  expectedOutput: string | null;
  solutionCode: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface CodingExerciseDraft {
  title: string;
  prompt: string;
  language: CodingLanguage;
  starterCode: string;
  expectedOutput: string;
  solutionCode: string;
}

export interface CodingDraft {
  exerciseId: number;
  code: string;
  completed: boolean;
  completedAt: string | null;
  lastSavedAt: string;
}

export interface CodingSave {
  code: string;
  completed: boolean;
}
