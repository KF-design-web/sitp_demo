import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TrainerService } from '../../trainer/trainer.service';
import { TrainerCourse } from '../../trainer/trainer.models';
import { LangService } from '../../core/lang.service';
import { ToastService } from '../../core/toast.service';
import { ErrorSlip } from '../../ui/error-slip/error-slip';
import { EmptyState } from '../../ui/empty-state/empty-state';
import { InfinityLoader } from '../../ui/infinity-loader/infinity-loader';
import { ConfirmModal } from '../../ui/confirm-modal/confirm-modal';
import { StatusBadge } from '../../ui/status-badge/status-badge';

@Component({
  selector: 'app-trainer-courses-page',
  imports: [RouterLink, ErrorSlip, EmptyState, InfinityLoader, ConfirmModal, StatusBadge],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="mx-auto max-w-6xl">
      <header class="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 class="text-xl font-bold text-ink">{{ t('trainer.coursesHeading') }}</h1>
          <p class="mt-1 text-sm text-muted">{{ t('trainer.coursesSubtitle') }}</p>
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
      } @else if (courses()!.length === 0) {
        <div class="mt-6">
          <app-empty-state
            [title]="t('trainer.emptyTitle')"
            [text]="t('trainer.emptyText')"
            [ctaLabel]="t('trainer.newCourse')"
            ctaLink="/trainer/courses/new"
          />
        </div>
      } @else {
        <div class="mt-6 overflow-x-auto rounded-xl border border-line bg-surface">
          <table class="w-full min-w-[860px] text-left text-sm">
            <thead class="bg-paper text-[10px] uppercase tracking-wide text-muted">
              <tr>
                <th class="px-4 py-3 font-semibold">{{ t('trainer.col-cover') }}</th>
                <th class="px-4 py-3 font-semibold">{{ t('trainer.col-course') }}</th>
                <th class="px-4 py-3 font-semibold">{{ t('trainer.col-audience') }}</th>
                <th class="px-4 py-3 font-semibold">{{ t('trainer.col-price') }}</th>
                <th class="px-4 py-3 font-semibold">{{ t('trainer.col-status') }}</th>
                <th class="px-4 py-3 text-right font-semibold">{{ t('trainer.col-actions') }}</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-line">
              @for (course of courses()!; track course.id) {
                <tr class="align-middle hover:bg-paper/60">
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
                  <td class="max-w-[340px] px-4 py-3">
                    <a
                      [routerLink]="['/trainer/courses', course.id]"
                      class="font-semibold text-ink hover:text-primary"
                    >{{ course.title }}</a>
                    @if (course.labels) {
                      <div class="mt-0.5 truncate text-xs text-muted">{{ course.labels }}</div>
                    }
                    @if (course.status === 'REJECTED' && course.reviewNote) {
                      <div class="mt-1 text-xs text-error">{{ course.reviewNote }}</div>
                    }
                  </td>
                  <td class="px-4 py-3 text-muted">{{ t('courses.audience-' + course.targetAudience) }}</td>
                  <td class="px-4 py-3 text-muted">{{ price(course) }}</td>
                  <td class="px-4 py-3"><app-status-badge [status]="course.status" /></td>
                  <td class="px-4 py-3">
                    <div class="flex flex-wrap items-center justify-end gap-2">
                      <a
                        [routerLink]="['/trainer/courses', course.id, 'edit']"
                        class="inline-flex rounded-full border border-line px-2.5 py-1 text-[11px] font-semibold text-ink hover:border-primary hover:text-primary"
                      >{{ t('trainer.editCourse') }}</a>
                      <a
                        [routerLink]="['/trainer/courses', course.id]"
                        class="inline-flex rounded-full border border-line px-2.5 py-1 text-[11px] font-semibold text-ink hover:border-primary hover:text-primary"
                      >{{ t('trainer.manageEpisodes') }}</a>
                      @if (course.status === 'REJECTED') {
                        <button
                          type="button"
                          class="inline-flex rounded-full border border-accent/50 px-2.5 py-1 text-[11px] font-semibold text-accent-dark hover:bg-accent-soft disabled:opacity-50"
                          [disabled]="resubmitting() !== null"
                          (click)="resubmit(course)"
                        >{{ t('trainer.resubmit') }}</button>
                      }
                      <button
                        type="button"
                        class="inline-flex rounded-full border border-error/40 px-2.5 py-1 text-[11px] font-semibold text-error hover:bg-error/10"
                        (click)="deleteAsk.set(course)"
                      >{{ t('trainer.deleteCourse') }}</button>
                    </div>
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      }
    </section>

    @if (deleteAsk(); as course) {
      <app-confirm-modal
        [title]="t('trainer.deleteCourseTitle')"
        [text]="course.title + ' — ' + t('trainer.deleteCourseText')"
        [confirmLabel]="t('trainer.deleteCourse')"
        [cancelLabel]="t('logout-confirm.cancel')"
        (confirm)="confirmDelete()"
        (cancel)="deleteAsk.set(null)"
      />
    }
  `,
})
export class TrainerCoursesPage {
  private trainer = inject(TrainerService);
  private toast = inject(ToastService);
  private lang = inject(LangService);

  readonly courses = signal<TrainerCourse[] | null>(null);
  readonly errorMessage = signal('');
  readonly deleteAsk = signal<TrainerCourse | null>(null);
  readonly resubmitting = signal<number | null>(null);
  readonly failedCovers = signal<ReadonlySet<number>>(new Set());

  constructor() {
    this.load();
  }

  t(key: string): string {
    return this.lang.t(key);
  }

  load(): void {
    this.trainer.myCourses().subscribe({
      next: (rows) => {
        this.courses.set(rows);
        this.failedCovers.set(new Set());
      },
      error: () => {
        this.courses.set([]);
        this.errorMessage.set(this.t('error.fallback'));
      },
    });
  }

  price(course: TrainerCourse): string {
    return course.price === null || course.price === undefined
      ? '—'
      : `${course.price.toLocaleString('fr-FR')} XAF`;
  }

  failCover(courseId: number): void {
    this.failedCovers.update((set) => new Set(set).add(courseId));
  }

  resubmit(course: TrainerCourse): void {
    this.resubmitting.set(course.id);
    this.trainer.submitForReview(course.id).subscribe({
      next: () => {
        this.resubmitting.set(null);
        this.toast.success(this.t('toast.courseSubmitted'));
        this.load();
      },
      error: () => {
        this.resubmitting.set(null);
        this.errorMessage.set(this.t('error.fallback'));
      },
    });
  }

  confirmDelete(): void {
    const course = this.deleteAsk();
    if (!course) {
      return;
    }
    this.deleteAsk.set(null);
    this.trainer.deleteCourse(course.id).subscribe({
      next: () => {
        this.toast.success(this.t('toast.courseDeleted'));
        this.load();
      },
      error: (err: { status?: number }) => {
        this.errorMessage.set(
          err?.status === 409 ? this.t('trainer.deleteBlocked') : this.t('error.fallback')
        );
      },
    });
  }
}
