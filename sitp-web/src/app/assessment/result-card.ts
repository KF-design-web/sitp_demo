import { ChangeDetectionStrategy, Component, inject, input, output } from '@angular/core';
import { LangService } from '../core/lang.service';
import { CourseResult, QuizResultRow } from './assessment.models';

@Component({
  selector: 'app-result-card',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="rounded-2xl border border-line bg-surface p-4 shadow-card">
      <div class="flex flex-wrap items-start justify-between gap-3">
        <div class="min-w-0">
          <p class="text-xs font-semibold uppercase tracking-wide text-accent-dark">
            {{ result().courseTitle }}
          </p>
          @if (mode() !== 'LEARNER') {
            <p class="mt-1 text-sm font-semibold text-ink">{{ result().learnerName }}</p>
            <p class="text-xs text-muted">{{ result().learnerEmail }}</p>
          }
          <p class="mt-1 text-xs text-muted">
            {{ result().chaptersCompleted }}/{{ result().chaptersTotal }}
            {{ t('results.chapters') }} - {{ result().chaptersComplete
              ? t('results.chaptersComplete')
              : t('results.chaptersIncomplete') }}
          </p>
        </div>
        <div class="flex flex-wrap items-center gap-2">
          @if (result().certificate; as certificate) {
            <span class="rounded-full bg-primary-soft px-2.5 py-1 text-[11px] font-semibold text-primary">
              {{ t('results.certificateIssued') }} {{ certificate.serial }}
            </span>
            @if (certificate.issuedByOverride) {
              <span class="rounded-full bg-error-soft px-2.5 py-1 text-[11px] font-semibold text-error">
                {{ t('results.override') }}
              </span>
            }
          } @else if (result().eligible) {
            <span class="rounded-full bg-accent-soft px-2.5 py-1 text-[11px] font-semibold text-accent-dark">
              {{ t('results.eligible') }}
            </span>
          } @else if (result().passed) {
            <span class="rounded-full bg-bg px-2.5 py-1 text-[11px] font-semibold text-muted">
              {{ t('results.passed') }}
            </span>
          } @else {
            <span class="rounded-full bg-bg px-2.5 py-1 text-[11px] font-semibold text-muted">
              {{ t('results.inProgress') }}
            </span>
          }
        </div>
      </div>

      <div class="mt-4 grid gap-2 sm:grid-cols-4">
        <div class="rounded-xl bg-bg px-3 py-2">
          <p class="text-[11px] font-semibold uppercase tracking-wide text-muted">{{ t('results.quizAverage') }}</p>
          <p class="mt-1 text-lg font-bold text-ink">{{ percent(result().quizAveragePercent) }}</p>
        </div>
        <div class="rounded-xl bg-bg px-3 py-2">
          <p class="text-[11px] font-semibold uppercase tracking-wide text-muted">{{ t('results.examBest') }}</p>
          <p class="mt-1 text-lg font-bold text-ink">{{ percent(result().examBestPercent) }}</p>
        </div>
        <div class="rounded-xl bg-bg px-3 py-2">
          <p class="text-[11px] font-semibold uppercase tracking-wide text-muted">{{ t('results.finalGrade') }}</p>
          <p class="mt-1 text-lg font-bold text-ink">{{ percent(result().finalGradePercent) }}</p>
        </div>
        <div class="rounded-xl bg-bg px-3 py-2">
          <p class="text-[11px] font-semibold uppercase tracking-wide text-muted">{{ t('results.examAttempts') }}</p>
          <p class="mt-1 text-lg font-bold text-ink">
            {{ result().examAttemptsUsed }}/{{ result().examAttemptsMax }}
          </p>
        </div>
      </div>

      <p class="mt-3 text-xs text-muted">
        {{ t('results.weights') }} {{ result().quizWeightPercent }}% / {{ result().examWeightPercent }}%
        - {{ t('results.threshold') }} {{ result().certificateThresholdPercent }}%
        - {{ t('results.passGrade') }} {{ result().passGradePercent }}%
      </p>

      @if (result().certificate; as certificate) {
        <p class="mt-2 text-xs text-muted">
          {{ t('results.issuedOn') }} {{ dateLabel(certificate.issuedAt) }}
          @if (certificate.overrideReason) {
            - {{ certificate.overrideReason }}
          }
        </p>
      }

      @if (!result().eligible && result().eligibilityReasons.length > 0) {
        <ul class="mt-2 space-y-1 text-xs text-muted">
          @for (reason of result().eligibilityReasons; track reason) {
            <li>- {{ reasonLabel(reason) }}</li>
          }
        </ul>
      }

      @if (result().quizzes.length > 0) {
        <div class="mt-4 overflow-x-auto">
          <table class="w-full min-w-[620px] text-left text-xs">
            <thead class="text-[11px] uppercase tracking-wide text-muted">
              <tr>
                <th class="pb-2 pr-3 font-semibold">{{ t('results.chapter') }}</th>
                <th class="pb-2 pr-3 font-semibold">{{ t('results.graded') }}</th>
                <th class="pb-2 pr-3 font-semibold">{{ t('results.practiceBest') }}</th>
                <th class="pb-2 pr-3 font-semibold">{{ t('results.attempts') }}</th>
                @if (canAct()) {
                  <th class="pb-2 font-semibold"></th>
                }
              </tr>
            </thead>
            <tbody class="divide-y divide-line">
              @for (quiz of result().quizzes; track quiz.quizId) {
                <tr>
                  <td class="py-2 pr-3">
                    <p class="font-medium text-ink">{{ quiz.chapterTitle }}</p>
                    <p class="text-muted">{{ quiz.quizTitle }}</p>
                  </td>
                  <td class="py-2 pr-3">
                    <span
                      class="font-semibold"
                      [class]="quiz.gradedPassed === false ? 'text-error' : 'text-ink'"
                    >{{ quiz.gradedScorePercent === null ? t('results.notAttempted') : quiz.gradedScorePercent + '%' }}</span>
                  </td>
                  <td class="py-2 pr-3 text-muted">{{ percent(quiz.practiceBestPercent) }}</td>
                  <td class="py-2 pr-3 text-muted">{{ quiz.attemptCount }}</td>
                  @if (canAct()) {
                    <td class="py-2 text-right">
                      @if (quiz.grantedRetakeAvailable) {
                        <span class="text-[11px] font-semibold text-accent-dark">{{ t('results.grantWaiting') }}</span>
                      } @else {
                        <button
                          type="button"
                          class="rounded-lg border border-line px-2.5 py-1 text-[11px] font-semibold text-muted hover:text-ink disabled:opacity-40"
                          [disabled]="busy()"
                          (click)="grantQuiz.emit({ result: result(), quiz })"
                        >{{ t('results.grantQuiz') }}</button>
                      }
                    </td>
                  }
                </tr>
              }
            </tbody>
          </table>
        </div>
      } @else {
        <p class="mt-4 text-xs text-muted">{{ t('results.noQuizzes') }}</p>
      }

      <div class="mt-4">
        <div class="flex flex-wrap items-center justify-between gap-2">
          <h3 class="text-sm font-semibold text-ink">{{ t('results.examTitle') }}</h3>
          @if (canAct() && result().examExists && !result().extraAttemptGranted) {
            <button
              type="button"
              class="rounded-lg border border-line px-2.5 py-1 text-[11px] font-semibold text-muted hover:text-ink disabled:opacity-40"
              [disabled]="busy()"
              (click)="grantExam.emit(result())"
            >{{ t('results.grantExam') }}</button>
          }
          @if (result().extraAttemptGranted) {
            <span class="text-[11px] font-semibold text-accent-dark">{{ t('results.extraAttemptWaiting') }}</span>
          }
        </div>
        @if (result().examExists) {
          <p class="mt-1 text-xs text-muted">
            {{ result().examPassed === null
              ? t('results.examNotTaken')
              : result().examPassed
                ? t('results.examPassed')
                : t('results.examNotPassed') }}
          </p>
          @if (result().examAttempts.length > 0) {
            <div class="mt-2 overflow-x-auto">
              <table class="w-full min-w-[480px] text-left text-xs">
                <thead class="text-[11px] uppercase tracking-wide text-muted">
                  <tr>
                    <th class="pb-1 pr-3 font-semibold">#</th>
                    <th class="pb-1 pr-3 font-semibold">{{ t('results.status') }}</th>
                    <th class="pb-1 pr-3 font-semibold">{{ t('results.score') }}</th>
                    <th class="pb-1 font-semibold">{{ t('results.submitted') }}</th>
                  </tr>
                </thead>
                <tbody class="divide-y divide-line">
                  @for (attempt of result().examAttempts; track attempt.id) {
                    <tr>
                      <td class="py-1.5 pr-3 text-muted">{{ attempt.attemptNumber }}</td>
                      <td class="py-1.5 pr-3 text-muted">{{ attempt.status }}</td>
                      <td class="py-1.5 pr-3 font-semibold text-ink">{{ attempt.scorePercent }}%</td>
                      <td class="py-1.5 text-muted">{{ attempt.submittedAt ? dateLabel(attempt.submittedAt) : '-' }}</td>
                    </tr>
                  }
                </tbody>
              </table>
            </div>
          }
        } @else {
          <p class="mt-1 text-xs text-muted">{{ t('results.noExam') }}</p>
        }
      </div>

      @if (mode() === 'ADMIN' && !result().certificate) {
        <div class="mt-4 flex flex-wrap gap-2 border-t border-line pt-3">
          @if (result().eligible) {
            <button
              type="button"
              class="rounded-xl bg-primary px-3 py-2 text-xs font-semibold text-white hover:bg-primary-dark disabled:opacity-40"
              [disabled]="busy()"
              (click)="issueCertificate.emit({ result: result(), override: false })"
            >{{ t('results.issueCertificate') }}</button>
          } @else {
            <button
              type="button"
              class="rounded-xl border border-error px-3 py-2 text-xs font-semibold text-error hover:bg-error-soft disabled:opacity-40"
              [disabled]="busy()"
              (click)="issueCertificate.emit({ result: result(), override: true })"
            >{{ t('results.overrideIssue') }}</button>
          }
        </div>
      }
    </section>
  `,
})
export class ResultCard {
  private readonly langService = inject(LangService);

  readonly result = input.required<CourseResult>();
  readonly mode = input<'LEARNER' | 'TRAINER' | 'ADMIN'>('LEARNER');
  readonly busy = input(false);
  readonly grantQuiz = output<{ result: CourseResult; quiz: QuizResultRow }>();
  readonly grantExam = output<CourseResult>();
  readonly issueCertificate = output<{ result: CourseResult; override: boolean }>();

  canAct(): boolean {
    return this.mode() === 'TRAINER' || this.mode() === 'ADMIN';
  }

  percent(value: number | null): string {
    return value === null ? '-' : `${value}%`;
  }

  dateLabel(value: string): string {
    return new Date(value).toLocaleString(
      this.langService.lang() === 'fr' ? 'fr-FR' : 'en-GB',
      { dateStyle: 'medium', timeStyle: 'short' },
    );
  }

  reasonLabel(reason: string): string {
    if (reason === 'CHAPTERS_INCOMPLETE') return this.t('results.reasonChapters');
    if (reason === 'FINAL_EXAM_NOT_TAKEN') return this.t('results.reasonExamTaken');
    if (reason === 'EXAM_NOT_PASSED') return this.t('results.reasonExamPass');
    if (reason === 'GRADE_BELOW_THRESHOLD') return this.t('results.reasonGrade');
    if (reason === 'NO_FINAL_GRADE') return this.t('results.reasonNoGrade');
    if (reason === 'NO_ASSESSMENTS') return this.t('results.reasonNoAssessments');
    return reason;
  }

  t(key: string): string {
    return this.langService.t(key);
  }
}
