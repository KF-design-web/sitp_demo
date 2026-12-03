import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { API_URL } from '../core/api-url';
import { CodingDraft, CodingExercise, CodingExerciseDraft } from './coding.models';

@Injectable({ providedIn: 'root' })
export class CodingService {
  private http = inject(HttpClient);

  trainerChapter(chapterId: number) {
    return this.http.get<CodingExercise>(
      `${API_URL}/trainer/chapters/${chapterId}/coding-exercise`,
    );
  }

  saveChapter(chapterId: number, draft: CodingExerciseDraft) {
    return this.http.put<CodingExercise>(
      `${API_URL}/trainer/chapters/${chapterId}/coding-exercise`,
      this.form(draft),
    );
  }

  removeChapter(chapterId: number) {
    return this.http.delete<void>(
      `${API_URL}/trainer/chapters/${chapterId}/coding-exercise`,
    );
  }

  trainerQuiz(chapterId: number) {
    return this.http.get<CodingExercise>(
      `${API_URL}/trainer/chapters/${chapterId}/quiz/coding-exercise`,
    );
  }

  saveQuiz(chapterId: number, draft: CodingExerciseDraft) {
    return this.http.put<CodingExercise>(
      `${API_URL}/trainer/chapters/${chapterId}/quiz/coding-exercise`,
      this.form(draft),
    );
  }

  removeQuiz(chapterId: number) {
    return this.http.delete<void>(
      `${API_URL}/trainer/chapters/${chapterId}/quiz/coding-exercise`,
    );
  }

  learnerChapter(chapterId: number) {
    return this.http.get<CodingExercise>(
      `${API_URL}/chapters/${chapterId}/coding-exercise`,
    );
  }

  learnerQuiz(chapterId: number) {
    return this.http.get<CodingExercise>(
      `${API_URL}/chapters/${chapterId}/quiz/coding-exercise`,
    );
  }

  draft(exerciseId: number) {
    return this.http.get<CodingDraft>(
      `${API_URL}/coding-exercises/${exerciseId}/draft`,
    );
  }

  saveDraft(exerciseId: number, code: string, completed: boolean) {
    const body = new HttpParams()
      .set('code', code)
      .set('completed', String(completed));
    return this.http.put<CodingDraft>(
      `${API_URL}/coding-exercises/${exerciseId}/draft`,
      body,
    );
  }

  private form(draft: CodingExerciseDraft): HttpParams {
    return new HttpParams()
      .set('title', draft.title)
      .set('prompt', draft.prompt)
      .set('language', draft.language)
      .set('starterCode', draft.starterCode)
      .set('expectedOutput', draft.expectedOutput)
      .set('solutionCode', draft.solutionCode);
  }
}
