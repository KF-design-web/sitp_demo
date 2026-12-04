import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { API_URL } from '../core/api-url';
import { AdminTrainerPayout, TrainerPayout } from './payout.models';

@Injectable({ providedIn: 'root' })
export class PayoutService {
  private http = inject(HttpClient);

  trainerPayouts() {
    return this.http.get<TrainerPayout>(`${API_URL}/trainer/payouts`);
  }

  adminTrainerPayouts() {
    return this.http.get<AdminTrainerPayout[]>(`${API_URL}/admin/trainer-payouts`);
  }

  setTrainerShare(trainerId: number, percent: number) {
    return this.http.put<AdminTrainerPayout>(
      `${API_URL}/admin/trainer-payouts/${trainerId}`,
      null,
      { params: new HttpParams().set('percent', String(percent)) },
    );
  }
}
