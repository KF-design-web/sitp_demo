import { ChangeDetectionStrategy, Component, OnInit, inject, signal } from '@angular/core';
import { AssessmentService } from './assessment.service';
import { AssessmentSettings } from './assessment.models';
import { LangService } from '../core/lang.service';
import { ToastService } from '../core/toast.service';
import { ErrorSlip } from '../ui/error-slip/error-slip';

@Component({
  selector: 'app-assessment-settings',
  imports: [ErrorSlip],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="rounded-2xl border border-line bg-surface p-4 shadow-card">
      <div class="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h2 class="text-lg font-semibold text-ink">{{ t('settings.title') }}</h2>
          <p class="mt-1 text-xs text-muted">{{ t('settings.text') }}</p>
        </div>
        <button
          type="button"
          class="rounded-lg border border-line px-3 py-1.5 text-xs font-semibold text-muted hover:text-ink disabled:opacity-40"
          [disabled]="saving()"
          (click)="load()"
        >{{ t('settings.reload') }}</button>
      </div>

      @if (error()) {
        <div class="mt-3"><app-error-slip [message]="error()" /></div>
      }

      @if (settings(); as s) {
        <div class="mt-4 grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
          <label class="block">
            <span class="text-xs font-semibold text-muted">{{ t('settings.quizWeight') }}</span>
            <input
              type="number"
              min="1"
              max="99"
              class="mt-1 w-full rounded-lg border border-line bg-bg px-3 py-2 text-sm text-ink focus:outline-none focus:ring-2 focus:ring-primary"
              [value]="s.quizWeightPercent"
              (input)="setNumber('quizWeightPercent', $event)"
            />
          </label>
          <label class="block">
            <span class="text-xs font-semibold text-muted">{{ t('settings.examWeight') }}</span>
            <input
              type="number"
              min="1"
              max="99"
              class="mt-1 w-full rounded-lg border border-line bg-bg px-3 py-2 text-sm text-ink focus:outline-none focus:ring-2 focus:ring-primary"
              [value]="s.examWeightPercent"
              (input)="setNumber('examWeightPercent', $event)"
            />
          </label>
          <label class="block">
            <span class="text-xs font-semibold text-muted">{{ t('settings.passGrade') }}</span>
            <input
              type="number"
              min="1"
              max="100"
              class="mt-1 w-full rounded-lg border border-line bg-bg px-3 py-2 text-sm text-ink focus:outline-none focus:ring-2 focus:ring-primary"
              [value]="s.passGradePercent"
              (input)="setNumber('passGradePercent', $event)"
            />
          </label>
          <label class="block">
            <span class="text-xs font-semibold text-muted">{{ t('settings.certificateThreshold') }}</span>
            <input
              type="number"
              min="1"
              max="100"
              class="mt-1 w-full rounded-lg border border-line bg-bg px-3 py-2 text-sm text-ink focus:outline-none focus:ring-2 focus:ring-primary"
              [value]="s.certificateThresholdPercent"
              (input)="setNumber('certificateThresholdPercent', $event)"
            />
          </label>
          <label class="block">
            <span class="text-xs font-semibold text-muted">{{ t('settings.examPass') }}</span>
            <input
              type="number"
              min="1"
              max="100"
              class="mt-1 w-full rounded-lg border border-line bg-bg px-3 py-2 text-sm text-ink focus:outline-none focus:ring-2 focus:ring-primary"
              [value]="s.examPassPercent"
              (input)="setNumber('examPassPercent', $event)"
            />
          </label>
          <label class="block">
            <span class="text-xs font-semibold text-muted">{{ t('settings.examQuestions') }}</span>
            <input
              type="number"
              min="1"
              max="100"
              class="mt-1 w-full rounded-lg border border-line bg-bg px-3 py-2 text-sm text-ink focus:outline-none focus:ring-2 focus:ring-primary"
              [value]="s.examQuestionCount"
              (input)="setNumber('examQuestionCount', $event)"
            />
          </label>
          <label class="block">
            <span class="text-xs font-semibold text-muted">{{ t('settings.examAttempts') }}</span>
            <input
              type="number"
              min="1"
              max="10"
              class="mt-1 w-full rounded-lg border border-line bg-bg px-3 py-2 text-sm text-ink focus:outline-none focus:ring-2 focus:ring-primary"
              [value]="s.examMaxAttempts"
              (input)="setNumber('examMaxAttempts', $event)"
            />
          </label>
          <label class="block">
            <span class="text-xs font-semibold text-muted">{{ t('settings.examCooldown') }}</span>
            <input
              type="number"
              min="0"
              max="365"
              class="mt-1 w-full rounded-lg border border-line bg-bg px-3 py-2 text-sm text-ink focus:outline-none focus:ring-2 focus:ring-primary"
              [value]="s.examCooldownDays"
              (input)="setNumber('examCooldownDays', $event)"
            />
          </label>
          <label class="block">
            <span class="text-xs font-semibold text-muted">{{ t('settings.examMinutes') }}</span>
            <input
              type="number"
              min="1"
              max="480"
              class="mt-1 w-full rounded-lg border border-line bg-bg px-3 py-2 text-sm text-ink focus:outline-none focus:ring-2 focus:ring-primary"
              [value]="s.examTimeLimitMinutes"
              (input)="setNumber('examTimeLimitMinutes', $event)"
            />
          </label>
        </div>

        <div class="mt-3 flex flex-wrap items-center justify-between gap-3">
          <p class="text-xs text-muted">
            {{ t('settings.weightsNote') }}
            @if (s.updatedAt) {
              - {{ t('settings.updated') }} {{ dateLabel(s.updatedAt) }}
              @if (s.updatedByName) {
                {{ s.updatedByName }}
              }
            }
          </p>
          <button
            type="button"
            class="rounded-xl bg-primary px-4 py-2 text-xs font-semibold text-white hover:bg-primary-dark disabled:opacity-40"
            [disabled]="saving()"
            (click)="save()"
          >{{ saving() ? t('settings.saving') : t('settings.save') }}</button>
        </div>
      }
    </section>
  `,
})
export class AssessmentSettingsCard implements OnInit {
  private readonly assessmentService = inject(AssessmentService);
  private readonly langService = inject(LangService);
  private readonly toast = inject(ToastService);

  readonly settings = signal<AssessmentSettings | null>(null);
  readonly saving = signal(false);
  readonly error = signal('');

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.error.set('');
    this.assessmentService.settings().subscribe({
      next: (settings) => this.settings.set(settings),
      error: (err) => this.error.set(this.langService.tApiError(err?.error?.message)),
    });
  }

  setNumber(
    key:
      | 'quizWeightPercent'
      | 'examWeightPercent'
      | 'passGradePercent'
      | 'certificateThresholdPercent'
      | 'examPassPercent'
      | 'examQuestionCount'
      | 'examMaxAttempts'
      | 'examCooldownDays'
      | 'examTimeLimitMinutes',
    event: Event,
  ): void {
    const value = Number((event.target as HTMLInputElement).value);
    this.settings.update((settings) =>
      settings === null ? null : { ...settings, [key]: value },
    );
  }

  save(): void {
    const settings = this.settings();
    if (settings === null) {
      return;
    }
    this.saving.set(true);
    this.error.set('');
    this.assessmentService.saveSettings(settings).subscribe({
      next: (saved) => {
        this.settings.set(saved);
        this.saving.set(false);
        this.toast.success(this.t('settings.saved'));
      },
      error: (err) => {
        this.saving.set(false);
        this.error.set(this.langService.tApiError(err?.error?.message));
      },
    });
  }

  dateLabel(value: string): string {
    return new Date(value).toLocaleString(
      this.langService.lang() === 'fr' ? 'fr-FR' : 'en-GB',
      { dateStyle: 'medium', timeStyle: 'short' },
    );
  }

  t(key: string): string {
    return this.langService.t(key);
  }
}
