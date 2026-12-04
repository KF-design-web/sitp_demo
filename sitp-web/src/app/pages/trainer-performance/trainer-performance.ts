import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { catchError, forkJoin, of } from 'rxjs';
import { AssessmentService } from '../../assessment/assessment.service';
import { CourseResults } from '../../assessment/assessment.models';
import { LangService } from '../../core/lang.service';
import { TrainerCourse } from '../../trainer/trainer.models';
import { TrainerService } from '../../trainer/trainer.service';
import { TrainerResults } from '../../assessment/trainer-results';
import { ErrorSlip } from '../../ui/error-slip/error-slip';
import { InfinityLoader } from '../../ui/infinity-loader/infinity-loader';
import { StatusBadge } from '../../ui/status-badge/status-badge';
import { buildCoursePerformance, buildSummary } from './performance-summary';

@Component({
  selector: 'app-trainer-performance-page',
  imports: [RouterLink, TrainerResults, ErrorSlip, InfinityLoader, StatusBadge],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="mx-auto max-w-6xl">
      <header class="flex flex-wrap items-end justify-between gap-4">
        <div>
          <a routerLink="/trainer" class="text-sm font-medium text-primary hover:underline">
            {{ t('trainer.studioLink') }}
          </a>
          <h1 class="mt-1 text-xl font-bold text-ink">{{ t('trainerPerf.title') }}</h1>
          <p class="mt-1 text-sm text-muted">{{ t('trainerPerf.text') }}</p>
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

      @if (courses() === null) {
        <div class="flex justify-center py-16">
          <app-infinity-loader [label]="t('results.loading')" />
        </div>
      } @else {
        <div class="mt-6 grid grid-cols-2 gap-4 lg:grid-cols-4">
          <div class="rounded-xl border border-line bg-surface px-4 py-3">
            <div class="text-[10px] font-semibold uppercase tracking-wide text-muted">
              {{ t('trainerPerf.courses') }}
            </div>
            <div class="mt-1.5 text-lg font-bold leading-none text-ink">
              {{ summary().courses }}
            </div>
            <div class="mt-1 text-[11px] text-muted">
              {{ summary().approvedCourses }} {{ t('trainerPerf.approved') }}
            </div>
          </div>
          <div class="rounded-xl border border-line bg-surface px-4 py-3">
            <div class="text-[10px] font-semibold uppercase tracking-wide text-muted">
              {{ t('trainerPerf.learners') }}
            </div>
            <div class="mt-1.5 text-lg font-bold leading-none text-ink">
              {{ summary().learners }}
            </div>
            <div class="mt-1 text-[11px] text-muted">
              {{ summary().enrolments }} {{ t('trainerPerf.enrolments') }}
            </div>
          </div>
          <div class="rounded-xl border border-line bg-surface px-4 py-3">
            <div class="text-[10px] font-semibold uppercase tracking-wide text-muted">
              {{ t('trainerPerf.averageProgress') }}
            </div>
            <div class="mt-1.5 text-lg font-bold leading-none text-ink">
              {{ percent(summary().averageProgress) }}
            </div>
          </div>
          <div class="rounded-xl border border-line bg-surface px-4 py-3">
            <div class="text-[10px] font-semibold uppercase tracking-wide text-muted">
              {{ t('nav.certificates') }}
            </div>
            <div class="mt-1.5 text-lg font-bold leading-none text-ink">
              {{ summary().certificates }}
            </div>
          </div>
        </div>

        <section class="mt-8">
          <div class="flex flex-wrap items-end justify-between gap-3">
            <h2 class="text-sm font-semibold uppercase tracking-wide text-muted">
              {{ t('trainerPerf.courseResults') }}
            </h2>
          </div>

          @if (rows().length === 0) {
            <div
              class="mt-3 rounded-xl border border-dashed border-line bg-surface px-4 py-8 text-center"
            >
              <p class="text-sm text-muted">{{ t('trainerPerf.noCourses') }}</p>
              <a
                routerLink="/trainer/courses/new"
                class="mt-3 inline-flex rounded-full bg-primary px-4 py-2 text-sm font-semibold text-white hover:bg-primary-dark focus:outline-none focus:ring-2 focus:ring-primary"
                >{{ t('trainer.newCourse') }}</a
              >
            </div>
          } @else {
            <div class="mt-3 overflow-x-auto rounded-xl border border-line bg-surface">
              <table class="w-full min-w-[980px] text-left text-sm">
                <thead class="bg-paper text-[10px] uppercase tracking-wide text-muted">
                  <tr>
                    <th class="px-4 py-3 font-semibold">{{ t('trainer.col-course') }}</th>
                    <th class="px-4 py-3 font-semibold">{{ t('results.status') }}</th>
                    <th class="px-4 py-3 font-semibold">{{ t('trainerPerf.learners') }}</th>
                    <th class="px-4 py-3 font-semibold">{{ t('trainerPerf.progress') }}</th>
                    <th class="px-4 py-3 font-semibold">{{ t('results.quizAverage') }}</th>
                    <th class="px-4 py-3 font-semibold">{{ t('results.finalGrade') }}</th>
                    <th class="px-4 py-3 font-semibold">{{ t('nav.certificates') }}</th>
                    <th class="px-4 py-3 text-right font-semibold">{{ t('results.details') }}</th>
                  </tr>
                </thead>
                <tbody class="divide-y divide-line">
                  @for (row of rows(); track row.course.id) {
                    <tr class="hover:bg-paper/60">
                      <td class="max-w-[320px] px-4 py-3">
                        <a
                          [routerLink]="['/trainer/courses', row.course.id]"
                          class="block truncate font-medium text-ink hover:text-primary"
                          >{{ row.course.title }}</a
                        >
                      </td>
                      <td class="px-4 py-3"><app-status-badge [status]="row.course.status" /></td>
                      <td class="px-4 py-3 font-medium text-ink">{{ row.learners }}</td>
                      <td class="px-4 py-3 text-muted">{{ percent(row.averageProgress) }}</td>
                      <td class="px-4 py-3 text-muted">{{ percent(row.averageQuiz) }}</td>
                      <td class="px-4 py-3 text-muted">{{ percent(row.averageGrade) }}</td>
                      <td class="px-4 py-3 text-muted">{{ row.certificates }}</td>
                      <td class="px-4 py-3 text-right">
                        <button
                          type="button"
                          class="inline-flex rounded-full border border-line px-2.5 py-1 text-[11px] font-semibold text-muted hover:border-primary hover:text-primary focus:outline-none focus:ring-2 focus:ring-primary"
                          [attr.aria-expanded]="selectedCourseId() === row.course.id"
                          (click)="toggleResults(row.course.id)"
                        >
                          {{
                            selectedCourseId() === row.course.id
                              ? t('results.hideDetails')
                              : t('results.showDetails')
                          }}
                        </button>
                      </td>
                    </tr>
                  }
                </tbody>
              </table>
            </div>
          }
        </section>

        @if (selectedCourse(); as course) {
          <section class="mt-8">
            <div class="flex flex-wrap items-end justify-between gap-3">
              <div>
                <h2 class="text-lg font-semibold text-ink">{{ course.title }}</h2>
                <p class="mt-1 text-xs text-muted">{{ t('results.trainerText') }}</p>
              </div>
              <button
                type="button"
                class="rounded-full border border-line px-3 py-1.5 text-xs font-semibold text-muted hover:border-primary hover:text-primary focus:outline-none focus:ring-2 focus:ring-primary"
                (click)="closeResults()"
              >
                {{ t('exam.close') }}
              </button>
            </div>
            <div class="mt-4">
              <app-trainer-results [courseId]="course.id" />
            </div>
          </section>
        }
      }
    </section>
  `,
})
export class TrainerPerformancePage {
  private readonly trainer = inject(TrainerService);
  private readonly assessment = inject(AssessmentService);
  private readonly lang = inject(LangService);

  readonly courses = signal<TrainerCourse[] | null>(null);
  readonly results = signal<ReadonlyMap<number, CourseResults>>(new Map());
  readonly loading = signal(true);
  readonly error = signal('');
  readonly selectedCourseId = signal<number | null>(null);

  readonly rows = computed(() => buildCoursePerformance(this.courses() ?? [], this.results()));
  readonly summary = computed(() => buildSummary(this.rows(), this.results()));
  readonly selectedCourse = computed(
    () => (this.courses() ?? []).find((course) => course.id === this.selectedCourseId()) ?? null,
  );

  constructor() {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.error.set('');
    this.selectedCourseId.set(null);
    this.trainer.myCourses().subscribe({
      next: (courses) => {
        this.courses.set(courses);
        if (courses.length === 0) {
          this.results.set(new Map());
          this.loading.set(false);
          return;
        }
        let failed = 0;
        const requests = courses.map((course) =>
          this.assessment.trainerResults(course.id).pipe(
            catchError(() => {
              failed += 1;
              return of(null);
            }),
          ),
        );
        forkJoin(requests).subscribe({
          next: (pages) => {
            const next = new Map<number, CourseResults>();
            for (const page of pages) {
              if (page !== null) {
                next.set(page.courseId, page);
              }
            }
            this.results.set(next);
            if (failed > 0) {
              this.error.set(this.t('trainerPerf.partialError'));
            }
            this.loading.set(false);
          },
          error: () => {
            this.error.set(this.t('trainerPerf.error'));
            this.loading.set(false);
          },
        });
      },
      error: (err) => {
        this.courses.set([]);
        this.error.set(this.lang.tApiError(err?.error?.message));
        this.loading.set(false);
      },
    });
  }

  toggleResults(courseId: number): void {
    this.selectedCourseId.set(this.selectedCourseId() === courseId ? null : courseId);
  }

  closeResults(): void {
    this.selectedCourseId.set(null);
  }

  percent(value: number | null): string {
    return value === null ? '—' : `${Math.round(value)}%`;
  }

  t(key: string): string {
    return this.lang.t(key);
  }
}
