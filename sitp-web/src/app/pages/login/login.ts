import { ChangeDetectionStrategy, Component, computed, inject, signal, viewChild } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink, ActivatedRoute } from '@angular/router';
import { AuthService } from '../../auth/auth.service';
import { SessionService } from '../../core/session.service';
import { LangService } from '../../core/lang.service';
import { TextField } from '../../ui/text-field/text-field';
import { Button } from '../../ui/button/button';
import { ErrorSlip } from '../../ui/error-slip/error-slip';
import { CaptchaField } from '../../ui/captcha-field/captcha-field';

@Component({
  selector: 'app-login-page',
  imports: [ReactiveFormsModule, RouterLink, TextField, Button, ErrorSlip, CaptchaField],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="mx-auto mt-8 max-w-md rounded-xl border border-line bg-surface p-8 shadow-card">
      <h1 class="text-[28px] font-bold text-ink">{{ t('login.heading') }}</h1>

      <div class="mt-6">
        <app-error-slip [message]="errorMessage()" />
      </div>

      @if (verifiedNow()) {
        <p class="mt-4 text-sm font-medium text-success">{{ t('verify.success-then-login') }}</p>
      }

      @if (passwordChangedNow()) {
        <p class="mt-4 text-sm font-medium text-success">{{ t('login.passwordChanged') }}</p>
      }

      @if (walkedFromDetail()) {
        <p class="mt-4 text-sm font-medium text-primary">{{ t('detail.login-notice') }}</p>
      }

      <form [formGroup]="form" (ngSubmit)="onSubmit()" class="mt-6 flex flex-col gap-4">
        <app-text-field
          formControlName="email"
          type="email"
          [label]="t('login.email')"
          [hint]="t('login.email-hint')"
          [error]="emailError()"
        />
        <app-text-field
          formControlName="password"
          type="password"
          [label]="t('register.password')"
        />
        <app-captcha-field [invalid]="captchaInvalid()" (resolved)="onCaptcha($event)" />
        <div>
          <app-button type="submit" compact [loading]="submitting()" [loadingLabel]="t('login.loading')">
            {{ t('login.submit') }}
          </app-button>
        </div>
      </form>

      <p class="mt-4 text-sm">
        <a
          routerLink="/forgot-password"
          class="font-medium text-primary underline-offset-2 hover:underline focus:outline-none focus:ring-2 focus:ring-primary"
        >{{ t('login.forgot-password') }}</a>
      </p>

      <p class="mt-6 text-sm text-muted">
        {{ t('login.no-account-yet') }}
        <a routerLink="/register" class="font-medium text-primary hover:underline">
          {{ t('login.create-one') }}
        </a>
      </p>
    </div>
  `,
})
export class LoginPage {
  private captchaField = viewChild.required(CaptchaField);
  private fb = inject(NonNullableFormBuilder);
  private authService = inject(AuthService);
  private session = inject(SessionService);
  private langService = inject(LangService);
  private router = inject(Router);
  private route = inject(ActivatedRoute);

  readonly submitting = signal(false);
  readonly errorMessage = signal('');
  readonly captchaInvalid = signal(false);
  readonly verifiedNow = signal(false);
  readonly passwordChangedNow = signal(false);
  readonly walkedFromDetail = signal(false);

  captchaToken = '';

  constructor() {
    this.route.queryParamMap.subscribe((q) => {
      if (q.get('verified')) {
        this.verifiedNow.set(true);
      }
      if (q.get('passwordChanged')) {
        this.passwordChangedNow.set(true);
      }
      if (q.get('from') === 'detail') {
        this.walkedFromDetail.set(true);
      }
    });
  }

  readonly form = this.fb.group({
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required]],
  });

  private readonly formValues = toSignal(this.form.valueChanges, { initialValue: undefined });

  readonly emailError = computed(() => {
    this.formValues();
    const ctrl = this.form.controls.email;
    if (ctrl.hasError('required')) return this.t('error.required');
    if (ctrl.hasError('email')) return this.t('error.email-invalid');
    return '';
  });

  t(key: string): string {
    return this.langService.t(key);
  }

  tApiError(msg?: string): string {
    return this.langService.tApiError(msg);
  }

  onCaptcha(token: string): void {
    this.captchaToken = token;
  }

  onSubmit(): void {
    this.errorMessage.set('');
    this.captchaInvalid.set(false);

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    if (!this.captchaToken) {
      this.captchaInvalid.set(true);
      return;
    }
    this.submitting.set(true);
    const { email, password } = this.form.getRawValue();

    this.authService.login({
      email: email.trim().toLowerCase(),
      password,
      captchaToken: this.captchaToken,
    }).subscribe({
      next: (res) => {
        this.session.setUser(res.user);
        sessionStorage.removeItem('sitp.guide.dismissed');
        const returnUrl = this.route.snapshot.queryParamMap.get('returnUrl');
        const safeReturn = returnUrl && returnUrl.startsWith('/') ? returnUrl : null;
        const landing =
          res.user.role === 'TRAINER'
            ? '/trainer'
            : res.user.role === 'BOSS' || res.user.role === 'ADMIN_ASSISTANT'
              ? '/admin'
              : '/my-learning';
        void this.router.navigateByUrl(safeReturn ?? landing);
      },
      error: (err: { status?: number; error?: { message?: string } }) => {
        this.submitting.set(false);
        if (err?.status === 401) {
          this.errorMessage.set(this.t('error.401-login'));
          this.captchaField().refresh();
        } else if (err?.status === 403) {
          this.errorMessage.set(this.t('login.disabled-account'));
        } else if (err?.status === 400) {
          const msg = err.error?.message ?? '';
          if (msg.includes('Captcha')) {
            this.captchaInvalid.set(true);
            this.captchaField().refresh();
          } else {
            this.errorMessage.set(msg ? this.tApiError(msg) : this.t('error.fallback'));
          }
        } else if (err?.status === 0) {
          this.errorMessage.set(this.t('error.unreachable'));
        } else {
          this.errorMessage.set(this.t('error.fallback'));
        }
      },
    });
  }
}
