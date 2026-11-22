import { ChangeDetectionStrategy, Component, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { LucideAngularModule, Info } from 'lucide-angular';

@Component({
  selector: 'app-empty-state',
  imports: [RouterLink, LucideAngularModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div
      class="rounded-xl border border-dashed border-line bg-surface p-8 text-center"
    >
      <span
        class="mx-auto flex h-11 w-11 items-center justify-center rounded-full bg-primary-soft text-primary"
        aria-hidden="true"
      >
        <lucide-icon [img]="Info" [size]="20" />
      </span>
      <h2 class="mt-4 text-base font-semibold text-ink">{{ title() }}</h2>
      @if (text()) {
        <p class="mx-auto mt-1 max-w-xl text-sm text-muted">{{ text() }}</p>
      }
      @if (ctaLink() && ctaLabel()) {
        <a
          [routerLink]="ctaLink()"
          class="mt-5 inline-flex items-center justify-center rounded-lg bg-primary px-4 py-2 text-sm font-semibold text-white transition-colors hover:bg-primary-dark focus:outline-none focus:ring-2 focus:ring-primary"
        >
          {{ ctaLabel() }}
        </a>
      }
    </div>
  `,
})
export class EmptyState {
  readonly title = input.required<string>();
  readonly text = input<string>('');
  readonly ctaLabel = input<string>('');
  readonly ctaLink = input<string>('');

  protected readonly Info = Info;
}
