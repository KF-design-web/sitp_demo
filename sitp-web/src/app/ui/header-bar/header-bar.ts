import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { LucideAngularModule, Languages } from 'lucide-angular';
import { LangService } from '../../core/lang.service';
import { SessionService } from '../../core/session.service';
import { AuthService } from '../../auth/auth.service';
import { Button } from '../button/button';
import { ConfirmModal } from '../confirm-modal/confirm-modal';

@Component({
  selector: 'app-header-bar',
  imports: [LucideAngularModule, RouterLink, Button, ConfirmModal],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <header class="h-16 border-b border-line bg-surface">
      <div class="mx-auto flex h-full max-w-6xl items-center justify-between px-8 md:px-4">
        <div class="flex items-center gap-6">
          <a routerLink="/" class="text-xl font-bold text-ink">SITP</a>
          <a
            routerLink="/courses"
            class="text-sm font-medium text-muted transition-colors hover:text-ink focus:outline-none focus:ring-2 focus:ring-primary"
          >
            {{ t('header.courses') }}
          </a>
          @if (isTrainer()) {
            <a
              routerLink="/trainer"
              class="text-sm font-medium text-muted transition-colors hover:text-ink focus:outline-none focus:ring-2 focus:ring-primary"
            >
              {{ t('trainer.studioLink') }}
            </a>
          }
          @if (isCodeManager()) {
            <a
              routerLink="/codes"
              class="text-sm font-medium text-muted transition-colors hover:text-ink focus:outline-none focus:ring-2 focus:ring-primary"
            >
              {{ t('header.codes') }}
            </a>
          }
          @if (isAssistant() || isBoss()) {
            <a
              routerLink="/payments"
              class="text-sm font-medium text-muted transition-colors hover:text-ink focus:outline-none focus:ring-2 focus:ring-primary"
            >
              {{ t('header.payments') }}
            </a>
          }
        </div>

        <div class="flex items-center gap-4">
          @if (user(); as u) {
            <a
              routerLink="/dashboard"
              class="hidden text-sm font-medium text-muted transition-colors hover:text-ink focus:outline-none focus:ring-2 focus:ring-primary sm:inline"
            >{{ u.username }}</a>
            <app-button variant="secondary" compact (click)="askLogout()">
              {{ t('header.logout') }}
            </app-button>
          } @else {
            <app-button variant="primary" compact (click)="goLogin()">
              {{ t('header.login') }}
            </app-button>
          }

          <span class="flex items-center gap-1 text-sm" aria-label="Language">
            <lucide-icon [img]="languages" [size]="16" class="text-muted" />
            <button
              type="button"
              (click)="setLang('en')"
              class="rounded px-1 py-0.5 transition-colors hover:text-ink focus:outline-none focus:ring-2 focus:ring-primary"
              [class.text-primary]="lang() === 'en'"
              [class.font-semibold]="lang() === 'en'"
              [class.text-muted]="lang() !== 'en'"
            >EN</button>
            <span class="text-muted">|</span>
            <button
              type="button" (click)="setLang('fr')"
              class="rounded px-1 py-0.5 transition-colors hover:text-ink focus:outline-none focus:ring-2 focus:ring-primary"
              [class.text-primary]="lang() === 'fr'"
              [class.font-semibold]="lang() === 'fr'"
              [class.text-muted]="lang() !== 'fr'"
            >FR</button>
          </span>
        </div>
      </div>
    </header>

    @if (confirmingLogout()) {
      <app-confirm-modal
        [title]="t('logout-confirm.title')"
        [text]="t('logout-confirm.text')"
        [confirmLabel]="t('logout-confirm.confirm')"
        [cancelLabel]="t('logout-confirm.cancel')"
        (confirm)="logout()"
        (cancel)="confirmingLogout.set(false)"
      />
    }
  `,
})
export class HeaderBar {
  private langService = inject(LangService);
  private session = inject(SessionService);
  private authService = inject(AuthService);
  private router = inject(Router);

  readonly languages = Languages;
  readonly lang = this.langService.lang;
  readonly user = this.session.user;
  readonly confirmingLogout = signal(false);

  t(key: string): string {
    return this.langService.t(key);
  }

  isCodeManager(): boolean {
    const u = this.user();
    return u !== null && (u.role === 'BOSS' || u.role === 'ADMIN_ASSISTANT');
  }

  isTrainer(): boolean {
    const u = this.user();
    return u !== null && u.role === 'TRAINER';
  }

  isAssistant(): boolean {
    const u = this.user();
    return u !== null && u.role === 'ADMIN_ASSISTANT';
  }

  isBoss(): boolean {
    const u = this.user();
    return u !== null && u.role === 'BOSS';
  }

  setLang(l: 'en' | 'fr'): void {
    this.langService.setLang(l);
  }

  goLogin(): void {
    this.router.navigate(['/login']);
  }

  askLogout(): void {
    this.confirmingLogout.set(true);
  }

  logout(): void {
    this.confirmingLogout.set(false);
    this.authService.logout().subscribe({
      next: () => this.afterLogout(),
      error: (err: { status?: number }) => {
        if (err?.status === 401) {
          this.afterLogout();
        } else {
          console.warn('Logout failed: hotel unreachable.', err);
        }
    },
    });
  }

  private afterLogout(): void {
    this.session.clear();
    this.router.navigate(['/login']);
  }
}
