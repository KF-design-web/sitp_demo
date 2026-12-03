import { Injectable, inject, signal } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { tap } from 'rxjs';
import { API_URL } from '../core/api-url';
import { NotificationPage } from './notification.models';

@Injectable({ providedIn: 'root' })
export class NotificationService {
  private http = inject(HttpClient);

  readonly unread = signal(0);

  list(unreadOnly: boolean, page: number, size = 20) {
    let params = new HttpParams()
      .set('unread', String(unreadOnly))
      .set('page', String(page))
      .set('size', String(size));
    return this.http
      .get<NotificationPage>(`${API_URL}/notifications`, { params })
      .pipe(tap((pageResult) => this.unread.set(pageResult.unreadCount)));
  }

  refreshUnread() {
    return this.http
      .get<{ unread: number }>(`${API_URL}/notifications/unread-count`)
      .pipe(tap((result) => this.unread.set(result.unread)));
  }

  markRead(id: number) {
    return this.http
      .post<void>(`${API_URL}/notifications/${id}/read`, null)
      .pipe(tap(() => this.unread.update((count) => Math.max(count - 1, 0))));
  }

  markAllRead() {
    return this.http
      .post<void>(`${API_URL}/notifications/read-all`, null)
      .pipe(tap(() => this.unread.set(0)));
  }
}
