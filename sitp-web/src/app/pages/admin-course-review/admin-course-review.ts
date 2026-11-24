import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { CourseReviewService } from '../../admin/course-review.service';
import { CourseStatus, ReviewCourse } from '../../trainer/trainer.models';
import { LangService } from '../../core/lang.service';
import { ToastService } from '../../core/toast.service';
import { ErrorSlip } from '../../ui/error-slip/error-slip';
import { InfinityLoader } from '../../ui/infinity-loader/infinity-loader';

type StatusFilter = '' | CourseStatus;

@Component({
  selector: 'app-admin-course-review-page',
  imports: [ErrorSlip, InfinityLoader],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="mx-auto max-w-6xl">
      <header>
        <h1 class="text-xl font-bold text-ink">{{ t('review.heading') }}</h1>
        <p class="mt-1 text-sm text-muted">{{ t('review.subtitle') }}</p>
      </header>

      <div class="mt-4">
        <app-error-slip [message]="errorMessage()" />
      </div>

      @if (rows() === null) {
        <div class="flex justify-center py-16">
          <app-infinity-loader [label]="t('review.loading')" />
        </div>
      } @else if (rows()!.length === 0) {
        <p class="mt-6 rounded-lg border border-dashed border-line bg-surface px-4 py-8 text-sm text-muted">
          {{ t('review.empty') }}
        </p>
      } @else {
        <div class="mt-4 flex flex-wrap items-center justify-between gap-3">
          <p class="text-sm text-muted">
            {{ rows()!.length }} {{ t('review.count-suffix') }}
            <span class="mx-1">·</span>
            <span class="font-medium text-accent-dark">
              {{ pendingCount() }} {{ t('review.pending-suffix') }}
            </span>
            @if (activeFilters() > 0) {
              <span class="mx-1">·</span>
              <span class="font-medium text-ink">
                {{ filtered().length }} {{ t('review.matching-suffix') }}
              </span>
            }
          </p>
          <button
            type="button"
            (click)="toggleFilters()"
            [attr.aria-expanded]="filtersOpen()"
            class="inline-flex items-center gap-2 rounded-lg border border-line bg-surface px-3 py-2 text-sm font-medium text-ink hover:bg-bg focus:outline-none focus:ring-2 focus:ring-primary"
          >
            <svg
              viewBox="0 0 20 20"
              fill="none"
              stroke="currentColor"
              stroke-width="1.6"
              class="h-4 w-4"
              aria-hidden="true"
            >
              <path
                stroke-linecap="round"
                stroke-linejoin="round"
                d="M3 5h14l-5.5 6.5V16l-3-1.5v-3L3 5Z"
              />
            </svg>
            {{ t('review.filter-button') }}
            @if (activeFilters() > 0) {
              <span class="rounded-full bg-primary px-1.5 py-0.5 text-[10px] font-semibold leading-none text-white">
                {{ activeFilters() }}
              </span>
            }
          </button>
        </div>

        @if (filtersOpen()) {
          <div class="mt-3 flex flex-wrap items-end gap-3 rounded-xl border border-line bg-surface p-3 shadow-card">
            <label class="block w-44">
              <span class="block text-xs font-medium text-ink">{{ t('review.filter-status') }}</span>
              <select
                class="mt-1 w-full rounded-lg border border-line bg-bg px-3 py-2 text-sm text-ink focus:outline-none focus:ring-2 focus:ring-primary"
                [value]="statusFilter()"
                (change)="onStatusFilterChange($event)"
              >
                <option value="">{{ t('review.filter-all-statuses') }}</option>
                <option value="PENDING">{{ t('review.status-PENDING') }}</option>
                <option value="APPROVED">{{ t('review.status-APPROVED') }}</option>
                <option value="REJECTED">{{ t('review.status-REJECTED') }}</option>
              </select>
            </label>
            <label class="block w-52">
              <span class="block text-xs font-medium text-ink">{{ t('review.filter-trainer') }}</span>
              <select
                class="mt-1 w-full rounded-lg border border-line bg-bg px-3 py-2 text-sm text-ink focus:outline-none focus:ring-2 focus:ring-primary"
                [value]="trainerFilter()"
                (change)="onTrainerFilterChange($event)"
              >
                <option value="">{{ t('review.filter-all-trainers') }}</option>
                @for (name of trainerOptions(); track name) {
                  <option [value]="name">{{ name }}</option>
                }
              </select>
            </label>
            <label class="block w-40">
              <span class="block text-xs font-medium text-ink">{{ t('review.filter-decided-from') }}</span>
              <input
                type="date"
                class="mt-1 w-full rounded-lg border border-line bg-bg px-3 py-2 text-sm text-ink focus:outline-none focus:ring-2 focus:ring-primary"
                [value]="decidedFrom()"
                (change)="onDecidedFromChange($event)"
              />
            </label>
            <label class="block w-40">
              <span class="block text-xs font-medium text-ink">{{ t('review.filter-decided-to') }}</span>
              <input
                type="date"
                class="mt-1 w-full rounded-lg border border-line bg-bg px-3 py-2 text-sm text-ink focus:outline-none focus:ring-2 focus:ring-primary"
                [value]="decidedTo()"
                (change)="onDecidedToChange($event)"
              />
            </label>
            @if (activeFilters() > 0) {
              <button
                type="button"
                (click)="clearFilters()"
                class="mb-0.5 text-sm font-medium text-primary underline-offset-4 hover:underline focus:outline-none focus:ring-2 focus:ring-primary"
              >
                {{ t('review.filter-clear') }}
              </button>
            }
          </div>
          @if (decidedFrom() || decidedTo()) {
            <p class="mt-2 text-xs text-muted">{{ t('review.filter-decided-hint') }}</p>
          }
        }

        @if (filtered().length === 0) {
          <p class="mt-6 rounded-lg border border-dashed border-line bg-surface px-4 py-8 text-sm text-muted">
            {{ t('review.empty-filtered') }}
          </p>
        } @else {
          <div class="mt-4 overflow-x-auto rounded-xl border border-line bg-surface">
            <table class="w-full min-w-[860px] text-left text-sm">
              <thead class="bg-paper text-[10px] uppercase tracking-wide text-muted">
                <tr>
                  <th class="px-4 py-3 font-semibold">{{ t('trainer.col-cover') }}</th>
                  <th class="px-4 py-3 font-semibold">{{ t('trainer.col-course') }}</th>
                  <th class="px-4 py-3 font-semibold">{{ t('review.trainer') }}</th>
                  <th class="px-4 py-3 font-semibold">{{ t('trainer.col-audience') }}</th>
                  <th class="px-4 py-3 font-semibold">{{ t('trainer.col-price') }}</th>
                  <th class="px-4 py-3 text-right font-semibold">{{ t('trainer.col-actions') }}</th>
                </tr>
              </thead>
              <tbody class="divide-y divide-line">
                @for (course of filtered(); track course.id) {
                  <tr class="align-top hover:bg-paper/70">
                    <td class="px-4 py-3">
                      @if (course.thumbnailUrl && !failedCovers().has(course.id)) {
                        <img
                          [src]="course.thumbnailUrl"
                          alt=""
                          class="h-10 w-16 rounded-md border border-line object-cover"
                          (error)="failCover(course.id)"
                        />
                      } @else {
                        <div class="flex h-10 w-16 items-center justify-center rounded-md border border-dashed border-line bg-paper text-[10px] text-muted">—</div>
                      }
                    </td>
                    <td class="max-w-[360px] px-4 py-3">
                      <div class="font-semibold text-ink">{{ course.title }}</div>
                      @if (course.labels) {
                        <div class="truncate text-xs text-muted">{{ course.labels }}</div>
                      }
                      @if (course.description) {
                        <p class="mt-1 line-clamp-2 text-xs text-muted">{{ course.description }}</p>
                      }
                      <div class="mt-1 flex flex-wrap items-center gap-2">
                        <span [class]="statusClass(course.status)">
                          {{ t('review.status-' + course.status) }}
                        </span>
                        @if (course.reviewedAt) {
                          <span class="text-[11px] text-muted">
                            {{ t('review.decided-on') }} {{ formatDate(course.reviewedAt) }}
                            @if (course.reviewedBy) {
                              · {{ t('review.decided-by') }} {{ course.reviewedBy }}
                            }
                          </span>
                        }
                      </div>
                      @if (course.status === 'REJECTED' && course.reviewNote) {
                        <p class="mt-1 text-xs text-error">
                          {{ t('review.reason-short') }}: {{ course.reviewNote }}
                        </p>
                      }
                    </td>
                    <td class="px-4 py-3 text-muted">{{ course.trainerName || '—' }}</td>
                    <td class="px-4 py-3 text-muted">{{ t('courses.audience-' + course.targetAudience) }}</td>
                    <td class="px-4 py-3 text-muted">{{ price(course) }}</td>
                    <td class="px-4 py-3 text-right whitespace-nowrap">
                      @if (course.status === 'PENDING') {
                        <button
                          type="button"
                          class="mr-2 rounded-full bg-success px-3 py-1 text-[11px] font-semibold text-white hover:opacity-90 disabled:opacity-50"
                          [disabled]="busy() !== null"
                          (click)="approve(course)"
                        >{{ t('review.approve') }}</button>
                        <button
                          type="button"
                          class="rounded-full border border-error/40 px-3 py-1 text-[11px] font-semibold text-error hover:bg-error/10 disabled:opacity-50"
                          [disabled]="busy() !== null"
                          (click)="startReject(course)"
                        >{{ t('review.reject') }}</button>
                      } @else {
                        <span class="text-xs text-muted">—</span>
                      }
                    </td>
                  </tr>
                  @if (rejectingId() === course.id) {
                    <tr class="bg-error/5">
                      <td colspan="6" class="px-3 py-3">
                        <label class="block text-xs font-semibold text-ink" for="reject-reason">
                          {{ t('review.reason') }}
                        </label>
                        <textarea
                          id="reject-reason"
                          rows="2"
                          [value]="reason()"
                          (input)="reason.set($any($event.target).value)"
                          class="mt-1 w-full rounded-lg border border-line bg-surface px-4 py-3 text-sm text-ink focus:border-primary focus:outline-none focus:ring-2 focus:ring-primary/20"
                        ></textarea>
                        <div class="mt-2 flex items-center justify-end gap-3">
                          <button type="button" class="text-xs font-semibold text-muted hover:text-ink" (click)="cancelReject()">
                            {{ t('review.cancelReject') }}
                          </button>
                          <button
                            type="button"
                            class="rounded-md bg-error px-3 py-1.5 text-xs font-semibold text-white hover:opacity-90 disabled:opacity-50"
                            [disabled]="busy() !== null || reason().trim().length === 0"
                            (click)="confirmReject(course)"
                          >{{ t('review.confirmReject') }}</button>
                        </div>
                      </td>
                    </tr>
                  }
                }
              </tbody>
            </table>
          </div>
          <p class="mt-3 text-xs text-muted">{{ t('review.rule') }}</p>
        }
      }
    </section>
  `,
})
export class AdminCourseReviewPage {
  private reviews = inject(CourseReviewService);
  private toast = inject(ToastService);
  private lang = inject(LangService);

  readonly rows = signal<ReviewCourse[] | null>(null);
  readonly errorMessage = signal('');
  readonly busy = signal<number | null>(null);
  readonly rejectingId = signal<number | null>(null);
  readonly reason = signal('');
  readonly failedCovers = signal<ReadonlySet<number>>(new Set());
  readonly filtersOpen = signal(false);
  readonly statusFilter = signal<StatusFilter>('');
  readonly trainerFilter = signal('');
  readonly decidedFrom = signal('');
  readonly decidedTo = signal('');

  readonly pendingCount = computed(
    () => (this.rows() ?? []).filter((course) => course.status === 'PENDING').length,
  );

  readonly trainerOptions = computed(() => {
    const names = new Set<string>();
    for (const course of this.rows() ?? []) {
      if (course.trainerName) {
        names.add(course.trainerName);
      }
    }
    return [...names].sort((a, b) => a.localeCompare(b));
  });

  readonly activeFilters = computed(
    () =>
      (this.statusFilter() === '' ? 0 : 1) +
      (this.trainerFilter() === '' ? 0 : 1) +
      (this.decidedFrom() === '' ? 0 : 1) +
      (this.decidedTo() === '' ? 0 : 1),
  );

  readonly filtered = computed(() => {
    const status = this.statusFilter();
    const trainer = this.trainerFilter();
    const from = this.decidedFrom();
    const to = this.decidedTo();
    return (this.rows() ?? [])
      .filter((course) => {
        if (status !== '' && course.status !== status) {
          return false;
        }
        if (trainer !== '' && (course.trainerName ?? '') !== trainer) {
          return false;
        }
        if (from !== '' || to !== '') {
          const day = this.dayKey(course.reviewedAt);
          if (!day || (from !== '' && day < from) || (to !== '' && day > to)) {
            return false;
          }
        }
        return true;
      })
      .slice()
      .sort((a, b) => {
        const rankA = a.status === 'PENDING' ? 0 : 1;
        const rankB = b.status === 'PENDING' ? 0 : 1;
        if (rankA !== rankB) {
          return rankA - rankB;
        }
        return b.id - a.id;
      });
  });

  constructor() {
    this.load();
  }

  t(key: string): string {
    return this.lang.t(key);
  }

  price(course: ReviewCourse): string {
    return course.price === null || course.price === undefined
      ? '—'
      : `${course.price.toLocaleString('fr-FR')} XAF`;
  }

  formatDate(iso: string | null | undefined): string {
    return this.dayKey(iso);
  }

  private dayKey(iso: string | null | undefined): string {
    if (!iso) {
      return '';
    }
    const d = new Date(iso);
    return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(
      d.getDate(),
    ).padStart(2, '0')}`;
  }

  statusClass(status: CourseStatus): string {
    if (status === 'APPROVED') {
      return 'inline-flex items-center rounded-full border border-success bg-success/10 px-3 py-1 text-xs font-medium text-success';
    }
    if (status === 'REJECTED') {
      return 'inline-flex items-center rounded-full border border-error bg-error-soft px-3 py-1 text-xs font-medium text-error';
    }
    return 'inline-flex items-center rounded-full border border-accent bg-accent-soft px-3 py-1 text-xs font-medium text-accent-dark';
  }

  toggleFilters(): void {
    this.filtersOpen.update((open) => !open);
  }

  onStatusFilterChange(event: Event): void {
    this.statusFilter.set((event.target as HTMLSelectElement).value as StatusFilter);
  }

  onTrainerFilterChange(event: Event): void {
    this.trainerFilter.set((event.target as HTMLSelectElement).value);
  }

  onDecidedFromChange(event: Event): void {
    this.decidedFrom.set((event.target as HTMLInputElement).value);
  }

  onDecidedToChange(event: Event): void {
    this.decidedTo.set((event.target as HTMLInputElement).value);
  }

  clearFilters(): void {
    this.statusFilter.set('');
    this.trainerFilter.set('');
    this.decidedFrom.set('');
    this.decidedTo.set('');
  }

  failCover(courseId: number): void {
    this.failedCovers.update((set) => new Set(set).add(courseId));
  }

  load(): void {
    this.reviews.history().subscribe({
      next: (rows) => {
        this.rows.set(rows);
        this.failedCovers.set(new Set());
      },
      error: () => {
        this.rows.set([]);
        this.errorMessage.set(this.t('error.fallback'));
      },
    });
  }

  approve(course: ReviewCourse): void {
    this.busy.set(course.id);
    this.reviews.approve(course.id).subscribe({
      next: () => {
        this.busy.set(null);
        this.toast.success(this.t('toast.courseApproved'));
        this.load();
      },
      error: () => {
        this.busy.set(null);
        this.errorMessage.set(this.t('error.fallback'));
      },
    });
  }

  startReject(course: ReviewCourse): void {
    this.rejectingId.set(course.id);
    this.reason.set('');
  }

  cancelReject(): void {
    this.rejectingId.set(null);
    this.reason.set('');
  }

  confirmReject(course: ReviewCourse): void {
    const reason = this.reason().trim();
    if (!reason) {
      return;
    }
    this.busy.set(course.id);
    this.reviews.reject(course.id, reason).subscribe({
      next: () => {
        this.busy.set(null);
        this.cancelReject();
        this.toast.success(this.t('toast.courseRejected'));
        this.load();
      },
      error: () => {
        this.busy.set(null);
        this.errorMessage.set(this.t('error.fallback'));
      },
    });
  }
}
