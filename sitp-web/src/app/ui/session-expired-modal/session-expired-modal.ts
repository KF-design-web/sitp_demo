import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { Router } from '@angular/router';
import { LangService } from '../../core/lang.service';
import { SessionExpiredService } from '../../core/session-expired.service';

@Component({
  selector: 'app-session-expired-modal',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    @if (expired.open()) {
      <div class="fixed inset-0 z-[60] flex items-center justify-center bg-ink/40 p-4">
        <section
          role="alertdialog"
          aria-modal="true"
          aria-labelledby="session-expired-title"
          class="w-full max-w-sm rounded-xl border border-line bg-surface p-6 shadow-card"
        >
          <h2 id="session-expired-title" class="text-lg font-bold text-ink">
            {{ t('session.expired.title') }}
          </h2>
          <p class="mt-2 text-sm text-muted">{{ t('session.expired.text') }}</p>
          <div class="mt-6 flex justify-end">
            <button
              type="button"
              class="rounded-xl bg-primary px-4 py-2 text-sm font-medium text-white transition-colors hover:bg-primary/90 focus:outline-none focus:ring-2 focus:ring-primary"
              (click)="reLogin()"
            >
              {{ t('session.expired.action') }}
            </button>
          </div>
        </section>
      </div>
    }
  `,
})
export class SessionExpiredModal {
  readonly expired = inject(SessionExpiredService);
  private readonly router = inject(Router);
  private readonly lang = inject(LangService);

  t(key: string): string {
    return this.lang.t(key);
  }

  reLogin(): void {
    const from = this.router.url;
    this.expired.close();
    void this.router.navigate(
      ['/login'],
      from.startsWith('/login') ? {} : { queryParams: { returnUrl: from } },
    );
  }
}
