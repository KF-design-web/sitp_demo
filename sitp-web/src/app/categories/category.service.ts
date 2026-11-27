import { inject, Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { API_URL } from '../core/api-url';
import { Category, PublicStats } from '../courses/courses.models';

@Injectable({ providedIn: 'root' })
export class CategoryService {
  private readonly http = inject(HttpClient);

  list() {
    return this.http.get<Category[]>(`${API_URL}/categories`);
  }

  bySlug(slug: string) {
    return this.http.get<Category>(`${API_URL}/categories/${encodeURIComponent(slug)}`);
  }

  stats() {
    return this.http.get<PublicStats>(`${API_URL}/public/stats`);
  }

  create(name: string, nameFr: string) {
    return this.http.post<Category>(`${API_URL}/admin/categories`, null, {
      params: this.params(name, nameFr),
    });
  }

  rename(id: number, name: string, nameFr: string) {
    return this.http.put<Category>(`${API_URL}/admin/categories/${id}`, null, {
      params: this.params(name, nameFr),
    });
  }

  remove(id: number) {
    return this.http.delete<void>(`${API_URL}/admin/categories/${id}`);
  }

  assign(courseId: number, categoryId: number | null) {
    let params = new HttpParams();
    if (categoryId !== null) {
      params = params.set('categoryId', String(categoryId));
    }
    return this.http.post(`${API_URL}/admin/categories/courses/${courseId}`, null, { params });
  }

  private params(name: string, nameFr: string): HttpParams {
    let params = new HttpParams().set('name', name.trim());
    const french = nameFr.trim();
    if (french.length > 0) {
      params = params.set('nameFr', french);
    }
    return params;
  }
}
