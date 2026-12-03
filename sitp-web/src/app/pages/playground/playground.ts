import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { LangService } from '../../core/lang.service';
import { CodeRunner } from '../../ide/code-runner';

@Component({
  selector: 'app-playground-page',
  imports: [CodeRunner],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="mx-auto max-w-6xl px-8 py-10 md:px-4">
      <p class="text-xs font-semibold uppercase tracking-wide text-accent-dark">
        {{ t('playground.eyebrow') }}
      </p>
      <h1 class="mt-2 text-[28px] font-bold text-ink">{{ t('playground.title') }}</h1>
      <p class="mt-2 max-w-2xl text-sm text-muted">{{ t('playground.text') }}</p>

      <div class="mt-6">
        <app-code-runner />
      </div>
    </section>
  `,
})
export class PlaygroundPage {
  private readonly lang = inject(LangService);

  protected t(key: string): string {
    return this.lang.t(key);
  }
}
