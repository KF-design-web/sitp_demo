import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';

@Component({
  selector: 'app-infinity-loader',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <span [class]="'inline-flex items-center gap-2 ' + toneClass()" role="status">
      <svg
        viewBox="0 0 24 24"
        [class]="sizeClasses()"
        fill="none"
        [attr.aria-label]="label() || null"
        [attr.aria-hidden]="label() ? null : true"
      >
        <path
          d="M12 12c-2-2.67-4-4-6-4a4 4 0 1 0 0 8c2 0 4-1.33 6-4Zm0 0c2-2.67 4-4 6-4a4 4 0 0 1 0 8c-2 0-4-1.33-6-4Z"
          pathLength="100"
          stroke="currentColor"
          [attr.stroke-width]="strokeWidth()"
          stroke-linecap="round"
          class="infinity-trace"
        />
      </svg>
      @if (label()) {
        <span class="text-sm text-muted">{{ label() }}</span>
      }
    </span>
  `,
  styles: `
    .infinity-trace {
      stroke-dasharray: 34 66;
      animation: infinity-trace 1.5s linear infinite;
    }

    @keyframes infinity-trace {
      from {
        stroke-dashoffset: 100;
      }
      to {
        stroke-dashoffset: 0;
      }
    }

    @media (prefers-reduced-motion: reduce) {
      .infinity-trace {
        animation: none;
        stroke-dasharray: none;
      }
    }
  `,
})
export class InfinityLoader {
  readonly label = input('');
  readonly size = input<'sm' | 'md'>('md');
  readonly tone = input<'primary' | 'current'>('primary');

  readonly sizeClasses = computed(() =>
    this.size() === 'sm' ? 'h-5 w-5' : 'h-8 w-8'
  );

  readonly toneClass = computed(() =>
    this.tone() === 'current' ? 'text-current' : 'text-primary'
  );

  readonly strokeWidth = computed(() => (this.size() === 'sm' ? 2.2 : 2));
}
