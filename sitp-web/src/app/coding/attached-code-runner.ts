import {
  AfterViewInit,
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  computed,
  effect,
  inject,
  input,
  output,
  signal,
  viewChild,
} from '@angular/core';
import { LangService } from '../core/lang.service';
import { buildPreviewDocument } from '../ide/code-runner';
import { Button } from '../ui/button/button';
import {
  CodingDraft,
  CodingExercise,
  CodingLanguage,
  CodingSave,
} from './coding.models';

type CheckState = 'none' | 'match' | 'mismatch';

@Component({
  selector: 'app-attached-code-runner',
  imports: [Button],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section
      class="rounded-2xl border border-line bg-surface p-5 shadow-card"
      aria-labelledby="attached-coding-title"
    >
      <div class="flex flex-wrap items-start justify-between gap-3">
        <div class="min-w-0">
          <p class="text-[11px] font-semibold uppercase tracking-wide text-accent-dark">
            {{ t('coding.eyebrow') }}
          </p>
          <h3 id="attached-coding-title" class="mt-1 text-lg font-semibold text-ink">
            {{ exercise().title }}
          </h3>
          <p class="mt-2 max-w-3xl text-sm text-muted">{{ exercise().prompt }}</p>
        </div>
        <span
          class="shrink-0 rounded-full bg-primary-soft px-2.5 py-1 text-[11px] font-semibold text-primary"
        >
          {{ t(languageKey()) }}
        </span>
      </div>

      <div class="mt-4 grid gap-4 lg:grid-cols-2">
        <div class="min-w-0">
          <div class="flex flex-wrap items-center justify-between gap-2">
            <label for="attached-code-editor" class="text-sm font-medium text-ink">
              {{ t('coding.yourCode') }}
            </label>
            <span class="text-[11px] text-muted">{{ t('coding.mode') }}: {{ t(languageKey()) }}</span>
          </div>
          <textarea
            id="attached-code-editor"
            [value]="code()"
            (input)="onCodeInput($event)"
            spellcheck="false"
            autocomplete="off"
            autocapitalize="off"
            wrap="off"
            class="mt-1 min-h-80 w-full resize-y rounded-lg border border-line bg-bg p-3 font-mono text-xs leading-5 text-ink focus:border-primary focus:outline-none focus:ring-2 focus:ring-primary/30"
          ></textarea>

          <div class="mt-2 flex flex-wrap items-center gap-2">
            @if (isPreview()) {
              <button
                id="attached-code-run"
                type="button"
                class="rounded-full bg-primary px-4 py-1.5 text-xs font-semibold text-white transition-colors hover:bg-primary-dark focus:outline-none focus:ring-2 focus:ring-primary"
                (click)="run()"
              >
                {{ t('coding.run') }}
              </button>
            } @else {
              <button
                id="attached-code-check"
                type="button"
                class="rounded-full bg-primary px-4 py-1.5 text-xs font-semibold text-white transition-colors hover:bg-primary-dark focus:outline-none focus:ring-2 focus:ring-primary"
                (click)="checkOutput()"
              >
                {{ t('coding.check') }}
              </button>
            }
            <button
              id="attached-code-reset"
              type="button"
              class="rounded-full border border-line bg-surface px-4 py-1.5 text-xs font-semibold text-muted transition-colors hover:bg-bg hover:text-ink focus:outline-none focus:ring-2 focus:ring-primary"
              (click)="reset()"
            >
              {{ t('coding.reset') }}
            </button>
            @if (isPreview()) {
              <span class="text-[11px] text-muted">{{ runsLabel() }}</span>
            }
          </div>
        </div>

        @if (isPreview()) {
          <div class="min-w-0">
            <div class="flex items-center justify-between gap-2">
              <span class="text-sm font-medium text-ink">{{ t('coding.preview') }}</span>
              <span
                class="rounded-full bg-accent-soft px-2.5 py-1 text-[11px] font-semibold text-accent-dark"
              >
                {{ t('coding.sandboxed') }}
              </span>
            </div>
            <iframe
              #preview
              class="mt-1 h-80 w-full rounded-lg border border-line bg-white"
              sandbox="allow-scripts"
              referrerpolicy="no-referrer"
              [title]="t('coding.preview')"
            ></iframe>
          </div>
        } @else {
          <div class="min-w-0">
            <p class="rounded-xl border border-line bg-bg p-3 text-xs text-muted">
              {{ t('coding.compareHint') }}
            </p>

            <p class="mt-3 text-sm font-medium text-ink">{{ t('coding.expected') }}</p>
            <pre class="mt-1 max-h-32 overflow-auto whitespace-pre-wrap rounded-lg border border-line bg-bg p-3 text-xs text-ink">{{ exercise().expectedOutput }}</pre>

            <label for="attached-code-output" class="mt-3 block text-sm font-medium text-ink">
              {{ t('coding.yourOutput') }}
            </label>
            <textarea
              id="attached-code-output"
              rows="5"
              [value]="pastedOutput()"
              (input)="onOutputInput($event)"
              spellcheck="false"
              autocomplete="off"
              class="mt-1 w-full resize-y rounded-lg border border-line bg-bg p-3 font-mono text-xs leading-5 text-ink focus:border-primary focus:outline-none focus:ring-2 focus:ring-primary/30"
            ></textarea>

            @if (checkState() !== 'none') {
              <p
                class="mt-2 rounded-lg px-3 py-2 text-xs font-semibold"
                [class]="checkState() === 'match'
                  ? 'bg-primary-soft text-primary'
                  : 'bg-error-soft text-error'"
              >
                {{ checkState() === 'match' ? t('coding.match') : t('coding.mismatch') }}
              </p>
            }
          </div>
        }
      </div>

      <div class="mt-5 flex flex-wrap items-center justify-between gap-3 border-t border-line pt-4">
        <div class="flex flex-wrap items-center gap-3">
          <label class="flex cursor-pointer items-center gap-2 text-sm text-ink">
            <input
              type="checkbox"
              [checked]="completed()"
              (change)="onCompleted($event)"
              class="accent-[var(--color-primary)]"
            />
            <span>{{ t('coding.complete') }}</span>
          </label>
          <span class="text-[11px] text-muted">{{ savedLabel() }}</span>
        </div>
        <app-button
          type="button"
          [compact]="true"
          [loading]="saving()"
          [loadingLabel]="t('coding.saving')"
          (click)="saveCode()"
        >
          {{ t('coding.save') }}
        </app-button>
      </div>
    </section>
  `,
})
export class AttachedCodeRunner implements AfterViewInit {
  private readonly lang = inject(LangService);
  private readonly preview = viewChild<ElementRef<HTMLIFrameElement>>('preview');

  readonly exercise = input.required<CodingExercise>();
  readonly draft = input<CodingDraft | null>(null);
  readonly saving = input(false);
  readonly save = output<CodingSave>();

  protected readonly code = signal('');
  protected readonly pastedOutput = signal('');
  protected readonly checkState = signal<CheckState>('none');
  protected readonly completed = signal(false);
  protected readonly runs = signal(0);

  private loadedExerciseId = 0;

  protected readonly isPreview = computed(() => {
    const language = this.exercise().language;
    return language === 'HTML_CSS' || language === 'JAVASCRIPT';
  });

  protected readonly languageKey = computed(() => this.languageKeyFor(this.exercise().language));

  protected readonly runsLabel = computed(() =>
    this.t('coding.runs').replace('${count}', String(this.runs())),
  );

  protected readonly savedLabel = computed(() => {
    const saved = this.draft()?.lastSavedAt;
    if (!saved) {
      return this.t('coding.notSaved');
    }
    const when = new Date(saved).toLocaleString(
      this.lang.lang() === 'fr' ? 'fr-FR' : 'en-GB',
      { dateStyle: 'medium', timeStyle: 'short' },
    );
    return this.t('coding.lastSaved').replace('${when}', when);
  });

  constructor() {
    effect(() => {
      const exercise = this.exercise();
      const draft = this.draft();
      if (this.loadedExerciseId === exercise.id) {
        return;
      }
      this.loadedExerciseId = exercise.id;
      this.code.set(draft?.code ?? exercise.starterCode);
      this.completed.set(draft?.completed ?? false);
      this.pastedOutput.set('');
      this.checkState.set('none');
      this.runs.set(0);
      this.render();
    });
  }

  ngAfterViewInit(): void {
    this.render();
  }

  protected t(key: string): string {
    return this.lang.t(key);
  }

  protected onCodeInput(event: Event): void {
    this.code.set((event.target as HTMLTextAreaElement).value);
  }

  protected onOutputInput(event: Event): void {
    this.pastedOutput.set((event.target as HTMLTextAreaElement).value);
    this.checkState.set('none');
  }

  protected onCompleted(event: Event): void {
    this.completed.set((event.target as HTMLInputElement).checked);
  }

  protected run(): void {
    this.render();
    this.runs.update((count) => count + 1);
  }

  protected checkOutput(): void {
    const expected = this.normalize(this.exercise().expectedOutput ?? '');
    const actual = this.normalize(this.pastedOutput());
    this.checkState.set(expected === actual ? 'match' : 'mismatch');
  }

  protected reset(): void {
    this.code.set(this.exercise().starterCode);
    this.pastedOutput.set('');
    this.checkState.set('none');
    this.runs.set(0);
    this.render();
  }

  protected saveCode(): void {
    this.save.emit({ code: this.code(), completed: this.completed() });
  }

  private render(): void {
    const frame = this.preview()?.nativeElement;
    if (!frame || !this.isPreview()) {
      return;
    }
    const document = this.exercise().language === 'HTML_CSS'
      ? buildPreviewDocument(this.code(), '', '')
      : buildPreviewDocument('<main id="app"></main>', '', this.code());
    frame.setAttribute('srcdoc', document);
  }

  private normalize(value: string): string {
    return value
      .replace(/\r\n/g, '\n')
      .replace(/\r/g, '\n')
      .split('\n')
      .map((line) => line.trim())
      .filter((line) => line.length > 0)
      .join('\n');
  }

  private languageKeyFor(language: CodingLanguage): string {
    return `coding.language.${language}`;
  }
}
