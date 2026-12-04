import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { formatXaf } from '../../courses/format-xaf';
import { LangService } from '../../core/lang.service';
import { PayoutService } from '../../payout/payout.service';
import { TrainerPayout } from '../../payout/payout.models';
import { ErrorSlip } from '../../ui/error-slip/error-slip';
import { InfinityLoader } from '../../ui/infinity-loader/infinity-loader';

@Component({
  selector: 'app-trainer-payouts-page',
  imports: [RouterLink, ErrorSlip, InfinityLoader],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="mx-auto max-w-6xl">
      <header class="flex flex-wrap items-end justify-between gap-4">
        <div>
          <a routerLink="/trainer" class="text-sm font-medium text-primary hover:underline">
            {{ t('trainer.studioLink') }}
          </a>
          <h1 class="mt-1 text-xl font-bold text-ink">{{ t('trainerPayouts.title') }}</h1>
          <p class="mt-1 text-sm text-muted">{{ t('trainerPayouts.text') }}</p>
        </div>
        <button
          type="button"
          class="rounded-full border border-line bg-surface px-4 py-2 text-sm font-semibold text-ink hover:border-primary hover:text-primary disabled:opacity-40 focus:outline-none focus:ring-2 focus:ring-primary"
          [disabled]="loading()"
          (click)="load()"
        >
          {{ t('results.refresh') }}
        </button>
      </header>

      <div class="mt-4">
        <app-error-slip [message]="error()" />
      </div>

      @if (loading()) {
        <div class="flex justify-center py-16">
          <app-infinity-loader [label]="t('results.loading')" />
        </div>
      } @else if (data(); as payout) {
        @if (payout.sharePercent === null) {
          <div class="mt-5 rounded-xl border border-amber-200 bg-amber-50 p-4">
            <p class="text-sm font-semibold text-amber-900">{{ t('trainerPayouts.unsetTitle') }}</p>
            <p class="mt-1 text-sm text-amber-800">{{ t('trainerPayouts.unsetText') }}</p>
          </div>
        }

        <div class="mt-6 grid grid-cols-2 gap-4 lg:grid-cols-4">
          <div class="rounded-xl border border-line bg-surface px-4 py-3">
            <div class="text-[10px] font-semibold uppercase tracking-wide text-muted">
              {{ t('trainerPayouts.share') }}
            </div>
            <div class="mt-1.5 text-lg font-bold leading-none text-ink">
              {{ share(payout.sharePercent) }}
            </div>
          </div>
          <div class="rounded-xl border border-line bg-surface px-4 py-3">
            <div class="text-[10px] font-semibold uppercase tracking-wide text-muted">
              {{ t('trainerPayouts.sales') }}
            </div>
            <div class="mt-1.5 text-lg font-bold leading-none text-ink">{{ payout.sales }}</div>
          </div>
          <div class="rounded-xl border border-line bg-surface px-4 py-3">
            <div class="text-[10px] font-semibold uppercase tracking-wide text-muted">
              {{ t('trainerPayouts.gross') }}
            </div>
            <div class="mt-1.5 text-lg font-bold leading-none text-ink">
              {{ money(payout.grossAmount) }}
            </div>
          </div>
          <div class="rounded-xl border border-line bg-surface px-4 py-3">
            <div class="text-[10px] font-semibold uppercase tracking-wide text-muted">
              {{ t('trainerPayouts.earnings') }}
            </div>
            <div class="mt-1.5 text-lg font-bold leading-none text-success">
              {{ money(payout.trainerAmount) }}
            </div>
          </div>
        </div>

        <section class="mt-8">
          <h2 class="text-sm font-semibold uppercase tracking-wide text-muted">
            {{ t('trainerPayouts.courseTable') }}
          </h2>

          @if (payout.rows.length === 0) {
            <div class="mt-3 rounded-xl border border-dashed border-line bg-surface px-4 py-8 text-center">
              <p class="text-sm text-muted">{{ t('trainerPayouts.noSales') }}</p>
            </div>
          } @else {
            <div class="mt-3 overflow-x-auto rounded-xl border border-line bg-surface">
              <table class="w-full min-w-[820px] text-left text-sm">
                <thead class="bg-paper text-[10px] uppercase tracking-wide text-muted">
                  <tr>
                    <th class="px-4 py-3 font-semibold">{{ t('trainer.col-course') }}</th>
                    <th class="px-4 py-3 font-semibold">{{ t('trainerPayouts.sales') }}</th>
                    <th class="px-4 py-3 font-semibold">{{ t('trainerPayouts.gross') }}</th>
                    <th class="px-4 py-3 font-semibold">{{ t('trainerPayouts.share') }}</th>
                    <th class="px-4 py-3 font-semibold">{{ t('trainerPayouts.earnings') }}</th>
                    <th class="px-4 py-3 font-semibold">{{ t('trainerPayouts.lastSale') }}</th>
                  </tr>
                </thead>
                <tbody class="divide-y divide-line">
                  @for (row of payout.rows; track row.courseId) {
                    <tr class="hover:bg-paper/60">
                      <td class="max-w-[340px] px-4 py-3">
                        <span class="block truncate font-medium text-ink">{{ row.courseTitle }}</span>
                      </td>
                      <td class="px-4 py-3 text-muted">{{ row.sales }}</td>
                      <td class="whitespace-nowrap px-4 py-3 text-muted">{{ money(row.grossAmount) }}</td>
                      <td class="whitespace-nowrap px-4 py-3 text-muted">{{ share(row.sharePercent) }}</td>
                      <td class="whitespace-nowrap px-4 py-3 font-semibold text-ink">
                        {{ money(row.trainerAmount) }}
                      </td>
                      <td class="whitespace-nowrap px-4 py-3 text-muted">{{ date(row.lastPaymentAt) }}</td>
                    </tr>
                  }
                </tbody>
              </table>
            </div>
          }
        </section>

        <p class="mt-5 text-xs text-muted">{{ t('trainerPayouts.note') }}</p>
      }
    </section>
  `,
})
export class TrainerPayoutsPage {
  private readonly payouts = inject(PayoutService);
  private readonly lang = inject(LangService);

  readonly data = signal<TrainerPayout | null>(null);
  readonly loading = signal(true);
  readonly error = signal('');

  constructor() {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.error.set('');
    this.payouts.trainerPayouts().subscribe({
      next: (data) => {
        this.data.set(data);
        this.loading.set(false);
      },
      error: (err: { error?: { message?: string } }) => {
        this.error.set(this.lang.tApiError(err?.error?.message));
        this.loading.set(false);
      },
    });
  }

  money(value: number | null | undefined): string {
    return value === null || value === undefined ? '—' : formatXaf(Number(value));
  }

  share(value: number | null): string {
    if (value === null) {
      return this.t('trainerPayouts.notSet');
    }
    return `${Number(value).toLocaleString('fr-FR', { maximumFractionDigits: 2 })}%`;
  }

  date(iso: string | null): string {
    return iso ? new Date(iso).toLocaleDateString('fr-FR') : '—';
  }

  t(key: string): string {
    return this.lang.t(key);
  }
}
