import { Injectable, signal } from '@angular/core';

export type ToastKind = 'success' | 'error' | 'info';

export interface ToastMessage {
  id: number;
  kind: ToastKind;
  message: string;
}

@Injectable({ providedIn: 'root' })
export class ToastService {
  private nextId = 1;
  private readonly autoDismissMs = 4500;

  readonly messages = signal<ToastMessage[]>([]);

  show(kind: ToastKind, message: string): void {
    const id = this.nextId++;
    this.messages.update((current) => [...current, { id, kind, message }]);
    setTimeout(() => this.dismiss(id), this.autoDismissMs);
  }

  success(message: string): void {
    this.show('success', message);
  }

  error(message: string): void {
    this.show('error', message);
  }

  info(message: string): void {
    this.show('info', message);
  }

  dismiss(id: number): void {
    this.messages.update((current) => current.filter((toast) => toast.id !== id));
  }
}
