import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { API_URL } from '../core/api-url';
import { ChapterNote } from './notes.models';

@Injectable({ providedIn: 'root' })
export class NotesService {
  private http = inject(HttpClient);

  list(chapterId: number) {
    return this.http.get<ChapterNote[]>(`${API_URL}/chapters/${chapterId}/notes`);
  }

  create(chapterId: number, body: string, timestampSeconds: number | null) {
    return this.http.post<ChapterNote>(
      `${API_URL}/chapters/${chapterId}/notes`,
      this.params(body, timestampSeconds),
    );
  }

  update(noteId: number, body: string, timestampSeconds: number | null) {
    return this.http.put<ChapterNote>(
      `${API_URL}/notes/${noteId}`,
      this.params(body, timestampSeconds),
    );
  }

  delete(noteId: number) {
    return this.http.delete<void>(`${API_URL}/notes/${noteId}`);
  }

  private params(body: string, timestampSeconds: number | null): HttpParams {
    let params = new HttpParams().set('body', body);
    if (timestampSeconds !== null) {
      params = params.set('timestampSeconds', String(timestampSeconds));
    }
    return params;
  }
}
