import {
  ChangeDetectionStrategy,
  Component,
  computed,
  input,
  booleanAttribute,
} from '@angular/core';
import { InfinityLoader } from '../infinity-loader/infinity-loader';

@Component({
  selector: 'app-button',
  imports: [InfinityLoader],
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    '[style.display]': 'compact() ? "inline-flex" : "block"',
    '[style.width]': 'compact() ? null : "100%"',
  },
  template: `
    <button
      [type]="type()"
      [disabled]="loading() || disabled()"
      [attr.aria-busy]="loading() ? true : null"
      [class]="baseClasses + ' ' + sizeClasses() + ' ' + variantClasses()"
    >
      @if (loading()) {
        <app-infinity-loader size="sm" tone="current" />
        @if (loadingLabel()) {
          <span class="leading-none">{{ loadingLabel() }}</span>
        }
      } @else {
        <ng-content />
      }
    </button>
  `,
})
export class Button {
  protected readonly baseClasses =
    'inline-flex items-center justify-center gap-2 whitespace-nowrap ' +
    'focus:outline-none focus:ring-2 focus:ring-primary ' +
    'disabled:cursor-not-allowed disabled:opacity-50 ' +
    'transition-[background-color,box-shadow,transform] duration-150';

  type = input<'button' | 'submit'>('button');
  variant = input<'primary' | 'secondary'>('primary');
  loading = input(false);
  loadingLabel = input('');

  readonly variantClasses = computed(() =>
    this.variant() === 'primary'
      ? 'border border-transparent bg-primary text-white shadow-button hover:bg-primary-dark hover:shadow-button-hover hover:-translate-y-px'
      : 'border border-line bg-surface text-ink hover:bg-bg'
  );

  readonly compact = input(false, { transform: booleanAttribute });
  readonly disabled = input(false, { transform: booleanAttribute });

  readonly sizeClasses = computed(() =>
    this.compact()
      ? 'w-auto rounded-full px-4 py-2 text-sm'
      : 'w-full rounded-xl px-6 py-3 text-base'
  );
}
