import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { API_URL } from '../core/api-url';
import { CodeFilters, CreatedCode, RedeemConfirmation } from './codes.models';

@Injectable({ providedIn: 'root' })
export class CodesService {
  private http = inject(HttpClient);

  search(filters: CodeFilters = {}) {
    let params = new HttpParams();
    if (filters.courseId != null) {
      params = params.set('courseId', String(filters.courseId));
    }
    if (filters.status) {
      params = params.set('status', filters.status);
    }
    if (filters.claimed != null) {
      params = params.set('claimed', String(filters.claimed));
    }
    if (filters.createdFrom) {
      params = params.set('createdFrom', filters.createdFrom);
    }
    if (filters.createdTo) {
      params = params.set('createdTo', filters.createdTo);
    }
    if (filters.revokedFrom) {
      params = params.set('revokedFrom', filters.revokedFrom);
    }
    if (filters.revokedTo) {
      params = params.set('revokedTo', filters.revokedTo);
    }
    if (filters.search) {
      params = params.set('search', filters.search);
    }
    if (filters.claimant) {
      params = params.set('claimant', filters.claimant);
    }
    if (filters.sort) {
      params = params.set('sort', filters.sort);
    }
    return this.http.get<CreatedCode[]>(`${API_URL}/codes`, { params });
  }

  create(courseId: number, count: number, validityDays?: number) {
    let params = new HttpParams()
      .set('courseId', String(courseId))
      .set('count', String(count));
    if (validityDays !== undefined && validityDays !== null) {
      params = params.set('validityDays', String(validityDays));
    }
    return this.http.post<CreatedCode[]>(`${API_URL}/codes`, params);
  }

  redeem(code: string) {
    return this.http.post<RedeemConfirmation>(
      `${API_URL}/codes/${encodeURIComponent(code)}/redeem`,
      null,
    );
  }

  revoke(code: string) {
    return this.http.post<CreatedCode>(
      `${API_URL}/codes/${encodeURIComponent(code)}/revoke`,
      null,
    );
  }
}
