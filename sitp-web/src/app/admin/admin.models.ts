export interface AdminMoneyMethod {
  method: string;
  count: number;
  amount: number;
}

export interface AdminMoneyDay {
  date: string;
  collected: number;
  requested: number;
}

export interface AdminMoney {
  collected: number;
  awaiting: number;
  pendingCount: number;
  collectedLast30: number;
  byMethod: AdminMoneyMethod[];
  last30Days: AdminMoneyDay[];
}

export interface AdminPeople {
  total: number;
  enabled: number;
  disabled: number;
  newLast7: number;
  newLast30: number;
  byRole: Record<string, number>;
  byAccountType: Record<string, number>;
}

export interface AdminCategoryCount {
  id: number;
  name: string;
  courses: number;
}

export interface AdminCatalog {
  total: number;
  byStatus: Record<string, number>;
  uncategorised: number;
  trainersWithCourses: number;
  categories: AdminCategoryCount[];
}

export interface AdminAccess {
  total: number;
  active: number;
  claimed: number;
  revoked: number;
  redeemedLast30: number;
}

export interface AdminPendingReview {
  id: number;
  title: string;
  trainerName: string;
  submittedAt: string | null;
  ageDays: number | null;
}

export interface AdminPendingPayment {
  id: number;
  amount: number;
  method: string;
  buyerName: string;
  courseTitle: string;
  createdAt: string | null;
  ageDays: number | null;
}

export interface AdminAttention {
  reviews: AdminPendingReview[];
  payments: AdminPendingPayment[];
  oldestReviewDays: number | null;
  oldestPaymentDays: number | null;
}

export interface AdminTrainerActivity {
  trainerId: number;
  name: string;
  courses: number;
  approved: number;
  learners: number;
  revenue: number;
}

export type ActivitySource = 'RECORDED' | 'EARLIER';

export interface ActivityRow {
  id: number | null;
  actorId: number | null;
  actorName: string | null;
  actorRole: string | null;
  action: string;
  targetType: string | null;
  targetId: number | null;
  targetLabel: string | null;
  detail: string | null;
  createdAt: string;
  source: ActivitySource;
}

export interface AdminOverview {
  generatedAt: string;
  money: AdminMoney;
  people: AdminPeople;
  catalog: AdminCatalog;
  access: AdminAccess;
  attention: AdminAttention;
  trainers: AdminTrainerActivity[];
  recentActivity: ActivityRow[];
}

export interface AdminOperations {
  generatedAt: string;
  pendingReviews: number;
  pendingPayments: number;
  activeCodes: number;
  totalCourses: number;
  attention: AdminAttention;
  recentActivity: ActivityRow[];
}

export interface ActivityPage {
  items: ActivityRow[];
  page: number;
  size: number;
  total: number;
  totalPages: number;
  auditStartedAt: string | null;
  earlier: ActivityRow[];
}

export interface AdminUserRow {
  id: number;
  username: string;
  email: string;
  fullName: string;
  role: string;
  accountType: string;
  enabled: boolean;
  profilePictureUrl: string | null;
  createdAt: string | null;
}

export interface AdminUserPage {
  items: AdminUserRow[];
  total: number;
  page: number;
  size: number;
  totalPages: number;
}

export interface AdminRevenuePoint {
  date: string;
  collected: number;
  requested: number;
}

export interface AdminRevenueOption {
  id: number;
  name: string;
}

export interface AdminRevenue {
  generatedAt: string;
  period: string;
  granularity: 'DAY' | 'MONTH';
  from: string;
  to: string;
  collected: number;
  requested: number;
  collectedCount: number;
  requestedCount: number;
  points: AdminRevenuePoint[];
  courses: AdminRevenueOption[];
  trainers: AdminRevenueOption[];
  learners: AdminRevenueOption[];
}

export interface NewAdminUser {
  email: string;
  username: string;
  password: string;
  firstName: string;
  lastName: string;
  role: string;
  accountType: string;
  enabled?: boolean;
}

export interface CertificateSettings {
  institutionLine: string;
  certificateTitle: string;
  signatoryName: string;
  signatoryTitle: string;
  footerNote: string | null;
  signatureUrl: string | null;
  logoUrl: string | null;
  logoMode: string;
  ready: boolean;
  updatedAt: string | null;
  updatedByName: string | null;
}

export interface CertificateRow {
  id: number;
  serial: string;
  holderName: string;
  holderEmail: string;
  courseTitle: string;
  issuedAt: string;
  issuedByName: string | null;
  issuedByOverride: boolean;
  overrideReason: string | null;
}

export interface AdminCourseResultSummary {
  courseId: number;
  courseTitle: string;
  trainerName: string | null;
  chaptersTotal: number;
  chaptersCompleted: number;
  chaptersComplete: boolean;
  quizAveragePercent: number | null;
  examBestPercent: number | null;
  finalGradePercent: number | null;
  passed: boolean;
  eligible: boolean;
  eligibilityReason: string;
  certificateIssued: boolean;
  certificateSerial: string | null;
  certificateOverride: boolean;
}

export interface AdminStudentPerformance {
  id: number;
  name: string;
  email: string;
  accountType: string;
  courses: number;
  completedChapters: number;
  totalChapters: number;
  progressPercent: number;
  certificates: number;
  chaptersComplete: boolean;
  testsPassed: boolean | null;
  grade: number | null;
  eligibility: boolean;
  eligibilityReason: string;
  certificateIssued: boolean;
  certificateEligible: boolean;
  certificateStatus: string;
  lastActivityAt: string | null;
  results: AdminCourseResultSummary[];
}

export interface AdminTrainerPerformance {
  id: number;
  name: string;
  email: string;
  courses: number;
  approvedCourses: number;
  learners: number;
  averageRating: number;
  ratingCount: number;
}

export interface AdminPerformance {
  generatedAt: string;
  assessment: {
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
  };
  students: AdminStudentPerformance[];
  trainers: AdminTrainerPerformance[];
}
