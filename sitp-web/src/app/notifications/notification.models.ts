export type NotificationType =
  | 'QUIZ_SUBMITTED'
  | 'EXAM_SUBMITTED'
  | 'QUIZ_RETAKE_GRANTED'
  | 'EXAM_RETAKE_GRANTED'
  | 'CERTIFICATE_OVERRIDE_ISSUED';

export interface AppNotification {
  id: number;
  type: NotificationType;
  learnerId: number;
  learnerName: string;
  courseId: number;
  courseTitle: string;
  chapterId: number | null;
  chapterTitle: string | null;
  quizAttemptId: number | null;
  examAttemptId: number | null;
  scorePercent: number | null;
  createdAt: string;
  readAt: string | null;
  read: boolean;
}

export interface NotificationPage {
  items: AppNotification[];
  page: number;
  size: number;
  total: number;
  totalPages: number;
  unreadCount: number;
}
