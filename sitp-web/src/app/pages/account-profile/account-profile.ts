import {
  ChangeDetectionStrategy,
  Component,
  computed,
  inject,
  signal,
} from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink, RouterLinkActive } from '@angular/router';
import { AuthService } from '../../auth/auth.service';
import { SessionService } from '../../core/session.service';
import { LangService } from '../../core/lang.service';
import { ToastService } from '../../core/toast.service';
import { Button } from '../../ui/button/button';
import { TextField } from '../../ui/text-field/text-field';
import { PictureUpload } from '../../ui/picture-upload/picture-upload';

@Component({
  selector: 'app-account-profile-page',
  imports: [ReactiveFormsModule, RouterLink, RouterLinkActive, Button, TextField, PictureUpload],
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

      @if (user(); as u) {
        <div class="mt-6 grid gap-6 md:grid-cols-[220px_1fr]">
          <aside class="rounded-xl border border-line bg-surface p-5 shadow-card">
            <div class="flex items-center gap-3">
              @if (pictureUrl() && !avatarFailed()) {
                <img
                  [src]="pictureUrl()"
                  alt=""
                  class="h-14 w-14 shrink-0 rounded-full object-cover ring-2 ring-primary/20"
                  (error)="avatarFailed.set(true)"
                />
              } @else {
                <div class="flex h-14 w-14 shrink-0 items-center justify-center rounded-full bg-primary/10">
                  <span class="text-lg font-bold text-primary">{{ initials() }}</span>
                </div>
              }
              <div class="min-w-0">
                <p class="truncate text-sm font-semibold text-ink">{{ fullName() }}</p>
                <p class="truncate text-xs text-muted">{{ '@' + u.username }}</p>
              </div>
            </div>

            <span class="mt-3 inline-block rounded-full bg-primary/10 px-3 py-1 text-xs font-medium text-primary">
              {{ roleLabel() }}
            </span>

            <dl class="mt-4 space-y-2 text-xs">
              <div>
                <dt class="text-muted">{{ t('account.email') }}</dt>
                <dd class="mt-0.5 truncate font-medium text-ink">{{ u.email }}</dd>
              </div>
              @if (u.role === 'TRAINEE') {
                <div>
                  <dt class="text-muted">{{ t('account.type') }}</dt>
                  <dd class="mt-0.5 font-medium text-ink">{{ accountTypeLabel() }}</dd>
                </div>
              }
              <div>
                <dt class="text-muted">{{ t('account.memberSince') }}</dt>
                <dd class="mt-0.5 font-medium text-ink">{{ memberSince() }}</dd>
              </div>
            </dl>
          </aside>

          <form [formGroup]="form" (ngSubmit)="save()" class="rounded-xl border border-line bg-surface p-6 shadow-card">
            <div class="flex flex-col gap-4">
              <app-text-field
                formControlName="username"
                type="text"
                [label]="t('account.username')"
                [hint]="t('account.usernameHint')"
                [error]="t('account.usernameRule')"
              />

              <app-text-field
                formControlName="profilePictureUrl"
                type="text"
                [label]="t('account.picture')"
                [hint]="t('account.pictureHint')"
              />

              <app-picture-upload
                [currentUrl]="pictureUrl()"
                (uploaded)="onPictureUploaded($event)"
                (removed)="onPictureRemoved()"
              />

              @if (u.role === 'TRAINER') {
                <div>
                  <label for="account-bio" class="text-sm font-medium text-ink">{{ t('account.bio') }}</label>
                  <textarea
                    id="account-bio"
                    rows="4"
                    maxlength="1000"
                    formControlName="bio"
                    class="mt-1 w-full rounded-lg border border-line bg-surface px-3 py-2 text-sm text-ink focus:border-primary focus:outline-none focus:ring-2 focus:ring-primary/20"
                  ></textarea>
                  <p class="mt-1 text-xs text-muted">{{ t('account.bioHint') }}</p>
                </div>
              }
            </div>

            @if (message()) {
              <p
                class="mt-4 text-sm font-medium"
                [class.text-green-600]="!messageError()"
                [class.text-error]="messageError()"
              >
                {{ message() }}
              </p>
            }

            <div class="mt-5 flex flex-wrap gap-2">
              <app-button type="submit" compact [loading]="saving()">
                {{ t('account.save') }}
              </app-button>
              <app-button type="button" variant="secondary" compact (click)="reset()">
                {{ t('account.reset') }}
              </app-button>
            </div>
          </form>
        </div>
      }
    </section>
  `,
})
export class AccountProfilePage {
  private readonly authService = inject(AuthService);
  private readonly session = inject(SessionService);
  private readonly lang = inject(LangService);
  private readonly toast = inject(ToastService);
  private readonly router = inject(Router);
  private readonly fb = inject(NonNullableFormBuilder);

  readonly user = this.session.user;
  readonly saving = signal(false);
  readonly message = signal('');
  readonly messageError = signal(false);
  readonly avatarFailed = signal(false);

  readonly form = this.fb.group({
    username: [
      '',
      [
        Validators.required,
        Validators.minLength(3),
        Validators.maxLength(30),
        Validators.pattern(/^[a-zA-Z0-9._-]+$/),
      ],
    ],
    profilePictureUrl: [''],
    bio: ['', [Validators.maxLength(1000)]],
  });

  private readonly pictureUrlChanges = toSignal(
    this.form.controls.profilePictureUrl.valueChanges,
    { initialValue: this.form.controls.profilePictureUrl.value },
  );

  readonly pictureUrl = computed(() => (this.pictureUrlChanges() ?? '').trim());

  readonly fullName = computed(() => {
    const u = this.user();
    return u ? `${u.firstName} ${u.lastName}`.trim() : '';
  });

  readonly initials = computed(() => {
    const u = this.user();
    if (!u) return '';
    return ((u.firstName?.[0] ?? '') + (u.lastName?.[0] ?? '')).toUpperCase();
  });

  readonly memberSince = computed(() => {
    const u = this.user();
    return u?.createdAt ? new Date(u.createdAt).toLocaleDateString() : '';
  });

  constructor() {
    const u = this.session.user();
    if (!u) {
      void this.router.navigate(['/login']);
      return;
    }
    this.patchFromUser();
  }

  t(key: string): string {
    return this.lang.t(key);
  }

  roleLabel(): string {
    const role = this.user()?.role;
    if (role === 'TRAINER') return this.t('trainer.roleBadge');
    if (role === 'BOSS') return this.t('account.roleBoss');
    if (role === 'ADMIN_ASSISTANT') return this.t('account.roleAssistant');
    return this.t('account.roleLearner');
  }

  accountTypeLabel(): string {
    return this.user()?.accountType === 'INTERN'
      ? this.t('dashboard.type-intern')
      : this.t('dashboard.type-outsider');
  }

  reset(): void {
    this.message.set('');
    this.messageError.set(false);
    this.patchFromUser();
  }

  onPictureUploaded(url: string): void {
    this.avatarFailed.set(false);
    this.form.patchValue({ profilePictureUrl: url });
  }

  onPictureRemoved(): void {
    this.avatarFailed.set(false);
    this.form.patchValue({ profilePictureUrl: '' });
  }

  save(): void {
    this.message.set('');
    this.messageError.set(false);
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const { username, profilePictureUrl, bio } = this.form.getRawValue();
    this.saving.set(true);
    this.authService
      .updateProfile({
        username: username.trim().toLowerCase(),
        profilePictureUrl: profilePictureUrl.trim() || undefined,
        bio: bio.trim() || undefined,
      })
      .subscribe({
        next: (updated) => {
          this.session.setUser(updated);
          this.avatarFailed.set(false);
          this.saving.set(false);
          this.messageError.set(false);
          this.message.set(this.t('account.saved'));
          this.toast.success(this.t('toast.profileSaved'));
        },
        error: () => {
          this.saving.set(false);
          this.messageError.set(true);
          this.message.set(this.t('account.saveError'));
          this.toast.error(this.t('toast.profileFailed'));
        },
      });
  }

  private patchFromUser(): void {
    const u = this.user();
    if (!u) return;
    this.avatarFailed.set(false);
    this.form.patchValue({
      username: u.username,
      profilePictureUrl: u.profilePictureUrl ?? '',
      bio: u.bio ?? '',
    });
  }
}
