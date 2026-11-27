import { ChangeDetectionStrategy, Component, computed, effect, inject, input, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../auth/auth.service';
import { SessionService } from '../../core/session.service';
import { LangService } from '../../core/lang.service';
import { TextField } from '../../ui/text-field/text-field';
import { Button } from '../../ui/button/button';
import { ErrorSlip } from '../../ui/error-slip/error-slip';
import { CodeInput } from '../../ui/code-input/code-input';

@Component({
  selector: 'app-verify-email-page',
  imports: [ReactiveFormsModule, RouterLink, TextField, Button, ErrorSlip, CodeInput],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div>
      <h2 class="text-xl font-bold text-ink">{{ t('verify.heading') }}</h2>

      <div class="mt-4">
        <app-error-slip [message]="errorMessage()" />
      </div>

      @if (verified()) {
        <p class="mt-4 text-sm font-medium text-success">{{ t('verify.success-in') }}</p>
        <div class="mt-4">
          <a
            routerLink="/login"
            class="font-medium text-primary underline-offset-2 hover:underline focus:outline-none focus:ring-2 focus:ring-primary"
          >{{ t('login.submit') }}</a>
        </div>
      } @else {
        <form [formGroup]="form" (ngSubmit)="onSubmit()" class="mt-6 flex flex-col gap-4">
          @if (!username()) {
            <app-text-field
              formControlName="username"
              type="text"
              [label]="t('login.username')"
              [error]="usernameError()"
            />
          }
          <app-code-input
            formControlName="code"
            [label]="t('verify.code')"
            [hint]="t('verify.code-hint')"
            [error]="codeError()"
          />
          <div class="flex items-center gap-3">
            <app-button type="submit" [loading]="submitting()" [loadingLabel]="t('verify.loading')">
              {{ t('verify.submit') }}
            </app-button>
          </div>
        </form>

        <div class="mt-6 border-t border-line pt-4">
          <button
            type="button"
            [disabled]="resending()"
            (click)="onResend()"
            class="text-sm font-medium text-primary underline-offset-2 hover:underline focus:outline-none focus:ring-2 focus:ring-primary disabled:opacity-60"
          >
            {{ resending() ? t('verify.resend-loading') : t('verify.resend') }}
          </button>
          @if (resendMessage()) {
            <p class="mt-2 text-sm text-muted">{{ resendMessage() }}</p>
          }
        </div>
      }
    </div>
  `,
})
export class VerifyEmailPage {
  private fb = inject(NonNullableFormBuilder);
  private authService = inject(AuthService);
  private session = inject(SessionService);
  private router = inject(Router);
  private langService = inject(LangService);

  username = input<string>('');

  readonly submitting = signal(false);
  readonly verified = signal(false);
  readonly errorMessage = signal('');
  readonly resending = signal(false);
  readonly resendMessage = signal('');

  readonly form = this.fb.group({
    username: [this.username(), [Validators.required]],
    code: ['', [Validators.required, Validators.pattern('^\\d{6}$')]],
  });

  private readonly formValues = toSignal(this.form.valueChanges, { initialValue: undefined });

  readonly usernameError = computed(() => this.fieldError('username', this.t('error.required')));
  readonly codeError = computed(() => this.fieldError('code', this.t('verify.code-hint')));

  constructor() {
    effect(() => {
      const u = this.username();
      if (u) {
        this.form.controls.username.setValue(u);
      }
    });
  }

  private fieldError(name: 'username' | 'code', message: string): string {
    this.formValues();
    const c = this.form.controls[name];
    return c.invalid ? message : '';
  }

  t(key: string): string {
    return this.langService.t(key);
  }

  tApiError(msg?: string): string {
    return this.langService.tApiError(msg);
  }

  onResend(): void {
    const username = this.form.controls.username.getRawValue().trim().toLowerCase();
    if (!username) {
      this.form.controls.username.markAsTouched();
      this.resendMessage.set(this.t('error.required'));
      return;
    }
    this.resending.set(true);
    this.resendMessage.set('');
    this.authService.resendVerification(username).subscribe({
      next: () => {
        this.resending.set(false);
        this.resendMessage.set(this.t('verify.resend-sent'));
      },
      error: (err: { status?: number; error?: { message?: string } }) => {
        this.resending.set(false);
        if (err?.status === 429) {
          this.resendMessage.set(this.t('verify.resend-wait'));
        } else if (err?.status === 404) {
          this.resendMessage.set(this.t('verify.resend-none'));
        } else if (err?.status === 0) {
          this.resendMessage.set(this.t('error.unreachable'));
        } else {
          this.resendMessage.set(this.tApiError(err.error?.message));
        }
      },
    });
  }

  onSubmit(): void {
    this.errorMessage.set('');
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      if (this.form.controls.username.invalid) {
        this.errorMessage.set(this.t('error.required'));
      } else if (this.form.controls.code.invalid) {
        this.errorMessage.set(this.t('verify.code-hint'));
      }
      return;
    }
    this.submitting.set(true);
    const { username, code } = this.form.getRawValue();
    this.authService.verifyEmail(username.trim().toLowerCase(), code).subscribe({
      next: () => {
        this.submitting.set(false);
        this.verified.set(true);
        sessionStorage.removeItem('sitp.guide.dismissed');
        void this.session.restore().then((state) => {
          if (state === 'authenticated') {
            const role = this.session.user()?.role;
            const target =
              role === 'BOSS' || role === 'ADMIN_ASSISTANT'
                ? '/admin'
                : role === 'TRAINER'
                  ? '/trainer'
                  : '/my-learning';
            void this.router.navigateByUrl(target);
          }
        });
      },
      error: (err: { status?: number; error?: { message?: string } }) => {
        this.submitting.set(false);
        if (err?.status === 400) {
          this.errorMessage.set(this.t('error.400-code'));
        } else if (err?.status === 0) {
          this.errorMessage.set(this.t('error.unreachable'));
        } else {
          this.errorMessage.set(this.tApiError(err.error?.message));
        }
      },
    });
  }
}
