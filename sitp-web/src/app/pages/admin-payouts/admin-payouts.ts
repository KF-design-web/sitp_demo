import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { formatXaf } from '../../courses/format-xaf';
import { registerAdminI18n } from '../../core/admin-i18n';
import { LangService } from '../../core/lang.service';
import { ToastService } from '../../core/toast.service';
import { AdminTrainerPayout } from '../../payout/payout.models';
import { PayoutService } from '../../payout/payout.service';
import { ErrorSlip } from '../../ui/error-slip/error-slip';
import { InfinityLoader } from '../../ui/infinity-loader/infinity-loader';

registerAdminI18n();

@Component({
  selector: 'app-admin-payouts-page',
  imports: [ErrorSlip, InfinityLoader],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="mx-auto max-w-6xl">
      <header class="flex flex-wrap items-end justify-between gap-4">
        <div>
          <p class="text-xs font-semibold uppercase tracking-wide text-accent-dark">
            {{ t('adminPayouts.eyebrow') }}
          </p>
          <h1 class="mt-2 text-2xl font-bold text-ink">{{ t('adminPayouts.title') }}</h1>
          <p class="mt-2 max-w-2xl text-sm text-muted">{{ t('adminPayouts.text') }}</p>
        </div>
        <button
          type="button"
          class="rounded-full border border-line bg-surface px-4 py-2 text-sm font-medium text-ink hover:bg-bg disabled:opacity-40 focus:outline-none focus:ring-2 focus:ring-primary"
          [disabled]="loading()"
          (click)="load()"
        >
          {{ t('adminPayouts.refresh') }}
        </button>
      </header>

      <div class="mt-4">
        <app-error-slip [message]="error()" />
      </div>

      @if (loading()) {
        <div class="flex justify-center py-16">
          <app-infinity-loader [label]="t('adminPayouts.loading')" />
        </div>
      } @else if (rows(); as list) {
        <div class="mt-6 grid grid-cols-2 gap-4 lg:grid-cols-4">
          <div class="rounded-xl border border-line bg-surface px-4 py-3">
            <div class="text-[10px] font-semibold uppercase tracking-wide text-muted">
              {{ t('adminPayouts.trainers') }}
            </div>
            <div class="mt-1.5 text-lg font-bold leading-none text-ink">{{ totals().trainers }}</div>
          </div>
          <div class="rounded-xl border border-line bg-surface px-4 py-3">
            <div class="text-[10px] font-semibold uppercase tracking-wide text-muted">
              {{ t('adminPayouts.configured') }}
            </div>
            <div class="mt-1.5 text-lg font-bold leading-none text-ink">{{ totals().configured }}</div>
          </div>
          <div class="rounded-xl border border-line bg-surface px-4 py-3">
            <div class="text-[10px] font-semibold uppercase tracking-wide text-muted">
              {{ t('adminPayouts.gross') }}
            </div>
            <div class="mt-1.5 text-lg font-bold leading-none text-ink">
              {{ money(totals().gross) }}
            </div>
          </div>
          <div class="rounded-xl border border-line bg-surface px-4 py-3">
            <div class="text-[10px] font-semibold uppercase tracking-wide text-muted">
              {{ t('adminPayouts.trainerShare') }}
            </div>
            <div class="mt-1.5 text-lg font-bold leading-none text-success">
              {{ money(totals().trainerShare) }}
            </div>
          </div>
        </div>

        <p class="mt-4 text-xs text-muted">{{ t('adminPayouts.note') }}</p>

        @if (list.length === 0) {
          <div class="mt-4 rounded-xl border border-dashed border-line bg-surface px-4 py-8 text-center">
            <p class="text-sm text-muted">{{ t('adminPayouts.empty') }}</p>
          </div>
        } @else {
          <div class="mt-4 overflow-x-auto rounded-xl border border-line bg-surface">
            <table class="w-full min-w-[1080px] text-left text-sm">
              <thead class="bg-paper text-[10px] uppercase tracking-wide text-muted">
                <tr>
                  <th class="px-4 py-3 font-semibold">{{ t('adminPayouts.trainer') }}</th>
                  <th class="px-4 py-3 font-semibold">{{ t('adminPayouts.courses') }}</th>
                  <th class="px-4 py-3 font-semibold">{{ t('adminPayouts.sales') }}</th>
                  <th class="px-4 py-3 font-semibold">{{ t('adminPayouts.gross') }}</th>
                  <th class="px-4 py-3 font-semibold">{{ t('adminPayouts.share') }}</th>
                  <th class="px-4 py-3 font-semibold">{{ t('adminPayouts.trainerShare') }}</th>
                  <th class="px-4 py-3 font-semibold">{{ t('adminPayouts.platform') }}</th>
                  <th class="px-4 py-3 font-semibold">{{ t('adminPayouts.lastSale') }}</th>
                  <th class="px-4 py-3 text-right font-semibold">{{ t('adminPayouts.action') }}</th>
                </tr>
              </thead>
              <tbody class="divide-y divide-line">
                @for (row of list; track row.trainerId) {
                  <tr class="hover:bg-paper/60">
                    <td class="px-4 py-3">
                      <div class="font-medium text-ink">{{ row.trainerName }}</div>
                      <div class="text-xs text-muted">{{ row.trainerEmail }}</div>
                    </td>
                    <td class="px-4 py-3 text-muted">{{ row.courses }}</td>
                    <td class="px-4 py-3 text-muted">{{ row.sales }}</td>
                    <td class="whitespace-nowrap px-4 py-3 text-muted">{{ money(row.grossAmount) }}</td>
                    <td class="px-4 py-3">
                      <div class="flex items-center gap-1.5">
                        <input
                          type="number"
                          min="0"
                          max="100"
                          step="0.01"
                          inputmode="decimal"
                          class="w-20 rounded-lg border border-line bg-bg px-2 py-1.5 text-sm text-ink focus:outline-none focus:ring-2 focus:ring-primary"
                          [value]="draft(row.trainerId)"
                          (input)="setDraft(row.trainerId, inputValue($event))"
                          [attr.aria-label]="t('adminPayouts.shareFor').replace('{name}', row.trainerName)"
                        />
                        <span class="text-xs text-muted">%</span>
                      </div>
                      <div class="mt-1 text-[10px] text-muted">
                        {{ row.sharePercent === null ? t('adminPayouts.notSet') : share(row.sharePercent) }}
                      </div>
                    </td>
                    <td class="whitespace-nowrap px-4 py-3 font-semibold text-ink">
                      {{ money(row.trainerAmount) }}
                    </td>
                    <td class="whitespace-nowrap px-4 py-3 text-muted">{{ money(row.platformAmount) }}</td>
                    <td class="whitespace-nowrap px-4 py-3 text-muted">{{ date(row.lastPaymentAt) }}</td>
                    <td class="px-4 py-3 text-right">
                      <button
                        type="button"
                        class="rounded-full bg-primary px-3 py-1.5 text-xs font-semibold text-white hover:bg-primary-dark disabled:cursor-not-allowed disabled:opacity-40 focus:outline-none focus:ring-2 focus:ring-primary"
                        [disabled]="!canSave(row) || saving() === row.trainerId"
                        (click)="save(row)"
                      >
                        {{ saving() === row.trainerId ? t('adminPayouts.saving') : t('adminPayouts.save') }}
                      </button>
                    </td>
                  </tr>
                }
              </tbody>
            </table>
          </div>
        }
      }
    </section>
  `,
})
export class AdminPayoutsPage {
  private readonly payouts = inject(PayoutService);
  private readonly lang = inject(LangService);
  private readonly toast = inject(ToastService);

  readonly rows = signal<AdminTrainerPayout[] | null>(null);
  readonly drafts = signal<Record<number, string>>({});
  readonly saving = signal<number | null>(null);
  readonly loading = signal(true);
  readonly error = signal('');

  readonly totals = computed(() => {
    const list = this.rows() ?? [];
    return {
      trainers: list.length,
      configured: list.filter((row) => row.sharePercent !== null).length,
      gross: list.reduce((sum, row) => sum + Number(row.grossAmount ?? 0), 0),
      trainerShare: list.reduce((sum, row) => sum + Number(row.trainerAmount ?? 0), 0),
    };
  });

  constructor() {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.error.set('');
    this.payouts.adminTrainerPayouts().subscribe({
      next: (rows) => {
        this.rows.set(rows);
        this.drafts.set(
          Object.fromEntries(
            rows.map((row) => [
              row.trainerId,
              row.sharePercent === null ? '' : String(row.sharePercent),
            ]),
          ),
        );
        this.loading.set(false);
      },
      error: (err: { error?: { message?: string } }) => {
        this.error.set(this.lang.tApiError(err?.error?.message));
        this.loading.set(false);
      },
    });
  }

  draft(trainerId: number): string {
    return this.drafts()[trainerId] ?? '';
  }

  setDraft(trainerId: number, value: string): void {
    this.drafts.update((current) => ({ ...current, [trainerId]: value }));
  }

  inputValue(event: Event): string {
    return (event.target as HTMLInputElement).value;
  }

  canSave(row: AdminTrainerPayout): boolean {
    const raw = this.draft(row.trainerId).trim().replace(',', '.');
    if (raw === '') {
      return false;
    }
    const percent = Number(raw);
    return Number.isFinite(percent) && percent >= 0 && percent <= 100;
  }

  save(row: AdminTrainerPayout): void {
    if (!this.canSave(row)) {
      this.toast.error(this.t('adminPayouts.invalid'));
      return;
    }
    const percent = Number(this.draft(row.trainerId).trim().replace(',', '.'));
    this.saving.set(row.trainerId);
    this.payouts.setTrainerShare(row.trainerId, percent).subscribe({
      next: (updated) => {
        this.rows.update((current) =>
          (current ?? []).map((item) =>
            item.trainerId === updated.trainerId ? updated : item,
          ),
        );
        this.setDraft(
          updated.trainerId,
          updated.sharePercent === null ? '' : String(updated.sharePercent),
        );
        this.saving.set(null);
        this.toast.success(
          this.t('adminPayouts.saved').replace('{name}', updated.trainerName),
        );
      },
      error: (err: { error?: { message?: string } }) => {
        this.saving.set(null);
        this.toast.error(this.lang.tApiError(err?.error?.message));
      },
    });
  }

  money(value: number | null | undefined): string {
    return value === null || value === undefined ? '—' : formatXaf(Number(value));
  }

  share(value: number | null): string {
    if (value === null) {
      return this.t('adminPayouts.notSet');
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
