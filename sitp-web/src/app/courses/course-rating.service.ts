import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { API_URL } from '../core/api-url';

export interface CourseRatingSummary {
  courseId: number;
  average: number;
  count: number;
  myStars: number | null;
  myComment: string | null;
}

@Injectable({ providedIn: 'root' })
export class CourseRatingService {
  private http = inject(HttpClient);

  get(courseId: number) {
    return this.http.get<CourseRatingSummary>(`${API_URL}/courses/${courseId}/rating`);
  }

  rate(courseId: number, stars: number, comment: string) {
    let body = new HttpParams().set('stars', String(stars));
    const trimmed = comment.trim();
    if (trimmed) {
      body = body.set('comment', trimmed);
    }
    return this.http.post<CourseRatingSummary>(`${API_URL}/courses/${courseId}/rating`, body);
  }
}
