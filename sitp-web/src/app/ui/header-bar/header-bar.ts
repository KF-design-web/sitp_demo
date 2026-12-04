import { DOCUMENT } from '@angular/common';
import { ChangeDetectionStrategy, Component, DestroyRef, effect, inject, signal } from '@angular/core';
import { NavigationEnd, Router, RouterLink } from '@angular/router';
import {
  LucideAngularModule,
  Bell,
  ChevronDown,
  Languages,
  LogOut,
  Menu,
  Search,
  X,
} from 'lucide-angular';
import { filter } from 'rxjs';
import { LangService } from '../../core/lang.service';
import { SessionService } from '../../core/session.service';
import { ToastService } from '../../core/toast.service';
import { AuthService } from '../../auth/auth.service';
import { NotificationService } from '../../notifications/notification.service';
import { Button } from '../button/button';
import { ConfirmModal } from '../confirm-modal/confirm-modal';
import { Logo } from '../logo/logo';

@Component({
  selector: 'app-header-bar',
  imports: [LucideAngularModule, RouterLink, Button, ConfirmModal, Logo],
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    '(document:click)': 'onDocumentClick($event)',
    '(document:keydown.escape)': 'closeMenus()',
  },
  template: `
    <header class="sticky top-0 z-40 border-b border-b-line border-t-2 border-t-accent bg-surface">
      <div class="mx-auto flex h-16 max-w-7xl items-center gap-3 px-8 md:px-4">
        <button
          type="button"
          class="rounded-lg p-2 text-muted transition-colors hover:bg-bg hover:text-ink focus:outline-none focus:ring-2 focus:ring-primary lg:hidden"
          (click)="mobileOpen.set(!mobileOpen())"
          [attr.aria-expanded]="mobileOpen()"
          aria-controls="mobile-menu"
          [attr.aria-label]="t('shell.menu')"
        >
          <lucide-icon [img]="mobileOpen() ? X : Menu" [size]="20" />
        </button>

        <app-logo />

        <details class="relative hidden lg:block" data-header-menu>
          <summary
            class="flex cursor-pointer list-none items-center gap-1 rounded-lg px-2 py-1.5 text-sm font-medium text-muted transition-colors hover:text-ink focus:outline-none focus:ring-2 focus:ring-primary"
          >
            {{ t('header.categories') }}
            <lucide-icon [img]="ChevronDown" [size]="14" />
          </summary>
          <div
            class="absolute left-0 top-full z-50 mt-2 w-56 rounded-xl border border-line bg-surface p-2 shadow-card"
          >
            @for (category of categories; track category.slug) {
              <a
                [routerLink]="['/categories', category.slug]"
                class="block rounded-lg px-3 py-2 text-sm text-muted transition-colors hover:bg-bg hover:text-ink focus:outline-none focus:ring-2 focus:ring-primary"
              >
                {{ t(category.key) }}
              </a>
            }
            <a
              routerLink="/categories"
              class="mt-1 block rounded-lg border-t border-line px-3 py-2 text-sm font-semibold text-primary transition-colors hover:bg-bg focus:outline-none focus:ring-2 focus:ring-primary"
            >
              {{ t('header.allCategories') }}
            </a>
          </div>
        </details>

        <a
          routerLink="/courses"
          class="hidden rounded-lg px-2 py-1.5 text-sm font-medium text-muted transition-colors hover:text-ink focus:outline-none focus:ring-2 focus:ring-primary lg:inline"
        >
          {{ t('header.courses') }}
        </a>

        <form
          class="hidden min-w-0 flex-1 lg:flex"
          (submit)="searchNow(desktopSearch.value); $event.preventDefault()"
        >
          <label class="sr-only" for="header-search">{{ t('shell.searchPlaceholder') }}</label>
          <div class="relative w-full max-w-md">
            <span
              class="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-muted"
              aria-hidden="true"
            >
              <lucide-icon [img]="Search" [size]="16" />
            </span>
            <input
              #desktopSearch
              id="header-search"
              type="search"
              class="w-full rounded-lg border border-line bg-bg py-2 pl-9 pr-3 text-sm text-ink placeholder:text-muted focus:border-primary focus:outline-none focus:ring-2 focus:ring-primary/30"
              [placeholder]="t('shell.searchPlaceholder')"
            />
          </div>
        </form>

        <div class="ml-auto flex items-center gap-2">
          <a
            routerLink="/teach"
            class="hidden rounded-lg px-2 py-1.5 text-sm font-medium text-accent-dark transition-colors hover:bg-accent-soft hover:text-accent-dark focus:outline-none focus:ring-2 focus:ring-primary xl:inline"
          >
            {{ t('header.teach') }}
          </a>

          @if (user(); as u) {
            <a
              routerLink="/account/notifications"
              class="relative rounded-lg p-2 text-muted transition-colors hover:bg-bg hover:text-ink focus:outline-none focus:ring-2 focus:ring-primary"
              [attr.aria-label]="t('header.notifications')"
              [title]="t('header.notifications')"
            >
              <lucide-icon [img]="Bell" [size]="19" />
              @if (unread() > 0) {
                <span
                  class="absolute -right-0.5 -top-0.5 min-w-4 rounded-full bg-accent px-1 text-center text-[10px] font-bold leading-4 text-white"
                >{{ unread() > 99 ? '99+' : unread() }}</span>
              }
            </a>

            <details class="relative" data-header-menu>
              <summary
                class="flex cursor-pointer list-none items-center gap-2 rounded-full p-1 pr-2 transition-colors hover:bg-bg focus:outline-none focus:ring-2 focus:ring-primary"
                [attr.aria-label]="t('header.accountMenu')"
              >
                <span
                  class="flex h-8 w-8 items-center justify-center rounded-full bg-primary-soft text-xs font-bold uppercase text-primary"
                  aria-hidden="true"
                >
                  {{ initials() }}
                </span>
                <span class="hidden max-w-28 truncate text-sm font-medium text-ink sm:inline">
                  {{ u.username }}
                </span>
                <lucide-icon [img]="ChevronDown" [size]="14" class="hidden text-muted sm:block" />
              </summary>
              <div
                class="absolute right-0 top-full z-50 mt-2 w-60 rounded-xl border border-line bg-surface p-2 shadow-card"
              >
                <p class="truncate px-3 pb-2 pt-1 text-xs text-muted">{{ u.email }}</p>
                @if (isLearner()) {
                  <a
                    routerLink="/my-learning"
                    class="block rounded-lg px-3 py-2 text-sm text-muted transition-colors hover:bg-bg hover:text-ink focus:outline-none focus:ring-2 focus:ring-primary"
                  >
                    {{ t('header.myLearning') }}
                  </a>
                  <a
                    routerLink="/certificates"
                    class="block rounded-lg px-3 py-2 text-sm text-muted transition-colors hover:bg-bg hover:text-ink focus:outline-none focus:ring-2 focus:ring-primary"
                  >
                    {{ t('header.myCertificates') }}
                  </a>
                }
                @if (isTrainer()) {
                  <a
                    [routerLink]="['/trainer', u.id]"
                    class="block rounded-lg px-3 py-2 text-sm text-muted transition-colors hover:bg-bg hover:text-ink focus:outline-none focus:ring-2 focus:ring-primary"
                  >
                    {{ t('header.publicProfile') }}
                  </a>
                }
                <a
                  routerLink="/account/profile"
                  class="block rounded-lg px-3 py-2 text-sm text-muted transition-colors hover:bg-bg hover:text-ink focus:outline-none focus:ring-2 focus:ring-primary"
                >
                  {{ t('header.account') }}
                </a>
                @if (isTrainer()) {
                  <a
                    routerLink="/trainer"
                    class="block rounded-lg px-3 py-2 text-sm text-muted transition-colors hover:bg-bg hover:text-ink focus:outline-none focus:ring-2 focus:ring-primary"
                  >
                    {{ t('trainer.studioLink') }}
                  </a>
                }
                @if (isCodeManager()) {
                  <a
                    routerLink="/admin"
                    class="block rounded-lg px-3 py-2 text-sm text-muted transition-colors hover:bg-bg hover:text-ink focus:outline-none focus:ring-2 focus:ring-primary"
                  >
                    {{ t('header.admin') }}
                  </a>
                }
                <button
                  type="button"
                  class="mt-1 flex w-full items-center gap-2 rounded-lg border-t border-line px-3 py-2 text-left text-sm text-error transition-colors hover:bg-error-soft focus:outline-none focus:ring-2 focus:ring-primary"
                  (click)="askLogout()"
                >
                  <lucide-icon [img]="LogOut" [size]="16" />
                  {{ t('header.logout') }}
                </button>
              </div>
            </details>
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
            >
              EN
            </button>
            <span class="text-muted">|</span>
            <button
              type="button"
              (click)="setLang('fr')"
              class="rounded px-1 py-0.5 transition-colors hover:text-ink focus:outline-none focus:ring-2 focus:ring-primary"
              [class.text-primary]="lang() === 'fr'"
              [class.font-semibold]="lang() === 'fr'"
              [class.text-muted]="lang() !== 'fr'"
            >
              FR
            </button>
          </span>
        </div>
      </div>

      @if (mobileOpen()) {
        <div id="mobile-menu" class="border-t border-line bg-surface px-4 py-3 lg:hidden">
          <form
            class="mb-3 flex gap-2"
            (submit)="searchNow(mobileSearch.value); $event.preventDefault()"
          >
            <label class="sr-only" for="mobile-search">{{ t('shell.searchPlaceholder') }}</label>
            <input
              #mobileSearch
              id="mobile-search"
              type="search"
              class="min-w-0 flex-1 rounded-lg border border-line bg-bg px-3 py-2 text-sm text-ink placeholder:text-muted focus:border-primary focus:outline-none focus:ring-2 focus:ring-primary/30"
              [placeholder]="t('shell.searchPlaceholder')"
            />
            <button
              type="submit"
              class="rounded-lg bg-primary px-3 py-2 text-sm font-semibold text-white focus:outline-none focus:ring-2 focus:ring-primary"
            >
              {{ t('landing.search') }}
            </button>
          </form>
          <nav class="grid gap-1 text-sm">
            <a
              routerLink="/courses"
              class="rounded-lg px-3 py-2 text-muted hover:bg-bg hover:text-ink"
            >
              {{ t('header.courses') }}
            </a>
            <a
              routerLink="/categories"
              class="rounded-lg px-3 py-2 text-muted hover:bg-bg hover:text-ink"
            >
              {{ t('header.categories') }}
            </a>
            <a
              routerLink="/teach"
              class="rounded-lg px-3 py-2 text-accent-dark hover:bg-accent-soft"
            >
              {{ t('header.teach') }}
            </a>
            @if (user(); as u) {
              @if (isLearner()) {
                <a
                  routerLink="/my-learning"
                  class="rounded-lg px-3 py-2 text-muted hover:bg-bg hover:text-ink"
                >
                  {{ t('header.myLearning') }}
                </a>
                <a
                  routerLink="/certificates"
                  class="rounded-lg px-3 py-2 text-muted hover:bg-bg hover:text-ink"
                >
                  {{ t('header.myCertificates') }}
                </a>
              }
              @if (isTrainer()) {
                <a
                  [routerLink]="['/trainer', u.id]"
                  class="rounded-lg px-3 py-2 text-muted hover:bg-bg hover:text-ink"
                >
                  {{ t('header.publicProfile') }}
                </a>
              }
              <a
                routerLink="/account/profile"
                class="rounded-lg px-3 py-2 text-muted hover:bg-bg hover:text-ink"
              >
                {{ t('header.account') }}
              </a>
            }
            @if (isTrainer()) {
              <a
                routerLink="/trainer"
                class="rounded-lg px-3 py-2 text-muted hover:bg-bg hover:text-ink"
              >
                {{ t('trainer.studioLink') }}
              </a>
            }
            @if (isCodeManager()) {
              <a
                routerLink="/admin"
                class="rounded-lg px-3 py-2 text-muted hover:bg-bg hover:text-ink"
              >
                {{ t('header.admin') }}
              </a>
            }
          </nav>
        </div>
      }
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
  private readonly langService = inject(LangService);
  private readonly session = inject(SessionService);
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);
  private readonly toast = inject(ToastService);
  private readonly document = inject(DOCUMENT);
  private readonly notificationService = inject(NotificationService);
  private readonly destroyRef = inject(DestroyRef);

  readonly languages = Languages;
  readonly lang = this.langService.lang;
  readonly user = this.session.user;
  readonly unread = this.notificationService.unread;
  readonly confirmingLogout = signal(false);
  readonly mobileOpen = signal(false);

  protected readonly categories = [
    { slug: 'development', key: 'category.development' },
    { slug: 'business', key: 'category.business' },
    { slug: 'design', key: 'category.design' },
    { slug: 'marketing', key: 'category.marketing' },
    { slug: 'it', key: 'category.it' },
  ];

  constructor() {
    let timer: ReturnType<typeof setInterval> | null = null;
    effect(() => {
      const user = this.user();
      if (timer !== null) {
        clearInterval(timer);
        timer = null;
      }
      if (user === null) {
        this.unread.set(0);
        return;
      }
      this.refreshUnread();
      timer = setInterval(() => this.refreshUnread(), 60_000);
    });
    this.destroyRef.onDestroy(() => {
      if (timer !== null) {
        clearInterval(timer);
      }
    });
    this.router.events
      .pipe(filter((event): event is NavigationEnd => event instanceof NavigationEnd))
      .subscribe(() => {
        this.mobileOpen.set(false);
        this.closeMenus();
      });
  }

  onDocumentClick(event: Event): void {
    const target = event.target as Element | null;
    if (target === null) {
      return;
    }

    const ownMenu = target.closest('summary')?.closest('details[data-header-menu]') ?? null;
    if (ownMenu !== null) {
      this.menus().forEach((menu) => {
        if (menu !== ownMenu) {
          menu.open = false;
        }
      });
      return;
    }

    if (target.closest('details[data-header-menu]') === null) {
      this.closeMenus();
    }
  }

  closeMenus(): void {
    this.menus().forEach((menu) => {
      menu.open = false;
    });
  }

  private menus(): HTMLDetailsElement[] {
    return Array.from(
      this.document.querySelectorAll<HTMLDetailsElement>('details[data-header-menu][open]')
    );
  }

  private refreshUnread(): void {
    this.notificationService.refreshUnread().subscribe({ error: () => undefined });
  }

  t(key: string): string {
    return this.langService.t(key);
  }

  initials(): string {
    const u = this.user();
    if (u === null) {
      return '?';
    }
    const first = u.firstName?.trim().charAt(0) ?? '';
    const last = u.lastName?.trim().charAt(0) ?? '';
    return (first + last || u.username.charAt(0) || '?').toUpperCase();
  }

  isCodeManager(): boolean {
    const u = this.user();
    return u !== null && (u.role === 'BOSS' || u.role === 'ADMIN_ASSISTANT');
  }

  isTrainer(): boolean {
    const u = this.user();
    return u !== null && u.role === 'TRAINER';
  }

  isLearner(): boolean {
    const u = this.user();
    return u !== null && u.role === 'TRAINEE';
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
    void this.router.navigate(['/login']);
  }

  searchNow(value: string): void {
    const query = value.trim();
    if (query.length === 0) {
      void this.router.navigate(['/courses']);
      return;
    }
    void this.router.navigate(['/search'], { queryParams: { q: query } });
  }

  askLogout(): void {
    this.closeMenus();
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
          this.toast.error(this.t('toast.logoutFailed'));
        }
      },
    });
  }

  private afterLogout(): void {
    this.session.clear();
    this.toast.success(this.t('toast.signedOut'));
    void this.router.navigate(['/login']);
  }

  protected readonly Bell = Bell;
  protected readonly ChevronDown = ChevronDown;
  protected readonly LogOut = LogOut;
  protected readonly Menu = Menu;
  protected readonly Search = Search;
  protected readonly X = X;
}
