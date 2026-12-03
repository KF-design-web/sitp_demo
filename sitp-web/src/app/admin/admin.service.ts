import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { API_URL } from '../core/api-url';
import {
  ActivityPage,
  AdminOperations,
  AdminOverview,
  AdminPerformance,
  AdminRevenue,
  AdminUserPage,
  AdminUserRow,
  CertificateRow,
  CertificateSettings,
  NewAdminUser,
} from './admin.models';

export interface ActivityFilters {
  actor?: string;
  action?: string;
  targetType?: string;
  from?: string;
  to?: string;
  page?: number;
  size?: number;
}

export interface UserFilters {
  search?: string;
  role?: string;
  accountType?: string;
  enabled?: boolean | null;
  page?: number;
  size?: number;
}

export interface RevenueFilters {
  period?: string;
  courseId?: number | null;
  trainerId?: number | null;
  learnerId?: number | null;
}

@Injectable({ providedIn: 'root' })
export class AdminService {
  private http = inject(HttpClient);

  overview() {
    return this.http.get<AdminOverview>(`${API_URL}/admin/dashboard/overview`);
  }

  operations() {
    return this.http.get<AdminOperations>(`${API_URL}/admin/dashboard/operations`);
  }

  performance() {
    return this.http.get<AdminPerformance>(`${API_URL}/admin/performance`);
  }

  activity(filters: ActivityFilters) {
    let params = new HttpParams();
    if (filters.actor) params = params.set('actor', filters.actor);
    if (filters.action) params = params.set('action', filters.action);
    if (filters.targetType) params = params.set('targetType', filters.targetType);
    if (filters.from) params = params.set('from', filters.from);
    if (filters.to) params = params.set('to', filters.to);
    params = params.set('page', String(filters.page ?? 0));
    params = params.set('size', String(filters.size ?? 20));
    return this.http.get<ActivityPage>(`${API_URL}/admin/activity`, { params });
  }

  users(filters: UserFilters) {
    let params = new HttpParams();
    if (filters.search) params = params.set('search', filters.search);
    if (filters.role) params = params.set('role', filters.role);
    if (filters.accountType) params = params.set('accountType', filters.accountType);
    if (filters.enabled !== null && filters.enabled !== undefined) {
      params = params.set('enabled', String(filters.enabled));
    }
    params = params.set('page', String(filters.page ?? 0));
    params = params.set('size', String(filters.size ?? 20));
    return this.http.get<AdminUserPage>(`${API_URL}/admin/users`, { params });
  }

  revenue(filters: RevenueFilters) {
    let params = new HttpParams().set('period', filters.period ?? '30d');
    if (filters.courseId !== null && filters.courseId !== undefined) {
      params = params.set('courseId', String(filters.courseId));
    }
    if (filters.trainerId !== null && filters.trainerId !== undefined) {
      params = params.set('trainerId', String(filters.trainerId));
    }
    if (filters.learnerId !== null && filters.learnerId !== undefined) {
      params = params.set('learnerId', String(filters.learnerId));
    }
    return this.http.get<AdminRevenue>(`${API_URL}/admin/dashboard/revenue`, { params });
  }

  createUser(user: NewAdminUser) {
    let params = new HttpParams()
      .set('email', user.email.trim())
      .set('username', user.username.trim())
      .set('password', user.password)
      .set('firstName', user.firstName.trim())
      .set('lastName', user.lastName.trim())
      .set('role', user.role)
      .set('accountType', user.accountType);
    if (user.enabled !== undefined) {
      params = params.set('enabled', String(user.enabled));
    }
    return this.http.post<AdminUserRow>(`${API_URL}/admin/users`, null, { params });
  }

  setUserEnabled(id: number, enabled: boolean) {
    return this.http.post<AdminUserRow>(
      `${API_URL}/admin/users/${id}/status`,
      null,
      { params: new HttpParams().set('enabled', String(enabled)) }
    );
  }

  deleteUser(id: number) {
    return this.http.delete<void>(`${API_URL}/admin/users/${id}`);
  }

  certificateSettings() {
    return this.http.get<CertificateSettings>(`${API_URL}/admin/certificate-settings`);
  }

  saveCertificateSettings(payload: CertificateSettingsPayload) {
    let params = new HttpParams()
      .set('institutionLine', payload.institutionLine.trim())
      .set('certificateTitle', payload.certificateTitle.trim())
      .set('signatoryName', payload.signatoryName.trim())
      .set('signatoryTitle', payload.signatoryTitle.trim())
      .set('footerNote', payload.footerNote.trim())
      .set('signatureUrl', payload.signatureUrl.trim())
      .set('logoUrl', payload.logoUrl.trim())
      .set('logoMode', payload.logoMode);
    return this.http.put<CertificateSettings>(`${API_URL}/admin/certificate-settings`, null, { params });
  }

  certificates() {
    return this.http.get<CertificateRow[]>(`${API_URL}/admin/certificates`);
  }

  issueCertificate(
    email: string,
    courseId: number,
    courseTitle: string,
    override = false,
    overrideReason = '',
  ) {
    let params = new HttpParams()
      .set('email', email.trim())
      .set('courseId', String(courseId))
      .set('courseTitle', courseTitle.trim());
    if (override) {
      params = params.set('override', 'true').set('overrideReason', overrideReason.trim());
    }
    return this.http.post<CertificateRow>(`${API_URL}/admin/certificates`, null, { params });
  }

  emailCertificate(id: number) {
    return this.http.post<void>(
      `${API_URL}/admin/certificates/${id}/email`,
      null,
      { params: new HttpParams().set('format', 'LINK') }
    );
  }
}

export interface CertificateSettingsPayload {
  institutionLine: string;
  certificateTitle: string;
  signatoryName: string;
  signatoryTitle: string;
  footerNote: string;
  signatureUrl: string;
  logoUrl: string;
  logoMode: string;
}
