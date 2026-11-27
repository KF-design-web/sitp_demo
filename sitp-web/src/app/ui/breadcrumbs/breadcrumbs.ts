import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { NavigationEnd, Router, RouterLink } from '@angular/router';
import { filter } from 'rxjs';
import { LangService } from '../../core/lang.service';
import { CrumbLabelService } from '../../core/crumb-label.service';

interface Crumb {
  label: string;
  url: string;
}

@Component({
  selector: 'app-breadcrumbs',
  imports: [RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    @if (crumbs().length > 0) {
      <nav
        aria-label="Breadcrumb"
        class="mx-auto max-w-7xl px-8 pt-4 md:px-4"
      >
        <ol class="flex flex-wrap items-center gap-1.5 text-xs text-muted">
          <li>
            <a
              routerLink="/"
              class="rounded transition-colors hover:text-ink focus:outline-none focus:ring-2 focus:ring-primary"
            >
              {{ t('crumb.home') }}
            </a>
          </li>
          @for (crumb of crumbs(); track crumb.url) {
            <li class="flex items-center gap-1.5">
              <span aria-hidden="true">/</span>
              <a
                [routerLink]="crumb.url"
                class="rounded transition-colors last:text-ink hover:text-ink focus:outline-none focus:ring-2 focus:ring-primary"
              >
                {{ crumb.label }}
              </a>
            </li>
          }
        </ol>
      </nav>
    }
  `,
})
export class Breadcrumbs {
  private readonly router = inject(Router);
  private readonly lang = inject(LangService);
  private readonly crumbLabels = inject(CrumbLabelService);

  private readonly url = signal(this.router.url);

  constructor() {
    this.router.events
      .pipe(filter((event): event is NavigationEnd => event instanceof NavigationEnd))
      .subscribe((event) => this.url.set(event.urlAfterRedirects));
  }

  protected t(key: string): string {
    return this.lang.t(key);
  }

  protected readonly crumbs = computed<Crumb[]>(() => {
    const raw = this.url().split('?')[0].split('#')[0];
    if (raw === '/' || this.isHidden(raw)) {
      return [];
    }

    const segments = raw.split('/').filter(Boolean);
    const labels = this.crumbLabels.current();
    let path = '';
    return segments.map((segment) => {
      path += `/${segment}`;
      return { label: this.labelFor(path, segment, labels), url: this.urlFor(segments, path, segment) };
    });
  });

  private isHidden(url: string): boolean {
    return [
      '/login',
      '/register',
      '/forgot-password',
      '/verify-email',
      '/welcome',
      '/403',
      '/404',
      '/500',
    ].some((prefix) => url === prefix || url.startsWith(`${prefix}/`));
  }

  private urlFor(segments: string[], path: string, segment: string): string {
    if (segments[0] === 'learn' && /^\d+$/.test(segment) && path === `/learn/${segment}`) {
      return `/courses/${segment}`;
    }
    return path;
  }

  private labelFor(path: string, segment: string, labels: Record<string, string>): string {
    if (/^\d+$/.test(segment)) {
      return labels[path] ?? `#${segment}`;
    }
    const key = `crumb.${segment}`;
    const translated = this.lang.t(key);
    return translated === key ? segment : translated;
  }
}
