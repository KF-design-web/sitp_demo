import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TrainerService } from '../../trainer/trainer.service';
import { TrainerCourse, TrainerPayment } from '../../trainer/trainer.models';
import { LangService } from '../../core/lang.service';
import { ErrorSlip } from '../../ui/error-slip/error-slip';
import { InfinityLoader } from '../../ui/infinity-loader/infinity-loader';
import { StatusBadge } from '../../ui/status-badge/status-badge';

@Component({
  selector: 'app-trainer-dashboard-page',
  imports: [RouterLink, ErrorSlip, InfinityLoader, StatusBadge],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="mx-auto max-w-6xl">
      <header class="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 class="text-xl font-bold text-ink">{{ t('trainer.heading') }}</h1>
          <p class="mt-1 text-sm text-muted">{{ t('trainer.studioSubtitle') }}</p>
        </div>
        <a
          routerLink="/trainer/courses/new"
          class="inline-flex items-center rounded-full bg-primary px-4 py-2 text-sm font-semibold text-white hover:bg-primary-dark focus:outline-none focus:ring-2 focus:ring-primary"
        >+ {{ t('trainer.newCourse') }}</a>
      </header>

      <div class="mt-4">
        <app-error-slip [message]="errorMessage()" />
      </div>

      @if (courses() === null) {
        <div class="flex justify-center py-16">
          <app-infinity-loader [label]="t('trainer.loading')" />
        </div>
      } @else {
        <div class="mt-6 grid grid-cols-2 gap-4 lg:grid-cols-4">
          <div class="rounded-xl border border-line bg-surface px-4 py-3">
            <div class="text-[10px] font-semibold uppercase tracking-wide text-muted">{{ t('trainer.statTotal') }}</div>
            <div class="mt-1.5 text-lg font-bold leading-none text-ink">{{ courses()!.length }}</div>
          </div>
          <div class="rounded-xl border border-line bg-surface px-4 py-3">
            <div class="text-[10px] font-semibold uppercase tracking-wide text-muted">{{ t('trainer.statPending') }}</div>
            <div class="mt-1.5 text-lg font-bold leading-none text-accent-dark">{{ pending().length }}</div>
          </div>
          <div class="rounded-xl border border-line bg-surface px-4 py-3">
            <div class="text-[10px] font-semibold uppercase tracking-wide text-muted">{{ t('trainer.statApproved') }}</div>
            <div class="mt-1.5 text-lg font-bold leading-none text-success">{{ approvedCount() }}</div>
          </div>
          <div class="rounded-xl border border-line bg-surface px-4 py-3">
            <div class="text-[10px] font-semibold uppercase tracking-wide text-muted">{{ t('trainer.statRevenue') }}</div>
            <div class="mt-1.5 text-lg font-bold leading-none text-ink">{{ revenue() }}</div>
          </div>
        </div>

        <section class="mt-8">
          <div class="flex flex-wrap items-end justify-between gap-3">
            <h2 class="text-sm font-semibold uppercase tracking-wide text-muted">{{ t('trainer.dashPending') }}</h2>
            <a routerLink="/trainer/courses" class="text-xs font-semibold text-primary hover:underline">
              {{ t('trainer.dashViewAll') }}
            </a>
          </div>

          @if (pending().length === 0) {
            <p class="mt-3 rounded-xl border border-dashed border-line bg-surface px-4 py-8 text-sm text-muted">
              {{ t('trainer.dashNoPending') }}
            </p>
          } @else {
            <div class="mt-3 overflow-x-auto rounded-xl border border-line bg-surface">
              <table class="w-full min-w-[520px] text-left text-sm">
                <thead class="bg-paper text-[10px] uppercase tracking-wide text-muted">
                  <tr>
                    <th class="px-4 py-3 font-semibold">{{ t('trainer.col-course') }}</th>
                    <th class="px-4 py-3 font-semibold">{{ t('trainer.col-status') }}</th>
                    <th class="px-4 py-3 text-right font-semibold">{{ t('trainer.col-actions') }}</th>
                  </tr>
                </thead>
                <tbody class="divide-y divide-line">
                  @for (course of pending(); track course.id) {
                    <tr class="hover:bg-paper/60">
                      <td class="max-w-[420px] px-4 py-3">
                        <a
                          [routerLink]="['/trainer/courses', course.id]"
                          class="block truncate font-medium text-ink hover:text-primary"
                        >{{ course.title }}</a>
                      </td>
                      <td class="px-4 py-3"><app-status-badge [status]="course.status" /></td>
                      <td class="px-4 py-3 text-right">
                        <a
                          [routerLink]="['/trainer/courses', course.id]"
                          class="inline-flex rounded-full border border-line px-2.5 py-1 text-[11px] font-semibold text-ink hover:border-primary hover:text-primary"
                        >{{ t('trainer.manageEpisodes') }}</a>
                      </td>
                    </tr>
                  }
                </tbody>
              </table>
            </div>
          }
        </section>

        <section class="mt-8">
          <div class="flex flex-wrap items-end justify-between gap-3">
            <h2 class="text-sm font-semibold uppercase tracking-wide text-muted">{{ t('trainer.dashPayments') }}</h2>
            <span class="text-xs text-muted">{{ t('trainer.dashPaymentsHint') }}</span>
          </div>

          @if (recentPayments().length === 0) {
            <p class="mt-3 rounded-xl border border-dashed border-line bg-surface px-4 py-8 text-sm text-muted">
              {{ t('trainer.dashNoPayments') }}
            </p>
          } @else {
            <div class="mt-3 overflow-x-auto rounded-xl border border-line bg-surface">
              <table class="w-full min-w-[640px] text-left text-sm">
                <thead class="bg-paper text-[10px] uppercase tracking-wide text-muted">
                  <tr>
                    <th class="px-4 py-3 font-semibold">{{ t('trainer.col-date') }}</th>
                    <th class="px-4 py-3 font-semibold">{{ t('trainer.col-course') }}</th>
                    <th class="px-4 py-3 font-semibold">{{ t('trainer.col-learner') }}</th>
                    <th class="px-4 py-3 font-semibold">{{ t('trainer.col-amount') }}</th>
                    <th class="px-4 py-3 font-semibold">{{ t('trainer.col-status') }}</th>
                  </tr>
                </thead>
                <tbody class="divide-y divide-line">
                  @for (payment of recentPayments(); track payment.id) {
                    <tr class="hover:bg-paper/60">
                      <td class="whitespace-nowrap px-4 py-3 text-muted">{{ date(payment.createdAt) }}</td>
                      <td class="max-w-[240px] px-4 py-3">
                        <span class="block truncate text-ink">{{ payment.courseTitle }}</span>
                      </td>
                      <td class="max-w-[180px] px-4 py-3">
                        <span class="block truncate text-muted">{{ payment.uploaderName }}</span>
                      </td>
                      <td class="whitespace-nowrap px-4 py-3 font-medium text-ink">{{ amount(payment) }}</td>
                      <td class="px-4 py-3"><app-status-badge [status]="payment.status" /></td>
                    </tr>
                  }
                </tbody>
              </table>
            </div>
          }
        </section>
      }
    </section>
  `,
})
export class TrainerDashboardPage {
  private trainer = inject(TrainerService);
  private lang = inject(LangService);

  readonly courses = signal<TrainerCourse[] | null>(null);
  readonly payments = signal<TrainerPayment[]>([]);
  readonly recentPayments = computed(() => this.payments().slice(0, 6));
  readonly errorMessage = signal('');

  readonly pending = computed(() => (this.courses() ?? []).filter((c) => c.status === 'PENDING'));
  readonly approvedCount = computed(
    () => (this.courses() ?? []).filter((c) => c.status === 'APPROVED').length
  );
  readonly revenue = computed(() => {
    const total = this.payments()
      .filter((p) => p.status === 'APPROVED')
      .reduce((sum, p) => sum + Number(p.amount ?? 0), 0);
    return `${total.toLocaleString('fr-FR')} XAF`;
  });

  constructor() {
    this.trainer.myCourses().subscribe({
      next: (rows) => this.courses.set(rows),
      error: () => {
        this.courses.set([]);
        this.errorMessage.set(this.t('error.fallback'));
      },
    });
    this.trainer.trainerPayments().subscribe({
      next: (rows) => this.payments.set(rows),
      error: () => this.payments.set([]),
    });
  }

  t(key: string): string {
    return this.lang.t(key);
  }

  date(iso: string): string {
    return new Date(iso).toLocaleDateString('fr-FR');
  }

  amount(payment: TrainerPayment): string {
    return `${Number(payment.amount ?? 0).toLocaleString('fr-FR')} XAF`;
  }
}
