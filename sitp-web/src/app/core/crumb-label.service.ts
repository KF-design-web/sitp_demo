import { Injectable, signal } from '@angular/core';

@Injectable({ providedIn: 'root' })
export class CrumbLabelService {
  private readonly labels = signal<Record<string, string>>({});
  readonly current = this.labels.asReadonly();

  set(path: string, label: string): void {
    const value = label.trim();
    if (!value) {
      return;
    }
    this.labels.update((all) => (all[path] === value ? all : { ...all, [path]: value }));
  }
}
