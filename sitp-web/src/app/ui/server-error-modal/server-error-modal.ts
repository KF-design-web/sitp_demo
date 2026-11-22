import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { LangService } from '../../core/lang.service';
import { ServerErrorService } from '../../core/server-error.service';

@Component({
  selector: 'app-server-error-modal',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    @if (serverError.open()) {
      <div class="fixed inset-0 z-[60] flex items-center justify-center bg-ink/40 p-4">
        <section
          role="alertdialog"
          aria-modal="true"
          aria-labelledby="server-error-title"
          class="w-full max-w-sm rounded-xl border border-line bg-surface p-6 shadow-card"
        >
          <h2 id="server-error-title" class="text-lg font-bold text-ink">
            {{ t('server.error.title') }}
          </h2>
          <p class="mt-2 text-sm text-muted">{{ t('server.error.text') }}</p>
          <div class="mt-6 flex justify-end">
            <button
              type="button"
              class="rounded-xl bg-primary px-4 py-2 text-sm font-medium text-white transition-colors hover:bg-primary/90 focus:outline-none focus:ring-2 focus:ring-primary"
              (click)="serverError.close()"
            >
              {{ t('server.error.action') }}
            </button>
          </div>
        </section>
      </div>
    }
  `,
})
export class ServerErrorModal {
  readonly serverError = inject(ServerErrorService);
  private readonly lang = inject(LangService);

  t(key: string): string {
    return this.lang.t(key);
  }
}
