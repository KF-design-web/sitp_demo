export interface UserResponse {
  id: number;
  username: string;
  email: string;
  firstName: string;
  lastName: string;
  phoneNumber: string | null;
  address: string | null;
  country: string | null;
  gender: 'MALE' | 'FEMALE' | null;
  birthdate: string | null;
  profilePictureUrl: string | null;
  bio?: string | null;
  role: string;
  accountType: string;
  enabled: boolean;
  createdAt: string;
}

export interface MyCourseResponse {
  courseId: number;
  courseTitle: string;
  firstChapterId?: number | null;
  targetAudience: string;
  codeStatus: string;
  accessUntil: string | null;
  accessValid: boolean;
  progressPercent: number;
}

export interface AuthResponse {
  user: UserResponse;
  token: string;
  expiresAt: string;
}

export interface RegisterPayload {
  email: string;
  username: string;
  password: string;
  passwordConfirm: string;
  firstName: string;
  lastName: string;
  phoneNumber?: string;
  address?: string;
  country?: string;
  gender?: 'MALE' | 'FEMALE' | null;
  birthdate?: string;
  captchaToken: string;
}

export interface LoginPayload {
  email: string;
  password: string;
  captchaToken: string;
}
