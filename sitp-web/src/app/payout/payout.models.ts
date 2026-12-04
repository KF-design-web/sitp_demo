export interface TrainerPayoutCourse {
  courseId: number;
  courseTitle: string;
  sales: number;
  grossAmount: number;
  sharePercent: number | null;
  trainerAmount: number | null;
  platformAmount: number | null;
  lastPaymentAt: string | null;
}

export interface TrainerPayout {
  trainerId: number;
  trainerName: string;
  trainerEmail: string;
  sharePercent: number | null;
  courses: number;
  sales: number;
  grossAmount: number;
  trainerAmount: number | null;
  platformAmount: number | null;
  lastPaymentAt: string | null;
  rows: TrainerPayoutCourse[];
}

export interface AdminTrainerPayout {
  trainerId: number;
  trainerName: string;
  trainerEmail: string;
  courses: number;
  sales: number;
  grossAmount: number;
  sharePercent: number | null;
  trainerAmount: number | null;
  platformAmount: number | null;
  lastPaymentAt: string | null;
}
