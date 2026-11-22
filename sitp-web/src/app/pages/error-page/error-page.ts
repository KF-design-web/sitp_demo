import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { LucideAngularModule, Compass, ServerCrash, ShieldAlert } from 'lucide-angular';
import { LangService } from '../../core/lang.service';

@Component({
  selector: 'app-error-page',
  imports: [RouterLink, LucideAngularModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="mx-auto flex max-w-xl flex-col items-center px-8 py-20 text-center md:px-4">
      <span
        class="flex h-14 w-14 items-center justify-center rounded-full bg-primary-soft text-primary"
        aria-hidden="true"
      >
        <lucide-icon [img]="icon()" [size]="26" />
      </span>
      <p class="mt-6 text-sm font-semibold uppercase tracking-wide text-accent-dark">
        {{ t('errors.eyebrow') }}
      </p>
      <h1 class="mt-2 text-5xl font-bold text-ink">{{ code() }}</h1>
      <h2 class="mt-3 text-xl font-semibold text-ink">
        {{ t(key('titleKey', 'errors.500.title')) }}
      </h2>
      <p class="mt-2 text-sm text-muted">{{ t(key('textKey', 'errors.500.text')) }}</p>
      <div class="mt-7 flex flex-wrap justify-center gap-3">
        <a
          routerLink="/"
          class="rounded-lg bg-primary px-4 py-2 text-sm font-semibold text-white transition-colors hover:bg-primary-dark focus:outline-none focus:ring-2 focus:ring-primary"
        >
          {{ t('errors.home') }}
        </a>
        <a
          routerLink="/courses"
          class="rounded-lg border border-line bg-surface px-4 py-2 text-sm font-semibold text-ink transition-colors hover:border-primary hover:text-primary focus:outline-none focus:ring-2 focus:ring-primary"
        >
          {{ t('errors.browse') }}
        </a>
      </div>
    </section>
  `,
})
export class ErrorPage {
  private readonly route = inject(ActivatedRoute);
  private readonly lang = inject(LangService);

  protected readonly data = toSignal(this.route.data, {
    initialValue: this.route.snapshot.data,
  });

  protected t(key: string): string {
    return this.lang.t(key);
  }

  protected key(name: string, fallback: string): string {
    const value = this.data()[name];
    return typeof value === 'string' && value.length > 0 ? value : fallback;
  }

  protected readonly code = computed(() => this.key('code', '500'));

  protected readonly icon = computed(() => {
    switch (this.code()) {
      case '403':
        return ShieldAlert;
      case '404':
        return Compass;
      default:
        return ServerCrash;
    }
  });
}
