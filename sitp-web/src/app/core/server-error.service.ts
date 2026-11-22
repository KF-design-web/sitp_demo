import { Injectable, signal } from '@angular/core';

@Injectable({ providedIn: 'root' })
export class ServerErrorService {
  readonly open = signal(false);

  trigger(): void {
    this.open.set(true);
  }

  close(): void {
    this.open.set(false);
  }
}
