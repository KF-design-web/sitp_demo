import { ChangeDetectionStrategy, Component, OnChanges, OnInit, SimpleChanges, inject, input, signal } from '@angular/core';
import { AssessmentService } from './assessment.service';
import { CourseResult, CourseResults, QuizResultRow } from './assessment.models';
import { ResultCard } from './result-card';
import { LangService } from '../core/lang.service';
import { ToastService } from '../core/toast.service';
import { ErrorSlip } from '../ui/error-slip/error-slip';
import { InfinityLoader } from '../ui/infinity-loader/infinity-loader';

@Component({
  selector: 'app-trainer-results',
  imports: [ResultCard, ErrorSlip, InfinityLoader],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="rounded-2xl border border-line bg-surface p-4 shadow-card">
      <div class="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h2 class="text-lg font-semibold text-ink">{{ t('results.trainerTitle') }}</h2>
          <p class="mt-1 text-xs text-muted">{{ t('results.trainerText') }}</p>
        </div>
        <button
          type="button"
          class="rounded-lg border border-line px-3 py-1.5 text-xs font-semibold text-muted hover:text-ink"
          (click)="load()"
        >{{ t('results.refresh') }}</button>
      </div>

      @if (error()) {
        <div class="mt-3"><app-error-slip [message]="error()" /></div>
      }
      @if (loading()) {
        <div class="mt-5 flex items-center gap-3 text-sm text-muted">
          <app-infinity-loader size="sm" />
          {{ t('results.loading') }}
        </div>
      } @else if (data(); as page) {
        @if (page.learners.length === 0) {
          <p class="mt-5 rounded-xl border border-dashed border-line bg-bg px-4 py-3 text-sm text-muted">
            {{ t('results.noLearners') }}
          </p>
        } @else {
          <div class="mt-4 overflow-x-auto rounded-xl border border-line">
            <table class="w-full min-w-[860px] text-left text-sm">
              <thead class="bg-bg text-[11px] uppercase tracking-wide text-muted">
                <tr>
                  <th class="px-3 py-2 font-semibold">{{ t('results.learner') }}</th>
                  <th class="px-3 py-2 font-semibold">{{ t('results.chapters') }}</th>
                  <th class="px-3 py-2 font-semibold">{{ t('results.quizAverage') }}</th>
                  <th class="px-3 py-2 font-semibold">{{ t('results.examBest') }}</th>
                  <th class="px-3 py-2 font-semibold">{{ t('results.finalGrade') }}</th>
                  <th class="px-3 py-2 font-semibold">{{ t('results.status') }}</th>
                  <th class="px-3 py-2 text-right font-semibold">{{ t('results.details') }}</th>
                </tr>
              </thead>
              <tbody class="divide-y divide-line">
                @for (result of page.learners; track result.learnerId) {
                  <tr class="align-top hover:bg-bg/60">
                    <td class="px-3 py-3">
                      <p class="font-semibold text-ink">{{ result.learnerName }}</p>
                      <p class="text-xs text-muted">{{ result.learnerEmail }}</p>
                    </td>
                    <td class="px-3 py-3">
                      <p class="font-semibold text-ink">{{ result.chaptersCompleted }}/{{ result.chaptersTotal }}</p>
                      <p class="text-xs text-muted">
                        {{ result.chaptersComplete
                          ? t('results.chaptersComplete')
                          : t('results.chaptersIncomplete') }}
                      </p>
                    </td>
                    <td class="px-3 py-3 font-semibold text-ink">{{ percent(result.quizAveragePercent) }}</td>
                    <td class="px-3 py-3 text-muted">
                      {{ result.examExists ? percent(result.examBestPercent) : '-' }}
                    </td>
                    <td class="px-3 py-3 font-semibold text-ink">{{ percent(result.finalGradePercent) }}</td>
                    <td class="px-3 py-3">
                      <span class="inline-flex rounded-full px-2.5 py-1 text-[11px] font-semibold" [class]="statusClass(result)">
                        {{ statusLabel(result) }}
                      </span>
                    </td>
                    <td class="px-3 py-3 text-right">
                      <button
                        type="button"
                        class="inline-flex items-center gap-1.5 rounded-lg border border-line px-2.5 py-1.5 text-[11px] font-semibold text-muted hover:text-ink"
                        [attr.aria-expanded]="isOpen(result)"
                        (click)="toggle(result)"
                      >
                        {{ isOpen(result) ? t('results.hideDetails') : t('results.showDetails') }}
                        <span class="transition-transform" [class.rotate-180]="isOpen(result)">&darr;</span>
                      </button>
                    </td>
                  </tr>
                  @if (isOpen(result)) {
                    <tr>
                      <td colspan="7" class="bg-bg/40 px-3 py-3">
                        <app-result-card
                          [result]="result"
                          mode="TRAINER"
                          [busy]="busy()"
                          (grantQuiz)="grantQuiz($event.result, $event.quiz)"
                          (grantExam)="grantExam($event)"
                        />
                      </td>
                    </tr>
                  }
                }
              </tbody>
            </table>
          </div>
        }
      }
    </section>
  `,
})
export class TrainerResults implements OnInit, OnChanges {
  private readonly assessmentService = inject(AssessmentService);
  private readonly langService = inject(LangService);
  private readonly toast = inject(ToastService);

  readonly courseId = input.required<number>();
  readonly data = signal<CourseResults | null>(null);
  readonly loading = signal(false);
  readonly busy = signal(false);
  readonly error = signal('');
  private readonly expanded = signal<ReadonlySet<number>>(new Set());

  ngOnInit(): void {
    this.load();
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['courseId'] && !changes['courseId'].firstChange) {
      this.expanded.set(new Set());
      this.load();
    }
  }

  load(): void {
    const courseId = this.courseId();
    if (!courseId) {
      return;
    }
    this.loading.set(true);
    this.error.set('');
    this.assessmentService.trainerResults(courseId).subscribe({
      next: (page) => {
        this.data.set(page);
        this.loading.set(false);
      },
      error: (err) => {
        this.error.set(this.langService.tApiError(err?.error?.message));
        this.loading.set(false);
      },
    });
  }

  isOpen(result: CourseResult): boolean {
    return this.expanded().has(this.key(result));
  }

  toggle(result: CourseResult): void {
    const key = this.key(result);
    const next = new Set(this.expanded());
    if (next.has(key)) {
      next.delete(key);
    } else {
      next.add(key);
    }
    this.expanded.set(next);
  }

  percent(value: number | null): string {
    return value === null ? '-' : `${value}%`;
  }

  statusLabel(result: CourseResult): string {
    if (result.certificate) {
      return result.certificate.issuedByOverride
        ? `${this.t('results.certificateIssued')} - ${this.t('results.override')}`
        : this.t('results.certificateIssued');
    }
    if (result.eligible) {
      return this.t('results.eligible');
    }
    if (result.passed) {
      return this.t('results.passed');
    }
    return this.t('results.inProgress');
  }

  statusClass(result: CourseResult): string {
    if (result.certificate) {
      return 'bg-primary-soft text-primary';
    }
    if (result.eligible) {
      return 'bg-accent-soft text-accent-dark';
    }
    return 'bg-bg text-muted';
  }

  grantQuiz(result: CourseResult, quiz: QuizResultRow): void {
    const reason = window.prompt(this.t('results.grantReason'));
    if (!reason || reason.trim().length === 0) {
      return;
    }
    this.busy.set(true);
    this.assessmentService
      .grantAsTrainer({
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
      .grantAsTrainer({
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

  t(key: string): string {
    return this.langService.t(key);
  }

  private key(result: CourseResult): number {
    return result.learnerId ?? 0;
  }
}
