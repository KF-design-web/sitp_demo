import {
  AfterViewInit,
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  computed,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { LangService } from '../core/lang.service';

export type EditorTab = 'html' | 'css' | 'js';

export const STARTER_HTML = `<main class="card">
  <h1>Hello from SITP</h1>
  <p>Edit the HTML, CSS and JavaScript, then press <strong>Run</strong>.</p>
  <button id="greet" type="button">Greet</button>
  <p id="message" class="message" aria-live="polite"></p>
</main>`;

export const STARTER_CSS = `:root {
  color-scheme: light;
}

body {
  margin: 0;
  min-height: 100vh;
  display: grid;
  place-items: center;
  font-family: system-ui, sans-serif;
  background: #f6f1e8;
  color: #2a2118;
}

.card {
  width: min(28rem, calc(100% - 2rem));
  padding: 2rem;
  border: 1px solid #d8c7ad;
  border-radius: 1rem;
  background: #fffaf2;
  box-shadow: 0 1rem 2rem rgb(42 33 24 / 12%);
}

h1 {
  margin: 0 0 0.5rem;
  font-size: 1.5rem;
}

button {
  padding: 0.6rem 1rem;
  border: 0;
  border-radius: 999px;
  background: #7c0594;
  color: white;
  font: inherit;
  cursor: pointer;
}

button:hover {
  background: #620475;
}

.message {
  min-height: 1.5rem;
  margin-bottom: 0;
  color: #7c0594;
  font-weight: 600;
}`;

export const STARTER_JS = `const button = document.getElementById('greet');
const message = document.getElementById('message');

button?.addEventListener('click', () => {
  if (message) {
    message.textContent = 'You just ran your first SITP playground script.';
  }
});`;

export function buildPreviewDocument(html: string, css: string, js: string): string {
  const safeCss = css.replace(/<\/style/gi, '<\\/style');
  const safeJs = js.replace(/<\/script/gi, '<\\/script');

  return `<!doctype html>
<html lang="en">
<head>
  <meta charset="utf-8">
  <meta http-equiv="Content-Security-Policy" content="default-src 'none'; style-src 'unsafe-inline'; script-src 'unsafe-inline'; img-src data: blob:; font-src data:; base-uri 'none'; form-action 'none'; connect-src 'none';">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <style>${safeCss}</style>
</head>
<body>${html}<script>${safeJs}</script></body>
</html>`;
}

@Component({
  selector: 'app-code-runner',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="grid gap-5 lg:grid-cols-2">
      <section
        class="rounded-xl border border-line bg-surface p-4"
        aria-labelledby="code-editor-title"
      >
        <div class="flex flex-wrap items-center justify-between gap-3">
          <div>
            <h2 id="code-editor-title" class="text-sm font-semibold text-ink">
              {{ t('playground.editor') }}
            </h2>
            <p class="mt-1 text-xs text-muted">{{ t('playground.hint') }}</p>
          </div>
          <div class="flex items-center gap-2">
            <button
              type="button"
              class="rounded-full border border-line bg-surface px-3 py-1.5 text-xs font-semibold text-muted transition-colors hover:bg-bg hover:text-ink focus:outline-none focus:ring-2 focus:ring-primary"
              (click)="reset()"
            >
              {{ t('playground.reset') }}
            </button>
            <button
              type="button"
              class="rounded-full bg-primary px-4 py-1.5 text-xs font-semibold text-white transition-colors hover:bg-primary-dark focus:outline-none focus:ring-2 focus:ring-primary"
              (click)="run()"
            >
              {{ t('playground.run') }}
            </button>
          </div>
        </div>

        <div
          class="mt-4 flex items-center gap-1"
          role="tablist"
          [attr.aria-label]="t('playground.editor')"
        >
          @for (tab of tabs; track tab.id) {
            <button
              type="button"
              role="tab"
              [id]="'code-tab-' + tab.id"
              [attr.aria-selected]="activeTab() === tab.id"
              aria-controls="code-editor"
              [class]="tabClass(tab.id)"
              (click)="activeTab.set(tab.id)"
            >
              {{ t(tab.labelKey) }}
            </button>
          }
        </div>

        <label class="sr-only" for="code-editor">{{ t('playground.editorLabel') }}</label>
        <textarea
          id="code-editor"
          [value]="activeCode()"
          (input)="onCodeInput($event)"
          spellcheck="false"
          autocomplete="off"
          autocapitalize="off"
          wrap="off"
          class="mt-3 min-h-96 w-full resize-y rounded-lg border border-line bg-bg p-3 font-mono text-xs leading-5 text-ink focus:border-primary focus:outline-none focus:ring-2 focus:ring-primary/30"
        ></textarea>

        <div class="mt-3 flex items-center justify-between gap-3 text-xs text-muted">
          <span>{{ t('playground.mode') }}: {{ t(activeTabLabelKey()) }}</span>
          <span>{{ runsLabel() }}</span>
        </div>
      </section>

      <section
        class="rounded-xl border border-line bg-surface p-4"
        aria-labelledby="code-preview-title"
      >
        <div class="flex items-center justify-between gap-3">
          <h2 id="code-preview-title" class="text-sm font-semibold text-ink">
            {{ t('playground.preview') }}
          </h2>
          <span
            class="rounded-full bg-accent-soft px-2.5 py-1 text-[11px] font-semibold text-accent-dark"
          >
            {{ t('playground.sandboxed') }}
          </span>
        </div>
        <p class="mt-1 text-xs text-muted">{{ t('playground.previewHint') }}</p>
        <iframe
          #preview
          class="mt-3 h-96 w-full rounded-lg border border-line bg-white"
          sandbox="allow-scripts"
          referrerpolicy="no-referrer"
          [title]="t('playground.preview')"
        ></iframe>
      </section>
    </div>
  `,
})
export class CodeRunner implements AfterViewInit {
  private readonly lang = inject(LangService);
  private readonly preview = viewChild.required<ElementRef<HTMLIFrameElement>>('preview');

  protected readonly tabs: { id: EditorTab; labelKey: string }[] = [
    { id: 'html', labelKey: 'playground.html' },
    { id: 'css', labelKey: 'playground.css' },
    { id: 'js', labelKey: 'playground.js' },
  ];

  protected readonly activeTab = signal<EditorTab>('html');
  protected readonly html = signal(STARTER_HTML);
  protected readonly css = signal(STARTER_CSS);
  protected readonly js = signal(STARTER_JS);
  protected readonly runCount = signal(0);

  protected readonly activeCode = computed(() => {
    switch (this.activeTab()) {
      case 'css':
        return this.css();
      case 'js':
        return this.js();
      default:
        return this.html();
    }
  });

  protected readonly activeTabLabelKey = computed(() => {
    switch (this.activeTab()) {
      case 'css':
        return 'playground.css';
      case 'js':
        return 'playground.js';
      default:
        return 'playground.html';
    }
  });

  protected readonly runsLabel = computed(() =>
    this.t('playground.runs').replace('${count}', String(this.runCount())),
  );

  ngAfterViewInit(): void {
    this.render();
  }

  protected t(key: string): string {
    return this.lang.t(key);
  }

  protected tabClass(id: EditorTab): string {
    const base =
      'rounded-full px-3 py-1.5 text-xs font-semibold transition-colors focus:outline-none focus:ring-2 focus:ring-primary';
    return id === this.activeTab()
      ? `${base} bg-primary-soft text-primary`
      : `${base} text-muted hover:bg-bg hover:text-ink`;
  }

  protected onCodeInput(event: Event): void {
    const value = (event.target as HTMLTextAreaElement).value;
    switch (this.activeTab()) {
      case 'css':
        this.css.set(value);
        break;
      case 'js':
        this.js.set(value);
        break;
      default:
        this.html.set(value);
    }
  }

  protected run(): void {
    this.render();
    this.runCount.update((count) => count + 1);
  }

  protected reset(): void {
    this.html.set(STARTER_HTML);
    this.css.set(STARTER_CSS);
    this.js.set(STARTER_JS);
    this.activeTab.set('html');
    this.render();
  }

  private render(): void {
    const frame = this.preview().nativeElement;
    frame.setAttribute('srcdoc', buildPreviewDocument(this.html(), this.css(), this.js()));
  }
}
