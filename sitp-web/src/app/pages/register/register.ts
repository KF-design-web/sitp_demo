import { ChangeDetectionStrategy, Component, computed, inject, signal, viewChild } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../auth/auth.service';
import { LangService } from '../../core/lang.service';
import { ToastService } from '../../core/toast.service';
import { COUNTRIES } from '../../auth/countries';
import { TextField } from '../../ui/text-field/text-field';
import { SelectField } from '../../ui/select-field/select-field';
import { Button } from '../../ui/button/button';
import { ErrorSlip } from '../../ui/error-slip/error-slip';
import { CaptchaField } from '../../ui/captcha-field/captcha-field';
import { VerifyEmailPage } from '../verify-email/verify-email';

const IDENTITY_FIELDS = ['firstName', 'lastName', 'email', 'username'] as const;

@Component({
  selector: 'app-register-page',
  imports: [
    ReactiveFormsModule,
    RouterLink,
    TextField,
    SelectField,
    Button,
    ErrorSlip,
    CaptchaField,
    VerifyEmailPage,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="mx-auto mt-8 max-w-3xl rounded-xl border border-line bg-surface p-8 shadow-card">
      <h1 class="text-[28px] font-bold text-ink">{{ t('register.heading') }}</h1>

      <ol class="mt-6 grid grid-cols-4 gap-2" aria-label="Registration steps">
        @for (stepItem of steps; track stepItem.number) {
          <li class="min-w-0">
            <div class="flex items-center gap-2">
              <span
                class="flex h-7 w-7 shrink-0 items-center justify-center rounded-full text-xs font-bold"
                [class]="stepClass(stepItem.number)"
                [attr.aria-current]="step() === stepItem.number ? 'step' : null"
              >
                @if (step() > stepItem.number) {
                  <span aria-hidden="true">✓</span>
                } @else {
                  {{ stepItem.number }}
                }
              </span>
              <span
                class="hidden truncate text-xs font-medium sm:block"
                [class]="step() === stepItem.number ? 'text-ink' : 'text-muted'"
              >
                {{ t(stepItem.labelKey) }}
              </span>
            </div>
            <div
              class="mt-2 h-1 rounded-full"
              [class]="step() >= stepItem.number ? 'bg-primary' : 'bg-line'"
            ></div>
          </li>
        }
      </ol>

      @if (step() < 4) {
        <form [formGroup]="form" (ngSubmit)="onSubmit()" class="mt-8">
          <div class="mt-4">
            <app-error-slip [message]="errorMessage()" />
          </div>

          @if (step() === 1) {
            <h2 class="text-lg font-semibold text-ink">{{ t('register.step.identity') }}</h2>
            <p class="mt-1 text-sm text-muted">{{ t('register.step.identity-hint') }}</p>

            <div class="mt-5 grid grid-cols-1 gap-4 md:grid-cols-2">
              <app-text-field
                formControlName="firstName"
                [label]="t('register.firstName')"
                [error]="firstNameError()"
              />
              <app-text-field
                formControlName="lastName"
                [label]="t('register.lastName')"
                [error]="lastNameError()"
              />
              <app-text-field
                formControlName="email"
                type="email"
                [label]="t('register.email')"
                [hint]="t('register.email-hint')"
                [error]="emailError()"
              />
              <app-text-field
                formControlName="username"
                type="text"
                [label]="t('register.username')"
                [hint]="t('register.username-hint')"
                [error]="usernameError()"
              />
            </div>

            <details class="mt-5 rounded-xl border border-line p-4">
              <summary class="cursor-pointer text-sm font-semibold text-ink">
                {{ t('register.optional') }}
              </summary>
              <p class="mt-1 text-xs text-muted">{{ t('register.optional-hint') }}</p>
              <div class="mt-4 grid grid-cols-1 gap-4 md:grid-cols-2">
                <app-text-field
                  formControlName="phoneNumber"
                  type="text"
                  [label]="t('register.phoneNumber')"
                />
                <app-select-field
                  formControlName="country"
                  [label]="t('register.country')"
                  [options]="countryOptions"
                  [placeholder]="t('register.country-placeholder')"
                />
                <app-select-field
                  formControlName="gender"
                  [label]="t('register.gender')"
                  [options]="genderOptions"
                  [placeholder]="t('register.gender-placeholder')"
                />
                <app-text-field
                  formControlName="birthdate"
                  type="date"
                  [label]="t('register.birthdate')"
                />
                <app-text-field formControlName="address" type="text" [label]="t('register.address')" />
              </div>
            </details>
          }

          @if (step() === 2) {
            <h2 class="text-lg font-semibold text-ink">{{ t('register.step.password') }}</h2>
            <p class="mt-1 text-sm text-muted">{{ t('register.step.password-hint') }}</p>

            <div class="mt-5 grid max-w-md grid-cols-1 gap-4">
              <app-text-field
                formControlName="password"
                type="password"
                [label]="t('register.password')"
                [error]="passwordError()"
              />
              <app-text-field
                formControlName="passwordConfirm"
                type="password"
                [label]="t('register.password-confirm')"
                [error]="confirmError()"
              />
            </div>

            <ul class="mt-4 space-y-2 text-sm">
              <li class="flex items-center gap-2" [class]="passwordLongEnough() ? 'text-success' : 'text-muted'">
                <span
                  class="flex h-4 w-4 shrink-0 items-center justify-center rounded-full"
                  [class]="passwordLongEnough() ? 'bg-success text-white' : 'border border-line'"
                >
                  @if (passwordLongEnough()) {
                    <span class="text-[9px] font-bold leading-none" aria-hidden="true">✓</span>
                  }
                </span>
                {{ t('register.rule-length') }}
              </li>
              <li class="flex items-center gap-2" [class]="passwordsMatch() ? 'text-success' : 'text-muted'">
                <span
                  class="flex h-4 w-4 shrink-0 items-center justify-center rounded-full"
                  [class]="passwordsMatch() ? 'bg-success text-white' : 'border border-line'"
                >
                  @if (passwordsMatch()) {
                    <span class="text-[9px] font-bold leading-none" aria-hidden="true">✓</span>
                  }
                </span>
                {{ t('register.rule-match') }}
              </li>
            </ul>
          }

          @if (step() === 3) {
            <h2 class="text-lg font-semibold text-ink">{{ t('register.step.robot') }}</h2>
            <p class="mt-1 text-sm text-muted">{{ t('register.step.robot-hint') }}</p>

            <div class="mt-5 rounded-xl border border-line bg-bg p-4 text-sm">
              <div class="flex justify-between gap-3 py-1">
                <span class="text-muted">{{ t('register.review-name') }}</span>
                <span class="font-medium text-ink">{{ fullName() }}</span>
              </div>
              <div class="flex justify-between gap-3 py-1">
                <span class="text-muted">{{ t('register.email') }}</span>
                <span class="truncate font-medium text-ink">{{ form.controls.email.value }}</span>
              </div>
              <div class="flex justify-between gap-3 py-1">
                <span class="text-muted">{{ t('register.username') }}</span>
                <span class="truncate font-medium text-ink">{{ form.controls.username.value }}</span>
              </div>
            </div>

            <div class="mt-5">
              <app-captcha-field [invalid]="captchaInvalid()" (resolved)="onCaptcha($event)" />
            </div>
          }

          <div class="mt-8 flex flex-wrap items-center justify-between gap-3 border-t border-line pt-5">
            <div class="shrink-0">
              @if (step() > 1) {
                <app-button type="button" variant="secondary" compact (click)="back()">
                  {{ t('register.back') }}
                </app-button>
              }
            </div>
            <div class="ml-auto shrink-0">
              @if (step() < 3) {
                <app-button type="button" compact (click)="next()">
                  {{ t('register.next') }}
                </app-button>
              } @else {
                <app-button type="submit" [loading]="submitting()" [loadingLabel]="t('register.loading')">
                  {{ t('register.submit') }}
                </app-button>
              }
            </div>
          </div>
        </form>

        <p class="mt-6 text-sm text-muted">
          {{ t('register.have-account') }}
          <a routerLink="/login" class="font-medium text-primary hover:underline">
            {{ t('register.sign-in-link') }}
          </a>
        </p>
      } @else {
        @if (!mailSent()) {
          <p class="mt-6 rounded-lg border border-line bg-bg p-4 text-sm text-ink">
            {{ t('verify.mail-failed') }}
          </p>
        }
        <div class="mt-6 rounded-xl border border-line bg-bg p-4">
          <p class="text-sm text-muted">{{ t('register.check-email-text') }}</p>
          <p class="mt-1 truncate text-sm font-semibold text-ink">{{ form.controls.email.value }}</p>
        </div>
        <app-verify-email-page [username]="submittedUsername()" class="mt-6 block" />
      }
    </div>
  `,
})
export class RegisterPage {
  private captchaField = viewChild(CaptchaField);

  private fb = inject(NonNullableFormBuilder);
  private authService = inject(AuthService);
  private langService = inject(LangService);
  private toast = inject(ToastService);

  readonly step = signal(1);
  readonly submitting = signal(false);
  readonly submittedUsername = signal('');
  readonly mailSent = signal(true);
  readonly errorMessage = signal('');
  readonly captchaInvalid = signal(false);

  captchaToken = '';

  readonly countryOptions = COUNTRIES.map((c) => ({ value: c, label: c }));
  readonly genderOptions = [
    { value: 'MALE', label: this.t('register.gender-MALE') },
    { value: 'FEMALE', label: this.t('register.gender-FEMALE') },
  ];
  readonly steps = [
    { number: 1, labelKey: 'register.step.identity' },
    { number: 2, labelKey: 'register.step.password' },
    { number: 3, labelKey: 'register.step.robot' },
    { number: 4, labelKey: 'register.step.email' },
  ];
  readonly form = this.fb.group({
    firstName: ['', [Validators.required, Validators.maxLength(100)]],
    lastName: ['', [Validators.required, Validators.maxLength(100)]],
    phoneNumber: [''],
    gender: [''],
    country: [''],
    address: [''],
    birthdate: [''],
    email: ['', [Validators.required, Validators.email]],
    username: ['', [
      Validators.required,
      Validators.minLength(3),
      Validators.maxLength(30),
      Validators.pattern('^[a-zA-Z0-9._-]+$'),
    ]],
    password: ['', [Validators.required, Validators.minLength(8)]],
    passwordConfirm: ['', [Validators.required]],
  });

  private readonly formValues = toSignal(this.form.valueChanges, { initialValue: undefined });

  constructor() {
    this.form.valueChanges.subscribe(() => {
      if (this.errorMessage()) {
        this.errorMessage.set('');
      }
      if (this.captchaInvalid()) {
        this.captchaInvalid.set(false);
      }
    });
  }

  readonly fullName = computed(() => {
    this.formValues();
    return `${this.form.controls.firstName.value} ${this.form.controls.lastName.value}`.trim();
  });

  readonly passwordLongEnough = computed(() => {
    this.formValues();
    return this.form.controls.password.value.length >= 8;
  });

  readonly passwordsMatch = computed(() => {
    this.formValues();
    const password = this.form.controls.password.value;
    const confirm = this.form.controls.passwordConfirm.value;
    return confirm.length > 0 && password === confirm;
  });

  private fieldError(name: 'email' | 'username' | 'firstName' | 'lastName' | 'password'): string {
    this.formValues();
    const c = this.form.controls[name];
    if (!c.invalid) {
      return '';
    }
    if (c.hasError('required')) {
      return this.t('error.required');
    }
    if (name === 'email' && c.hasError('email')) {
      return this.t('error.email-invalid');
    }
    if (name === 'username' && c.hasError('pattern')) {
      return this.t('register.username-pattern');
    }
    if (name === 'username' && (c.hasError('minlength') || c.hasError('maxlength'))) {
      return this.t('register.username-hint');
    }
    if (name === 'password' && c.hasError('minlength')) {
      return this.t('register.password-hint');
    }
    return '';
  }

  private passwordConfirmError = computed(() => {
    this.formValues();
    const confirm = this.form.controls.passwordConfirm;
    if (confirm.hasError('required')) {
      return confirm.touched ? this.t('error.required') : '';
    }
    if (confirm.value.length > 0 && !this.passwordsMatch()) {
      return this.t('register.password-mismatch');
    }
    return '';
  });

  readonly emailError = computed(() => this.fieldError('email'));
  readonly usernameError = computed(() => this.fieldError('username'));
  readonly firstNameError = computed(() => this.fieldError('firstName'));
  readonly lastNameError = computed(() => this.fieldError('lastName'));
  readonly passwordError = computed(() => this.fieldError('password'));
  readonly confirmError = this.passwordConfirmError;

  t(key: string): string {
    return this.langService.t(key);
  }

  tApiError(msg?: string): string {
    return this.langService.tApiError(msg);
  }

  stepClass(number: number): string {
    if (this.step() > number) {
      return 'bg-primary text-white';
    }
    if (this.step() === number) {
      return 'bg-primary text-white ring-2 ring-primary/30';
    }
    return 'border border-line bg-bg text-muted';
  }

  onCaptcha(token: string): void {
    this.captchaToken = token;
    if (token) {
      this.captchaInvalid.set(false);
    }
  }

  next(): void {
    this.errorMessage.set('');
    this.captchaInvalid.set(false);

    if (this.step() === 1) {
      IDENTITY_FIELDS.forEach((name) => this.form.controls[name].markAsTouched());
      if (IDENTITY_FIELDS.some((name) => this.form.controls[name].invalid)) {
        this.errorMessage.set(this.t('register.step.incomplete'));
        return;
      }
      this.step.set(2);
      return;
    }

    if (this.step() === 2) {
      this.form.controls.password.markAsTouched();
      this.form.controls.passwordConfirm.markAsTouched();
      if (this.form.controls.password.invalid || this.form.controls.passwordConfirm.invalid) {
        this.errorMessage.set(this.t('register.step.incomplete'));
        return;
      }
      if (!this.passwordsMatch()) {
        this.errorMessage.set(this.t('register.password-mismatch'));
        return;
      }
      this.step.set(3);
    }
  }

  back(): void {
    this.errorMessage.set('');
    this.captchaInvalid.set(false);
    if (this.step() > 1) {
      this.step.set(this.step() - 1);
    }
  }

  onSubmit(): void {
    if (this.step() !== 3) {
      return;
    }

    this.errorMessage.set('');
    this.captchaInvalid.set(false);

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      this.errorMessage.set(this.t('register.step.incomplete'));
      if (IDENTITY_FIELDS.some((name) => this.form.controls[name].invalid)) {
        this.step.set(1);
        return;
      }
      this.step.set(2);
      return;
    }
    if (!this.passwordsMatch()) {
      this.step.set(2);
      this.errorMessage.set(this.t('register.password-mismatch'));
      return;
    }
    if (!this.captchaToken) {
      this.captchaInvalid.set(true);
      return;
    }

    const v = this.form.getRawValue();
    const gender = v.gender === 'MALE' || v.gender === 'FEMALE' ? (v.gender as 'MALE' | 'FEMALE') : null;

    this.submitting.set(true);
    this.authService.register({
      email: v.email.trim().toLowerCase(),
      username: v.username.trim().toLowerCase(),
      password: v.password,
      passwordConfirm: v.passwordConfirm,
      firstName: v.firstName.trim(),
      lastName: v.lastName.trim(),
      phoneNumber: v.phoneNumber || undefined,
      address: v.address || undefined,
      country: v.country || undefined,
      gender,
      birthdate: v.birthdate || undefined,
      captchaToken: this.captchaToken,
    }).subscribe({
      next: (res) => {
        this.submittedUsername.set(v.username.trim().toLowerCase());
        const sent = res.headers.get('X-Verification-Mail') !== 'failed';
        this.mailSent.set(sent);
        if (!sent) {
          this.toast.error(this.t('toast.mailFailed'));
        }
        this.step.set(4);
        this.submitting.set(false);
      },
      error: (err: { status?: number; error?: { message?: string } }) => {
        this.submitting.set(false);
        if (err?.status === 409) {
          this.step.set(1);
          this.errorMessage.set(
            (err.error?.message ?? '').includes('username')
              ? this.t('register.409-username')
              : this.t('error.409-email'),
          );
        } else if (err?.status === 400) {
          const msg = err.error?.message ?? '';
          if (msg.includes('Captcha')) {
            this.step.set(3);
            this.captchaInvalid.set(true);
            this.captchaField()?.refresh();
          } else if (msg.includes('match')) {
            this.step.set(2);
            this.errorMessage.set(this.t('register.password-mismatch'));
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
