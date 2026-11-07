import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { LangService } from '../../core/lang.service';
import { Button } from '../button/button';

export const GUIDE_DISMISSED_KEY = 'sitp.guide.dismissed';

@Component({
  selector: 'app-guide-notes',
  imports: [Button],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    @if (visible()) {
      <div class="mt-4 rounded-xl border border-line bg-bg p-5 shadow-card">
        <div class="flex items-start justify-between gap-4">
          <h2 class="text-sm font-semibold text-ink">{{ t('guide.title') }}</h2>
          <app-button variant="secondary" compact (click)="dismiss()">
            {{ t('guide.dismiss') }}
          </app-button>
        </div>
        <ul class="mt-3 space-y-1.5 text-sm text-muted">
          <li>· {{ t('guide.browse') }}</li>
          <li>· {{ t('guide.locked') }}</li>
          <li>· {{ t('guide.profile') }}</li>
        </ul>
      </div>
    } @else {
      <button
        type="button"
        (click)="show()"
        class="rounded-full border border-line bg-surface px-3 py-1 text-xs font-medium text-muted transition-colors hover:text-ink focus:outline-none focus:ring-2 focus:ring-primary"
        [attr.aria-label]="t('guide.info')"
        [attr.title]="t('guide.info')"
      >
        i
      </button>
    }
  `,
})
export class GuideNotes {
  private langService = inject(LangService);

  readonly visible = signal(sessionStorage.getItem(GUIDE_DISMISSED_KEY) === null);

  dismiss(): void {
    sessionStorage.setItem(GUIDE_DISMISSED_KEY, '1');
    this.visible.set(false);
  }

  show(): void {
    sessionStorage.removeItem(GUIDE_DISMISSED_KEY);
    this.visible.set(true);
  }

  t(key: string): string {
    return this.langService.t(key);
  }
}
