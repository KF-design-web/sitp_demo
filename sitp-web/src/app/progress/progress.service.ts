import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { API_URL } from '../core/api-url';

export interface ChapterProgress {
  chapterId: number;
  status: string;
  positionSeconds: number;
  lastWatchedAt: string | null;
}

export interface CourseProgress {
  courseId: number;
  percent: number;
  completedChapters: number;
  totalChapters: number;
  resumeChapterId: number | null;
  chapters: ChapterProgress[];
}

@Injectable({ providedIn: 'root' })
export class ProgressService {
  private http = inject(HttpClient);

  save(chapterId: number, status: string, positionSeconds: number) {
    const params = new HttpParams()
      .set('status', status)
      .set('positionSeconds', String(positionSeconds));
    return this.http.put<ChapterProgress>(
      `${API_URL}/chapters/${chapterId}/progress`,
      params,
    );
  }

  course(courseId: number) {
    return this.http.get<CourseProgress>(`${API_URL}/courses/${courseId}/progress`);
  }
}
