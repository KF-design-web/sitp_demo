import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { API_URL } from './api-url';

export interface PictureResponse {
  url: string;
}

@Injectable({ providedIn: 'root' })
export class MediaService {
  private http = inject(HttpClient);

  uploadPicture(file: File) {
    const form = new FormData();
    form.append('file', file);
    return this.http.post<PictureResponse>(`${API_URL}/media/pictures`, form);
  }

  uploadVideo(file: File) {
    const form = new FormData();
    form.append('file', file);
    return this.http.post<PictureResponse>(`${API_URL}/media/videos`, form);
  }
}
