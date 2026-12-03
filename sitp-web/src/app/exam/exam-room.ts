import {
  ChangeDetectionStrategy,
  Component,
  OnDestroy,
  OnInit,
  computed,
  inject,
  input,
  output,
  signal,
} from '@angular/core';
import { ExamService } from './exam.service';
import {
  ExamQuestionResult,
  ExamResult,
  ExamStart,
  ExamStartQuestion,
} from './exam.models';
import { LangService } from '../core/lang.service';
import { Button } from '../ui/button/button';
import { ErrorSlip } from '../ui/error-slip/error-slip';
import { ConfirmModal } from '../ui/confirm-modal/confirm-modal';

type SaveState = 'idle' | 'saving' | 'saved';

@Component({
  selector: 'app-exam-room',
  imports: [Button, ErrorSlip, ConfirmModal],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    @if (result(); as done) {
      <section class="rounded-2xl border border-line bg-surface p-5 shadow-card">
        <div
          class="rounded-xl border px-4 py-4"
          [class]="done.passed
            ? 'border-primary/40 bg-primary-soft/50'
            : 'border-error/30 bg-error-soft'"
        >
          <div class="flex flex-wrap items-start justify-between gap-3">
            <div>
              <p class="text-[11px] font-semibold uppercase tracking-wide text-muted">
                {{ t('exam.resultTitle') }}
              </p>
              <h2 class="mt-1 text-xl font-bold" [class]="done.passed ? 'text-primary' : 'text-error'">
                {{ done.passed ? t('exam.passed') : t('exam.failed') }}
              </h2>
              <p class="mt-1 text-sm text-muted">
                {{ done.correctCount }}/{{ done.questionCount }} ·
                {{ done.scorePercent }}% / {{ done.passPercent }}%
              </p>
            </div>
            <div class="text-right text-xs text-muted">
              <p>{{ t('exam.attemptNumber') }} {{ done.attemptNumber }}</p>
              @if (done.late) {
                <p class="mt-1 text-error">{{ t('exam.late') }}</p>
              }
            </div>
          </div>
          <p class="mt-3 text-xs text-muted">
            @if (done.passed) {
              {{ t('exam.passedHint') }}
            } @else if (done.cooldownEndsAt) {
              {{ t('exam.cooldownUntil') }} {{ formatDate(done.cooldownEndsAt) }}
            } @else {
              {{ t('exam.attemptsLeft') }} {{ done.attemptsLeft }}
            }
          </p>
        </div>

        <ol class="mt-4 space-y-3">
          @for (question of attempt().questions; track question.id) {
            @if (resultOf(question.id); as answer) {
              <li
                class="rounded-xl border p-4"
                [class]="answer.correct ? 'border-primary/30 bg-surface' : 'border-error/30 bg-surface'"
              >
                <div class="flex items-start justify-between gap-3">
                  <p class="text-sm font-medium text-ink">
                    <span class="mr-1 text-muted">{{ question.position }}.</span>{{ answer.prompt }}
                  </p>
                  <span
                    class="shrink-0 rounded-full px-2 py-0.5 text-[11px] font-bold"
                    [class]="answer.correct ? 'bg-primary-soft text-primary' : 'bg-error-soft text-error'"
                  >{{ answer.correct ? '✓' : '✕' }}</span>
                </div>
                <ul class="mt-2 space-y-1.5 text-sm">
                  @for (option of question.options; track option.id) {
                    <li
                      class="flex items-start gap-2"
                      [class]="answer.selectedOptionIds.includes(option.id)
                        ? (answer.correct ? 'font-semibold text-primary' : 'text-error')
                        : 'text-muted'"
                    >
                      <span class="mt-0.5 w-4 shrink-0 text-center text-xs font-bold">
                        {{ answer.selectedOptionIds.includes(option.id) ? (answer.correct ? '✓' : '✕') : '' }}
                      </span>
                      <span>{{ option.text }}</span>
                    </li>
                  }
                </ul>
              </li>
            }
          }
        </ol>

        <div class="mt-5 flex justify-end">
          <app-button type="button" [compact]="true" variant="secondary" (click)="close()">
            {{ t('exam.close') }}
          </app-button>
        </div>
      </section>
    } @else {
      <section class="rounded-2xl border border-line bg-surface shadow-card">
        <div class="sticky top-0 z-10 rounded-t-2xl border-b border-line bg-surface/95 px-5 py-4 backdrop-blur">
          <div class="flex flex-wrap items-center justify-between gap-3">
            <div class="min-w-0">
              <p class="text-[11px] font-semibold uppercase tracking-wide text-muted">
                {{ t('exam.room') }}
              </p>
              <h2 class="truncate text-lg font-semibold text-ink">{{ attempt().title }}</h2>
              <p class="mt-0.5 text-[11px] text-muted">
                {{ t('exam.attemptNumber') }} {{ attempt().attemptNumber }} ·
                {{ t('exam.passMark') }} {{ attempt().passPercent }}% ·
                {{ t('exam.questions') }} {{ attempt().questions.length }}
              </p>
            </div>
            <div class="flex flex-wrap items-center gap-3">
              <span
                class="rounded-full px-3 py-1.5 text-sm font-bold tabular-nums"
                [class]="lowTime() ? 'bg-error-soft text-error' : 'bg-primary-soft text-primary'"
              >{{ countdown() }}</span>
              <app-button
                type="button"
                [compact]="true"
                [loading]="submitting()"
                [loadingLabel]="t('exam.submitting')"
                (click)="askSubmit()"
              >{{ t('exam.submit') }}</app-button>
            </div>
          </div>
          <div class="mt-3 flex flex-wrap items-center justify-between gap-2 text-[11px] text-muted">
            <span>{{ t('exam.answered') }} {{ answeredCount() }}/{{ attempt().questions.length }}</span>
            <span>
              @if (saveState() === 'saving') {
                {{ t('exam.saving') }}
              } @else if (saveState() === 'saved') {
                {{ t('exam.saved') }}
              } @else {
                {{ t('exam.autosaveHint') }}
              }
            </span>
          </div>
        </div>

        <div class="px-5 py-4">
          <div class="flex flex-wrap gap-1.5">
            @for (question of attempt().questions; track question.id) {
              <button
                type="button"
                class="h-8 w-8 rounded-full border text-xs font-semibold"
                [class]="isAnswered(question.id)
                  ? 'border-primary bg-primary-soft text-primary'
                  : 'border-line bg-bg text-muted hover:border-primary'"
                [attr.aria-label]="t('exam.goToQuestion') + ' ' + question.position"
                (click)="scrollToQuestion(question.id)"
              >{{ question.position }}</button>
            }
          </div>

          @if (error()) {
            <div class="mt-3">
              <app-error-slip [message]="error()" />
            </div>
          }

          <ol class="mt-4 space-y-4">
            @for (question of attempt().questions; track question.id) {
              <li
                class="scroll-mt-40 rounded-xl border border-line bg-bg p-4"
                [attr.id]="'exam-q-' + question.id"
              >
                <p class="text-sm font-medium text-ink">
                  <span class="mr-1 text-muted">{{ question.position }}.</span>{{ question.prompt }}
                  <span class="ml-1 rounded-full bg-surface px-2 py-0.5 text-[10px] font-semibold uppercase tracking-wide text-muted">
                    {{ question.type === 'MULTIPLE_CHOICE' ? t('exam.multiple') : t('exam.single') }}
                  </span>
                </p>
                <div class="mt-2 space-y-1.5">
                  @for (option of question.options; track option.id) {
                    <label class="flex cursor-pointer items-start gap-2 rounded-lg border border-line bg-surface px-3 py-2 text-sm text-ink hover:border-primary">
                      <input
                        [type]="question.type === 'MULTIPLE_CHOICE' ? 'checkbox' : 'radio'"
                        [name]="'exam-' + question.id"
                        [checked]="isSelected(question.id, option.id)"
                        (change)="toggle(question, option.id)"
                        class="mt-0.5 accent-[var(--color-primary)]"
                      />
                      <span>{{ option.text }}</span>
                    </label>
                  }
                </div>
              </li>
            }
          </ol>

          <div class="mt-5 flex flex-wrap items-center justify-between gap-3 border-t border-line pt-4">
            <p class="text-[11px] text-muted">
              {{ t('exam.submitHint') }}
            </p>
            <app-button
              type="button"
              [compact]="true"
              [loading]="submitting()"
              [loadingLabel]="t('exam.submitting')"
              (click)="askSubmit()"
            >{{ t('exam.submit') }}</app-button>
          </div>
        </div>
      </section>
    }

    @if (confirmOpen()) {
      <app-confirm-modal
        [title]="t('exam.confirmTitle')"
        [text]="confirmText()"
        [confirmLabel]="t('exam.confirmSubmit')"
        [cancelLabel]="t('exam.confirmKeep')"
        (confirm)="confirmSubmit()"
        (cancel)="confirmOpen.set(false)"
      />
    }
  `,
})
export class ExamRoom implements OnInit, OnDestroy {
  private examService = inject(ExamService);
  private lang = inject(LangService);

  readonly attempt = input.required<ExamStart>();
  readonly submitted = output<ExamResult>();
  readonly closed = output<void>();

  protected readonly answers = signal<Record<number, number[]>>({});
  protected readonly result = signal<ExamResult | null>(null);
  protected readonly submitting = signal(false);
  protected readonly error = signal('');
  protected readonly remaining = signal(0);
  protected readonly confirmOpen = signal(false);
  protected readonly saveState = signal<SaveState>('idle');

  protected readonly countdown = computed(() => {
    const total = Math.max(0, this.remaining());
    const minutes = Math.floor(total / 60);
    const seconds = total % 60;
    return `${String(minutes).padStart(2, '0')}:${String(seconds).padStart(2, '0')}`;
  });

  protected readonly lowTime = computed(() => this.remaining() <= 300);

  protected readonly answeredCount = computed(() =>
    this.attempt().questions.filter((question) => this.isAnswered(question.id)).length,
  );

  protected readonly confirmText = computed(() => {
    const unanswered = this.attempt().questions.length - this.answeredCount();
    return unanswered > 0
      ? this.t('exam.confirmTextUnanswered').replace('{count}', String(unanswered))
      : this.t('exam.confirmTextReady');
  });

  private deadline = 0;
  private timer: ReturnType<typeof setInterval> | undefined;
  private autosaveTimer: ReturnType<typeof setInterval> | undefined;
  private lastSaved = '';
  private autoSubmitted = false;

  ngOnInit(): void {
    const initial: Record<number, number[]> = {};
    for (const question of this.attempt().questions) {
      initial[question.id] = [...question.selectedOptionIds];
    }
    this.answers.set(initial);

    const serverNow = new Date(this.attempt().serverNow).getTime();
    const expiresAt = new Date(this.attempt().expiresAt).getTime();
    this.deadline = Date.now() + Math.max(0, expiresAt - serverNow);
    this.tick();
    this.timer = window.setInterval(() => this.tick(), 1000);
    this.autosaveTimer = window.setInterval(() => this.autosave(), 10000);
  }

  ngOnDestroy(): void {
    if (this.timer !== undefined) {
      window.clearInterval(this.timer);
    }
    if (this.autosaveTimer !== undefined) {
      window.clearInterval(this.autosaveTimer);
    }
  }

  protected t(key: string): string {
    return this.lang.t(key);
  }

  protected isSelected(questionId: number, optionId: number): boolean {
    return (this.answers()[questionId] ?? []).includes(optionId);
  }

  protected isAnswered(questionId: number): boolean {
    return (this.answers()[questionId] ?? []).length > 0;
  }

  protected toggle(question: ExamStartQuestion, optionId: number): void {
    if (this.result() || this.submitting()) {
      return;
    }
    const current = this.answers()[question.id] ?? [];
    const next = question.type === 'MULTIPLE_CHOICE'
      ? current.includes(optionId)
        ? current.filter((id) => id !== optionId)
        : [...current, optionId]
      : [optionId];
    this.answers.update((all) => ({ ...all, [question.id]: next }));
    this.saveState.set('idle');
  }

  protected scrollToQuestion(questionId: number): void {
    document
      .getElementById('exam-q-' + questionId)
      ?.scrollIntoView({ behavior: 'smooth', block: 'start' });
  }

  protected askSubmit(): void {
    if (this.result() || this.submitting()) {
      return;
    }
    this.confirmOpen.set(true);
  }

  protected confirmSubmit(): void {
    this.confirmOpen.set(false);
    this.doSubmit();
  }

  protected close(): void {
    this.closed.emit();
  }

  protected resultOf(questionId: number): ExamQuestionResult | null {
    return this.result()?.questions.find((question) => question.questionId === questionId) ?? null;
  }

  protected formatDate(iso: string | null): string {
    if (!iso) {
      return '';
    }
    return new Date(iso).toLocaleString(
      this.lang.lang() === 'fr' ? 'fr-FR' : 'en-GB',
      { dateStyle: 'medium', timeStyle: 'short' },
    );
  }

  private tick(): void {
    const seconds = Math.max(0, Math.ceil((this.deadline - Date.now()) / 1000));
    this.remaining.set(seconds);
    if (seconds <= 0 && !this.result() && !this.submitting() && !this.autoSubmitted) {
      this.autoSubmitted = true;
      this.doSubmit();
    }
  }

  private autosave(): void {
    if (this.result() || this.submitting() || this.remaining() <= 0) {
      return;
    }
    const payload = this.payload();
    const fingerprint = JSON.stringify(payload);
    if (fingerprint === this.lastSaved) {
      return;
    }
    this.saveState.set('saving');
    this.examService.autosave(this.attempt().attemptId, payload).subscribe({
      next: () => {
        this.lastSaved = fingerprint;
        this.saveState.set('saved');
      },
      error: () => this.saveState.set('idle'),
    });
  }

  private doSubmit(): void {
    if (this.result() || this.submitting()) {
      return;
    }
    this.error.set('');
    this.submitting.set(true);
    if (this.autosaveTimer !== undefined) {
      window.clearInterval(this.autosaveTimer);
      this.autosaveTimer = undefined;
    }

    this.examService.submit(this.attempt().attemptId, this.payload()).subscribe({
      next: (result) => {
        this.submitting.set(false);
        this.result.set(result);
        this.submitted.emit(result);
        if (this.timer !== undefined) {
          window.clearInterval(this.timer);
          this.timer = undefined;
        }
      },
      error: (err) => {
        this.submitting.set(false);
        this.error.set(this.lang.tApiError(err?.error?.message));
      },
    });
  }

  private payload() {
    return this.attempt().questions.map((question) => ({
      questionId: question.id,
      optionIds: this.answers()[question.id] ?? [],
    }));
  }
}
