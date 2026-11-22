import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { LucideAngularModule, CircleAlert, CircleCheck, Info, X } from 'lucide-angular';
import { ToastService } from '../../core/toast.service';

@Component({
  selector: 'app-toast-host',
  imports: [LucideAngularModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div
      class="pointer-events-none fixed inset-x-0 bottom-0 z-50 flex flex-col items-center gap-2 px-4 pb-4 sm:items-end"
      aria-live="polite"
      aria-atomic="false"
    >
      @for (toast of toasts.messages(); track toast.id) {
        <div
          class="pointer-events-auto flex w-full max-w-sm items-start gap-3 rounded-xl border bg-surface p-4 shadow-card"
          [class]="
            toast.kind === 'error'
              ? 'border-error/30'
              : toast.kind === 'success'
                ? 'border-success/30'
                : 'border-line'
          "
          role="status"
        >
          <span
            class="mt-0.5 shrink-0"
            [class]="
              toast.kind === 'error'
                ? 'text-error'
                : toast.kind === 'success'
                  ? 'text-success'
                  : 'text-primary'
            "
            aria-hidden="true"
          >
            <lucide-icon
              [img]="
                toast.kind === 'error'
                  ? CircleAlert
                  : toast.kind === 'success'
                    ? CircleCheck
                    : Info
              "
              [size]="18"
            />
          </span>
          <p class="min-w-0 flex-1 text-sm text-ink">{{ toast.message }}</p>
          <button
            type="button"
            class="rounded p-1 text-muted transition-colors hover:text-ink focus:outline-none focus:ring-2 focus:ring-primary"
            (click)="toasts.dismiss(toast.id)"
            aria-label="Dismiss notification"
          >
            <lucide-icon [img]="X" [size]="16" />
          </button>
        </div>
      }
    </div>
  `,
})
export class ToastHost {
  protected readonly toasts = inject(ToastService);

  protected readonly CircleAlert = CircleAlert;
  protected readonly CircleCheck = CircleCheck;
  protected readonly Info = Info;
  protected readonly X = X;
}
