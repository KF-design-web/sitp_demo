import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { API_URL } from '../core/api-url';
import { CourseSummary } from '../courses/courses.models';

export interface PublicTrainer {
  id: number;
  firstName: string;
  lastName: string;
  profilePictureUrl: string | null;
  bio: string | null;
  courses: CourseSummary[];
}

@Injectable({ providedIn: 'root' })
export class PublicTrainerService {
  private readonly http = inject(HttpClient);

  profile(id: number) {
    return this.http.get<PublicTrainer>(`${API_URL}/trainers/${id}`);
  }
}
