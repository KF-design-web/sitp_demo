import { ChangeDetectionStrategy, Component, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { BRAND } from '../../core/brand';

@Component({
  selector: 'app-logo',
  imports: [RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <a
      routerLink="/"
      class="inline-flex shrink-0 items-center rounded focus:outline-none focus:ring-2 focus:ring-primary"
      [attr.aria-label]="brand.fullName"
      [title]="brand.fullName"
    >
      <span class="flex h-10 w-40 items-center">
        @if (!failed()) {
          <img
            [src]="brand.logoPath"
            [alt]="brand.fullName"
            class="max-h-10 w-auto max-w-full object-contain"
            (error)="failed.set(true)"
          />
        } @else {
          <span class="text-xl font-bold text-ink">{{ brand.shortName }}</span>
        }
      </span>
    </a>
  `,
})
export class Logo {
  protected readonly brand = BRAND;
  protected readonly failed = signal(false);
}
