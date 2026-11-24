export interface CreatedCode {
  id: number;
  code: string;
  courseId: number;
  courseTitle: string;
  status: 'ACTIVE' | 'REVOKED';
  redeemedAt?: string | null;
  revokedAt?: string | null;
  claimantUsername?: string | null;
  createdAt?: string | null;
}

export interface CodeFilters {
  courseId?: number | null;
  status?: 'ACTIVE' | 'REVOKED' | '';
  claimed?: boolean | null;
  createdFrom?: string;
  createdTo?: string;
  revokedFrom?: string;
  revokedTo?: string;
  search?: string;
  claimant?: string;
  sort?: 'newest' | 'oldest';
}

export interface RedeemConfirmation {
  courseId: number;
  courseTitle: string;
  accessUntil: string;
}
