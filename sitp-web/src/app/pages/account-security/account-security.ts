import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink, RouterLinkActive } from '@angular/router';
import { AuthService } from '../../auth/auth.service';
import { SessionService } from '../../core/session.service';
import { LangService } from '../../core/lang.service';
import { ToastService } from '../../core/toast.service';
import { Button } from '../../ui/button/button';
import { ErrorSlip } from '../../ui/error-slip/error-slip';
import { TextField } from '../../ui/text-field/text-field';

@Component({
  selector: 'app-account-security-page',
  imports: [ReactiveFormsModule, RouterLink, RouterLinkActive, Button, ErrorSlip, TextField],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="mx-auto mt-8 max-w-3xl px-4">
      <header>
        <h1 class="text-[28px] font-bold text-ink">{{ t('account.title') }}</h1>
        <p class="mt-1 text-sm text-muted">{{ t('account.text') }}</p>
      </header>

      <nav class="mt-5 flex gap-1 border-b border-line" aria-label="Account">
        <a
          routerLink="/account/profile"
          routerLinkActive="border-primary text-primary"
          class="border-b-2 border-transparent px-4 py-2 text-sm font-medium text-muted transition-colors hover:text-ink"
        >
          {{ t('account.profileTab') }}
        </a>
        <a
          routerLink="/account/security"
          routerLinkActive="border-primary text-primary"
          class="border-b-2 border-transparent px-4 py-2 text-sm font-medium text-muted transition-colors hover:text-ink"
        >
          {{ t('account.securityTab') }}
        </a>
      </nav>

      <form
        [formGroup]="form"
        (ngSubmit)="changePassword()"
        class="mt-6 max-w-xl rounded-xl border border-line bg-surface p-6 shadow-card"
      >
        <p class="text-sm text-muted">{{ t('account.securityText') }}</p>

        <div class="mt-4 flex flex-col gap-4">
          <app-text-field
            formControlName="currentPassword"
            type="password"
            [label]="t('account.currentPassword')"
            [error]="t('account.required')"
          />
          <app-text-field
            formControlName="newPassword"
            type="password"
            [label]="t('account.newPassword')"
            [hint]="t('account.newPasswordHint')"
            [error]="t('account.newPasswordError')"
          />
          <app-text-field
            formControlName="newPasswordConfirm"
            type="password"
            [label]="t('account.confirmPassword')"
            [error]="t('account.required')"
          />
        </div>

        <p class="mt-4 rounded-lg border border-dashed border-line bg-bg p-3 text-xs text-muted">
          {{ t('account.securityNote') }}
        </p>

        <div class="mt-5">
          <app-button type="submit" compact [loading]="saving()">
            {{ t('account.changePassword') }}
          </app-button>
        </div>

        <div class="mt-4">
          <app-error-slip [message]="message()" />
        </div>
      </form>
    </section>
  `,
})
export class AccountSecurityPage {
  private readonly authService = inject(AuthService);
  private readonly session = inject(SessionService);
  private readonly lang = inject(LangService);
  private readonly toast = inject(ToastService);
  private readonly router = inject(Router);
  private readonly fb = inject(NonNullableFormBuilder);

  readonly saving = signal(false);
  readonly message = signal('');

  readonly form = this.fb.group({
    currentPassword: ['', [Validators.required]],
    newPassword: ['', [Validators.required, Validators.minLength(8)]],
    newPasswordConfirm: ['', [Validators.required]],
  });

  t(key: string): string {
    return this.lang.t(key);
  }

  changePassword(): void {
    this.message.set('');
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      if (this.form.controls.newPassword.hasError('minlength')) {
        this.message.set(this.t('account.newPasswordError'));
      }
      return;
    }

    const { currentPassword, newPassword, newPasswordConfirm } = this.form.getRawValue();
    if (newPassword !== newPasswordConfirm) {
      this.message.set(this.t('account.passwordMismatch'));
      return;
    }

    this.saving.set(true);
    this.authService
      .changePassword({ currentPassword, newPassword, newPasswordConfirm })
      .subscribe({
        next: () => {
          this.saving.set(false);
          this.session.clear();
          this.toast.success(this.t('toast.passwordChanged'));
          void this.router.navigate(['/login'], { queryParams: { passwordChanged: '1' } });
        },
        error: (err: { status?: number; error?: { message?: string } }) => {
          this.saving.set(false);
          const apiMessage = err?.error?.message ?? '';
          if (apiMessage.includes('Current password is incorrect')) {
            this.message.set(this.t('account.wrongCurrent'));
          } else if (apiMessage.includes('Passwords do not match')) {
            this.message.set(this.t('account.passwordMismatch'));
          } else if (apiMessage.includes('different from the current one')) {
            this.message.set(this.t('account.passwordUnchanged'));
          } else {
            this.message.set(this.t('account.passwordError'));
          }
        },
      });
  }
}
