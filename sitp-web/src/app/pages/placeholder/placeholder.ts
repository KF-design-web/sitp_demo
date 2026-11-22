import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute } from '@angular/router';
import { LangService } from '../../core/lang.service';
import { EmptyState } from '../../ui/empty-state/empty-state';

@Component({
  selector: 'app-placeholder-page',
  imports: [EmptyState],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="mx-auto max-w-4xl px-8 py-10 md:px-4">
      <p class="text-xs font-semibold uppercase tracking-wide text-accent-dark">
        {{ t('placeholder.eyebrow') }}
      </p>
      <h1 class="mt-2 text-[28px] font-bold text-ink">
        {{ t(key('titleKey', 'placeholder.title')) }}
      </h1>
      <p class="mt-2 max-w-2xl text-sm text-muted">
        {{ t(key('textKey', 'placeholder.text')) }}
      </p>

      @if (paramValue()) {
        <p class="mt-4 text-sm text-muted">
          {{ t(key('paramLabelKey', 'placeholder.detail')) }}:
          <span class="rounded bg-surface px-1.5 py-0.5 font-mono text-ink">{{ paramValue() }}</span>
        </p>
      }

      @if (queryValue()) {
        <p class="mt-4 text-sm text-muted">
          {{ t('search.for') }}
          <span class="font-medium text-ink">“{{ queryValue() }}”</span>
        </p>
      }

      <div class="mt-8">
        <app-empty-state
          [title]="t('placeholder.emptyTitle')"
          [text]="t('placeholder.emptyText')"
          [ctaLabel]="t(key('ctaKey', 'placeholder.cta'))"
          [ctaLink]="key('ctaLink', '/courses')"
        />
      </div>
    </section>
  `,
})
export class PlaceholderPage {
  private readonly route = inject(ActivatedRoute);
  private readonly lang = inject(LangService);

  protected readonly data = toSignal(this.route.data, {
    initialValue: this.route.snapshot.data,
  });
  protected readonly params = toSignal(this.route.paramMap, {
    initialValue: this.route.snapshot.paramMap,
  });
  protected readonly query = toSignal(this.route.queryParamMap, {
    initialValue: this.route.snapshot.queryParamMap,
  });

  protected t(key: string): string {
    return this.lang.t(key);
  }

  protected key(name: string, fallback: string): string {
    const value = this.data()[name];
    return typeof value === 'string' && value.length > 0 ? value : fallback;
  }

  protected readonly paramValue = computed(() => {
    const name = this.data()['paramName'];
    return typeof name === 'string' ? this.params().get(name) : null;
  });

  protected readonly queryValue = computed(() => this.query().get('q'));
}
