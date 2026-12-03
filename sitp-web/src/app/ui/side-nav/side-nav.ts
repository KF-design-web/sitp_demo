import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { NavigationEnd, Router, RouterLink, RouterLinkActive } from '@angular/router';
import { LucideAngularModule, PanelLeftClose, PanelLeftOpen } from 'lucide-angular';
import { filter } from 'rxjs';
import { LangService } from '../../core/lang.service';
import { SessionService } from '../../core/session.service';

interface SideLink {
  labelKey: string;
  path: string;
  exact?: boolean;
}

@Component({
  selector: 'app-side-nav',
  imports: [RouterLink, RouterLinkActive, LucideAngularModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    @if (visible()) {
      <aside
        class="sticky top-20 hidden h-fit shrink-0 rounded-xl border border-line bg-surface p-3 shadow-card lg:block"
        [class.w-60]="!collapsed()"
        [class.w-16]="collapsed()"
        aria-label="Section navigation"
      >
        <div class="flex items-center justify-between gap-2 px-1">
          @if (!collapsed()) {
            <p class="text-xs font-semibold uppercase tracking-wide text-muted">
              {{ t(admin() ? 'nav.adminArea' : 'nav.trainerArea') }}
            </p>
          }
          <button
            type="button"
            class="ml-auto rounded-lg p-2 text-muted transition-colors hover:bg-bg hover:text-ink focus:outline-none focus:ring-2 focus:ring-primary"
            (click)="collapsed.set(!collapsed())"
            [attr.aria-label]="t(collapsed() ? 'nav.expand' : 'nav.collapse')"
            [title]="t(collapsed() ? 'nav.expand' : 'nav.collapse')"
          >
            <lucide-icon
              [img]="collapsed() ? PanelLeftOpen : PanelLeftClose"
              [size]="18"
            />
          </button>
        </div>

        <nav class="mt-3 space-y-1">
          @for (link of links(); track link.path) {
            <a
              [routerLink]="link.path"
              routerLinkActive="border-accent bg-primary-soft text-primary"
              [routerLinkActiveOptions]="{ exact: link.exact ?? false }"
              class="flex items-center gap-2 rounded-lg border-l-2 border-transparent px-3 py-2 text-sm font-medium text-muted transition-colors hover:bg-bg hover:text-ink focus:outline-none focus:ring-2 focus:ring-primary"
              [title]="t(link.labelKey)"
            >
              <span class="h-1.5 w-1.5 shrink-0 rounded-full bg-current" aria-hidden="true"></span>
              @if (!collapsed()) {
                <span class="truncate">{{ t(link.labelKey) }}</span>
              }
              @if (collapsed()) {
                <span class="sr-only">{{ t(link.labelKey) }}</span>
              }
            </a>
          }
        </nav>
      </aside>
    }
  `,
})
export class SideNav {
  private readonly router = inject(Router);
  private readonly lang = inject(LangService);
  private readonly session = inject(SessionService);

  private readonly url = signal(this.router.url);

  protected readonly collapsed = signal(false);

  constructor() {
    this.router.events
      .pipe(filter((event): event is NavigationEnd => event instanceof NavigationEnd))
      .subscribe((event) => this.url.set(event.urlAfterRedirects));
  }

  protected t(key: string): string {
    return this.lang.t(key);
  }

  protected readonly admin = computed(() => {
    const url = this.url();
    return url === '/admin' || url.startsWith('/admin/');
  });

  protected readonly visible = computed(
    () => this.admin() || this.isStudio(this.url())
  );

  private isStudio(url: string): boolean {
    if (url === '/trainer') {
      return true;
    }
    return ['courses', 'performance', 'insights', 'payouts', 'communications'].some(
      (section) => url === `/trainer/${section}` || url.startsWith(`/trainer/${section}/`)
    );
  }

  protected readonly links = computed<SideLink[]>(() => {
    if (!this.admin()) {
      return [
        { labelKey: 'nav.trainerOverview', path: '/trainer', exact: true },
        { labelKey: 'nav.trainerCourses', path: '/trainer/courses', exact: true },
        { labelKey: 'nav.newCourse', path: '/trainer/courses/new' },
        { labelKey: 'nav.performance', path: '/trainer/performance' },
        { labelKey: 'nav.insights', path: '/trainer/insights' },
        { labelKey: 'nav.payouts', path: '/trainer/payouts' },
        { labelKey: 'nav.communications', path: '/trainer/communications' },
      ];
    }

    const links: SideLink[] = [
      {
        labelKey:
          this.session.user()?.role === 'BOSS' ? 'nav.commandCentre' : 'nav.operations',
        path: '/admin',
        exact: true,
      },
      { labelKey: 'nav.courseReview', path: '/admin/courses/review' },
    ];
    if (this.session.user()?.role === 'BOSS') {
      links.push({ labelKey: 'nav.categories', path: '/admin/categories' });
      links.push({ labelKey: 'nav.performance', path: '/admin/performance' });
      links.push({ labelKey: 'nav.certificates', path: '/admin/certificates' });
      links.push({ labelKey: 'nav.activity', path: '/admin/activity' });
    }
    links.push(
      { labelKey: 'nav.payments', path: '/admin/payments' },
      { labelKey: 'nav.codes', path: '/admin/codes' },
      { labelKey: 'nav.users', path: '/admin/users' }
    );

    return links;
  });

  protected readonly PanelLeftClose = PanelLeftClose;
  protected readonly PanelLeftOpen = PanelLeftOpen;
}
