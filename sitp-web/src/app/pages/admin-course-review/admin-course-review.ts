import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { CourseReviewService } from '../../admin/course-review.service';
import { ReviewCourse } from '../../trainer/trainer.models';
import { LangService } from '../../core/lang.service';
import { ToastService } from '../../core/toast.service';
import { ErrorSlip } from '../../ui/error-slip/error-slip';
import { InfinityLoader } from '../../ui/infinity-loader/infinity-loader';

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
        <div class="mt-6 overflow-x-auto rounded-xl border border-line bg-surface">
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
              @for (course of rows()!; track course.id) {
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
                  </td>
                  <td class="px-4 py-3 text-muted">{{ course.trainerName || '—' }}</td>
                  <td class="px-4 py-3 text-muted">{{ t('courses.audience-' + course.targetAudience) }}</td>
                  <td class="px-4 py-3 text-muted">{{ price(course) }}</td>
                  <td class="px-4 py-3 text-right whitespace-nowrap">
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

  failCover(courseId: number): void {
    this.failedCovers.update((set) => new Set(set).add(courseId));
  }

  load(): void {
    this.reviews.list().subscribe({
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
