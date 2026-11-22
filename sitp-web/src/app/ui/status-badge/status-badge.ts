import { ChangeDetectionStrategy, Component, computed, inject, input } from '@angular/core';
import { LangService } from '../../core/lang.service';

@Component({
  selector: 'app-status-badge',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <span
      class="inline-flex items-center rounded-full border px-2.5 py-0.5 text-[11px] font-semibold uppercase tracking-wide"
      [class]="tone()"
    >
      {{ t('status.' + status()) }}
    </span>
  `,
})
export class StatusBadge {
  readonly status = input.required<string>();

  private lang = inject(LangService);

  t(key: string): string {
    return this.lang.t(key);
  }

  readonly tone = computed(() => {
    switch (this.status()) {
      case 'APPROVED':
        return 'border-success/30 bg-success/10 text-success';
      case 'REJECTED':
        return 'border-error/30 bg-error/10 text-error';
      default:
        return 'border-accent/40 bg-accent/10 text-accent-dark';
    }
  });
}
