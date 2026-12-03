import {
  ChangeDetectionStrategy,
  Component,
  computed,
  effect,
  inject,
  input,
  signal,
} from '@angular/core';
import { AssessmentService } from './assessment.service';
import { AdminService } from '../admin/admin.service';
import {
  CourseResult,
  CourseResults,
  LearnerResults,
  QuizResultRow,
} from './assessment.models';
import { ResultCard } from './result-card';
import { LangService } from '../core/lang.service';
import { ToastService } from '../core/toast.service';
import { ErrorSlip } from '../ui/error-slip/error-slip';
import { InfinityLoader } from '../ui/infinity-loader/infinity-loader';

export interface ResultCourseOption {
  id: number;
  title: string;
}

@Component({
  selector: 'app-admin-results',
  imports: [ResultCard, ErrorSlip, InfinityLoader],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="rounded-2xl border border-line bg-surface p-4 shadow-card">
      <div class="flex flex-wrap items-end justify-between gap-3">
        <div>
          <h2 class="text-lg font-semibold text-ink">{{ t('results.adminTitle') }}</h2>
          <p class="mt-1 text-xs text-muted">{{ t('results.adminText') }}</p>
        </div>
        <div class="flex flex-wrap items-center gap-2">
          @if (courses().length > 0) {
            <label class="text-xs font-semibold text-muted">
              {{ t('results.courseRoster') }}
              <select
                class="ml-2 rounded-lg border border-line bg-bg px-2 py-1.5 text-xs text-ink focus:outline-none focus:ring-2 focus:ring-primary"
                [value]="selectedCourseId() ?? ''"
                (change)="selectCourse($any($event.target).value)"
              >
                <option value="">{{ t('results.chooseCourse') }}</option>
                @for (course of courses(); track course.id) {
                  <option [value]="course.id">{{ course.title }}</option>
                }
              </select>
            </label>
          }
          <button
            type="button"
            class="rounded-lg border border-line px-3 py-1.5 text-xs font-semibold text-muted hover:text-ink"
            (click)="load()"
          >{{ t('results.refresh') }}</button>
        </div>
      </div>

      @if (error()) {
        <div class="mt-3"><app-error-slip [message]="error()" /></div>
      }
      @if (loading()) {
        <div class="mt-5 flex items-center gap-3 text-sm text-muted">
          <app-infinity-loader size="sm" />
          {{ t('results.loading') }}
        </div>
      } @else if (courseResults(); as page) {
        @if (page.learners.length === 0) {
          <p class="mt-5 rounded-xl border border-dashed border-line bg-bg px-4 py-3 text-sm text-muted">
            {{ t('results.noLearners') }}
          </p>
        } @else {
          <div class="mt-4 space-y-3">
            @for (result of page.learners; track result.learnerId) {
              <app-result-card
                [result]="result"
                mode="ADMIN"
                [busy]="busy()"
                (grantQuiz)="grantQuiz($event.result, $event.quiz)"
                (grantExam)="grantExam($event)"
                (issueCertificate)="issueCertificate($event.result, $event.override)"
              />
            }
          </div>
        }
      } @else if (visibleLearnerResults(); as page) {
        @if (page.results.length === 0) {
          <p class="mt-5 rounded-xl border border-dashed border-line bg-bg px-4 py-3 text-sm text-muted">
            {{ t('results.noCourses') }}
          </p>
        } @else {
          <div class="mt-4 space-y-3">
            @for (result of page.results; track result.courseId) {
              <app-result-card
                [result]="result"
                mode="ADMIN"
                [busy]="busy()"
                (grantQuiz)="grantQuiz($event.result, $event.quiz)"
                (grantExam)="grantExam($event)"
                (issueCertificate)="issueCertificate($event.result, $event.override)"
              />
            }
          </div>
        }
      } @else {
        <p class="mt-5 rounded-xl border border-dashed border-line bg-bg px-4 py-3 text-sm text-muted">
          {{ t('results.chooseLearner') }}
        </p>
      }
    </section>
  `,
})
export class AdminResults {
  private readonly assessmentService = inject(AssessmentService);
  private readonly adminService = inject(AdminService);
  private readonly langService = inject(LangService);
  private readonly toast = inject(ToastService);

  readonly learnerId = input<number | null>(null);
  readonly initialCourseId = input<number | null>(null);
  readonly courses = input<ResultCourseOption[]>([]);
  readonly learnerResults = signal<LearnerResults | null>(null);
  readonly courseResults = signal<CourseResults | null>(null);
  readonly selectedCourseId = signal<number | null>(null);
  readonly loading = signal(false);
  readonly busy = signal(false);
  readonly error = signal('');

  readonly visibleLearnerResults = computed(() => {
    const page = this.learnerResults();
    if (page === null) {
      return null;
    }
    const courseId = this.selectedCourseId();
    if (courseId === null) {
      return page;
    }
    return {
      ...page,
      results: page.results.filter((result) => result.courseId === courseId),
    };
  });

  constructor() {
    effect(() => {
      const learnerId = this.learnerId();
      const initialCourseId = this.initialCourseId();
      this.selectedCourseId.set(initialCourseId);
      this.courseResults.set(null);
      if (learnerId !== null) {
        this.loadLearner(learnerId);
      } else if (initialCourseId !== null) {
        this.loadCourse(initialCourseId);
      } else {
        this.learnerResults.set(null);
      }
    });
  }

  load(): void {
    const courseId = this.selectedCourseId();
    if (courseId !== null) {
      this.loadCourse(courseId);
      return;
    }
    const learnerId = this.learnerId();
    if (learnerId !== null) {
      this.loadLearner(learnerId);
    }
  }

  selectCourse(value: string): void {
    const courseId = value === '' ? null : Number(value);
    this.selectedCourseId.set(courseId);
    if (courseId === null) {
      this.courseResults.set(null);
      return;
    }
    this.loadCourse(courseId);
  }

  grantQuiz(result: CourseResult, quiz: QuizResultRow): void {
    const reason = window.prompt(this.t('results.grantReason'));
    if (!reason || reason.trim().length === 0) {
      return;
    }
    this.busy.set(true);
    this.assessmentService
      .grantAsAdmin({
        learnerId: result.learnerId ?? 0,
        courseId: result.courseId,
        kind: 'QUIZ_GRADED_RETAKE',
        quizId: quiz.quizId,
        reason: reason.trim(),
      })
      .subscribe({
        next: () => {
          this.busy.set(false);
          this.toast.success(this.t('results.grantSaved'));
          this.load();
        },
        error: (err) => {
          this.busy.set(false);
          this.toast.error(this.langService.tApiError(err?.error?.message));
        },
      });
  }

  grantExam(result: CourseResult): void {
    if (!result.examId) {
      return;
    }
    const reason = window.prompt(this.t('results.grantReason'));
    if (!reason || reason.trim().length === 0) {
      return;
    }
    this.busy.set(true);
    this.assessmentService
      .grantAsAdmin({
        learnerId: result.learnerId ?? 0,
        courseId: result.courseId,
        kind: 'EXAM_EXTRA_ATTEMPT',
        examId: result.examId,
        reason: reason.trim(),
      })
      .subscribe({
        next: () => {
          this.busy.set(false);
          this.toast.success(this.t('results.grantSaved'));
          this.load();
        },
        error: (err) => {
          this.busy.set(false);
          this.toast.error(this.langService.tApiError(err?.error?.message));
        },
      });
  }

  issueCertificate(result: CourseResult, override: boolean): void {
    if (!result.learnerEmail) {
      return;
    }
    let reason = '';
    if (override) {
      reason = window.prompt(this.t('results.overrideReason')) ?? '';
      if (reason.trim().length === 0) {
        return;
      }
    }
    this.busy.set(true);
    this.adminService
      .issueCertificate(
        result.learnerEmail,
        result.courseId,
        result.courseTitle,
        override,
        reason.trim(),
      )
      .subscribe({
        next: () => {
          this.busy.set(false);
          this.toast.success(this.t('results.certificateIssuedToast'));
          this.load();
        },
        error: (err) => {
          this.busy.set(false);
          this.toast.error(this.langService.tApiError(err?.error?.message));
        },
      });
  }

  t(key: string): string {
    return this.langService.t(key);
  }

  private loadLearner(learnerId: number): void {
    this.loading.set(true);
    this.error.set('');
    this.assessmentService.adminLearnerResults(learnerId).subscribe({
      next: (page) => {
        this.learnerResults.set(page);
        this.courseResults.set(null);
        this.loading.set(false);
      },
      error: (err) => {
        this.error.set(this.langService.tApiError(err?.error?.message));
        this.loading.set(false);
      },
    });
  }

  private loadCourse(courseId: number): void {
    this.loading.set(true);
    this.error.set('');
    this.assessmentService.adminCourseResults(courseId).subscribe({
      next: (page) => {
        this.courseResults.set(page);
        this.learnerResults.set(null);
        this.loading.set(false);
      },
      error: (err) => {
        this.error.set(this.langService.tApiError(err?.error?.message));
        this.loading.set(false);
      },
    });
  }
}
