import { CategoryRef } from '../courses/courses.models';

export type CourseStatus = 'PENDING' | 'APPROVED' | 'REJECTED';

export interface TrainerCourse {
  id: number;
  title: string;
  description: string;
  labels: string | null;
  thumbnailUrl: string | null;
  targetAudience: 'INTERN' | 'OUTSIDER';
  price?: number | null;
  priceVisible: boolean;
  status: CourseStatus;
  reviewNote?: string | null;
  category?: CategoryRef | null;
}

export interface TrainerChapter {
  id: number;
  courseId: number;
  title: string;
  description: string;
  labels: string | null;
  videoUrl: string | null;
  thumbnailUrl: string | null;
  position: number;
}

export interface TrainerCourseDetail {
  id: number;
  title: string;
  description: string;
  labels: string | null;
  thumbnailUrl: string | null;
  targetAudience: 'INTERN' | 'OUTSIDER';
  price?: number | null;
  priceVisible: boolean;
  status: CourseStatus;
  reviewNote?: string | null;
  category?: CategoryRef | null;
  chapters: TrainerChapter[];
}

export interface ReviewCourse {
  id: number;
  title: string;
  description: string;
  labels: string | null;
  thumbnailUrl: string | null;
  targetAudience: 'INTERN' | 'OUTSIDER';
  price?: number | null;
  status: CourseStatus;
  reviewNote?: string | null;
  reviewedAt?: string | null;
  reviewedBy?: string | null;
  trainerId: number | null;
  trainerName: string | null;
  category?: CategoryRef | null;
}

export interface TrainerPayment {
  id: number;
  uploaderName: string;
  uploaderUsername: string;
  courseId: number;
  courseTitle: string;
  paymentMethod: string;
  amount: number;
  status: 'PENDING' | 'APPROVED' | 'REJECTED';
  createdAt: string;
  decidedAt: string | null;
}

export interface CourseFormValues {
  title: string;
  description: string;
  labels: string;
  thumbnailUrl: string;
  targetAudience?: 'INTERN' | 'OUTSIDER';
  price?: string;
  categoryId?: string;
}

export interface EpisodeFormValues {
  title: string;
  description: string;
  labels: string;
  videoUrl: string;
  thumbnailUrl: string;
  position?: string;
}
