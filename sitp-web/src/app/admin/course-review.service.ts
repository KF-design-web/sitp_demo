import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { API_URL } from '../core/api-url';
import { ReviewCourse } from '../trainer/trainer.models';

@Injectable({ providedIn: 'root' })
export class CourseReviewService {
  private http = inject(HttpClient);

  list() {
    return this.http.get<ReviewCourse[]>(`${API_URL}/admin/courses/review`);
  }

  history() {
    return this.http.get<ReviewCourse[]>(`${API_URL}/admin/courses/history`);
  }

  approve(courseId: number) {
    return this.http.post<ReviewCourse>(`${API_URL}/admin/courses/${courseId}/approve`, null);
  }

  reject(courseId: number, reason: string) {
    return this.http.post<ReviewCourse>(
      `${API_URL}/admin/courses/${courseId}/reject`,
      new HttpParams().set('reason', reason)
    );
  }
}
