import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { LucideAngularModule, Award, Compass, GraduationCap, Search } from 'lucide-angular';
import { LangService } from '../../core/lang.service';
import { CategoryService } from '../../categories/category.service';
import { Category, PublicStats } from '../../courses/courses.models';

@Component({
  selector: 'app-landing-page',
  imports: [RouterLink, LucideAngularModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="mx-auto max-w-7xl px-8 pb-10 pt-12 md:px-4">
      <div
        class="grid items-center gap-10 rounded-2xl border border-line bg-surface p-8 shadow-card md:grid-cols-2 md:p-12"
      >
        <div>
          <p class="text-xs font-semibold uppercase tracking-wide text-accent-dark">
            {{ t('landing.eyebrow') }}
          </p>
          <h1 class="mt-3 text-4xl font-bold leading-tight text-ink md:text-5xl">
            {{ t('landing.heroTitle') }}
          </h1>
          <p class="mt-4 max-w-xl text-base text-muted">{{ t('landing.heroText') }}</p>

          <form
            class="mt-6 flex max-w-xl gap-2"
            (submit)="onSearch(search.value); $event.preventDefault()"
          >
            <label class="sr-only" for="landing-search">{{ t('shell.searchPlaceholder') }}</label>
            <div class="relative min-w-0 flex-1">
              <span
                class="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-muted"
                aria-hidden="true"
              >
                <lucide-icon [img]="Search" [size]="18" />
              </span>
              <input
                #search
                id="landing-search"
                type="search"
                class="w-full rounded-lg border border-line bg-bg py-2.5 pl-10 pr-3 text-sm text-ink placeholder:text-muted focus:border-primary focus:outline-none focus:ring-2 focus:ring-primary/30"
                [placeholder]="t('shell.searchPlaceholder')"
              />
            </div>
            <button
              type="submit"
              class="rounded-lg border border-line bg-surface px-4 py-2.5 text-sm font-semibold text-ink transition-colors hover:border-primary hover:text-primary focus:outline-none focus:ring-2 focus:ring-primary"
            >
              {{ t('landing.search') }}
            </button>
          </form>

          <div class="mt-5 flex flex-wrap items-center gap-3">
            <a
              routerLink="/courses"
              class="inline-flex items-center justify-center rounded-lg bg-primary px-5 py-2.5 text-sm font-semibold text-white shadow-button transition-colors hover:bg-primary-dark focus:outline-none focus:ring-2 focus:ring-primary focus:ring-offset-2"
            >
              {{ t('landing.browse') }} →
            </a>
            <a
              routerLink="/teach"
              class="inline-flex items-center justify-center rounded-lg border border-accent/30 bg-accent-soft px-4 py-2.5 text-sm font-semibold text-accent-dark transition-colors hover:border-accent/60 focus:outline-none focus:ring-2 focus:ring-primary"
            >
              {{ t('landing.teach') }}
            </a>
          </div>

          @if (stats(); as s) {
            <dl class="mt-8 flex flex-wrap gap-8">
              @if (s.publishedCourses > 0) {
                <div>
                  <dd class="text-2xl font-bold text-ink">{{ s.publishedCourses }}</dd>
                  <dt class="text-xs font-medium text-muted">{{ t('landing.statsCourses') }}</dt>
                </div>
              }
              @if (s.instructors > 0) {
                <div>
                  <dd class="text-2xl font-bold text-ink">{{ s.instructors }}</dd>
                  <dt class="text-xs font-medium text-muted">{{ t('landing.statsInstructors') }}</dt>
                </div>
              }
            </dl>
          }
        </div>

        <div class="grid gap-3 sm:grid-cols-2" aria-hidden="true">
          <div class="rounded-xl bg-primary-soft p-5">
            <lucide-icon [img]="GraduationCap" [size]="24" class="text-primary" />
            <p class="mt-3 text-sm font-semibold text-ink">{{ t('landing.card1Title') }}</p>
            <p class="mt-1 text-xs text-ink/80">{{ t('landing.card1Text') }}</p>
          </div>
          <div class="rounded-xl bg-accent-soft p-5">
            <lucide-icon [img]="Compass" [size]="24" class="text-accent-dark" />
            <p class="mt-3 text-sm font-semibold text-ink">{{ t('landing.card2Title') }}</p>
            <p class="mt-1 text-xs text-ink/80">{{ t('landing.card2Text') }}</p>
          </div>
          <div class="rounded-xl bg-bg p-5 sm:col-span-2">
            <lucide-icon [img]="Award" [size]="24" class="text-primary" />
            <p class="mt-3 text-sm font-semibold text-ink">{{ t('landing.card3Title') }}</p>
            <p class="mt-1 text-xs text-muted">{{ t('landing.card3Text') }}</p>
          </div>
        </div>
      </div>
    </section>

    <section class="mx-auto max-w-7xl px-8 pb-12 md:px-4">
      <div class="flex flex-wrap items-end justify-between gap-3">
        <div>
          <h2 class="text-xl font-bold text-ink">{{ t('landing.categoriesTitle') }}</h2>
          <p class="mt-1 text-sm text-muted">{{ t('landing.categoriesText') }}</p>
        </div>
        <a
          routerLink="/categories"
          class="text-sm font-semibold text-primary hover:text-primary-dark"
        >
          {{ t('landing.allCategories') }} →
        </a>
      </div>
      <div class="mt-4 flex flex-wrap gap-2">
        @for (category of categories(); track category.slug) {
          <a
            [routerLink]="['/categories', category.slug]"
            class="rounded-full border border-line bg-surface px-4 py-2 text-sm font-medium text-ink transition-colors hover:border-primary hover:text-primary focus:outline-none focus:ring-2 focus:ring-primary"
          >
            {{ categoryLabel(category) }}
            <span class="ml-1 text-xs text-muted">{{ category.courseCount }}</span>
          </a>
        }
      </div>
      <p class="mt-8 rounded-lg border border-dashed border-line bg-surface p-4 text-xs text-muted">
        {{ t('landing.note') }}
      </p>
    </section>
  `,
})
export class LandingPage {
  private readonly router = inject(Router);
  private readonly lang = inject(LangService);
  private readonly categoryService = inject(CategoryService);

  protected readonly categories = signal<Category[]>([]);
  protected readonly stats = signal<PublicStats | null>(null);

  constructor() {
    this.categoryService.list().subscribe({
      next: (list) => this.categories.set(list),
      error: () => this.categories.set([]),
    });
    this.categoryService.stats().subscribe({
      next: (value) => this.stats.set(value),
      error: () => this.stats.set(null),
    });
  }

  protected t(key: string): string {
    return this.lang.t(key);
  }

  protected categoryLabel(category: Category): string {
    return this.lang.lang() === 'fr' && category.nameFr ? category.nameFr : category.name;
  }

  protected onSearch(value: string): void {
    const query = value.trim();
    if (query.length === 0) {
      void this.router.navigate(['/courses']);
      return;
    }
    void this.router.navigate(['/search'], { queryParams: { q: query } });
  }

  protected readonly Award = Award;
  protected readonly Compass = Compass;
  protected readonly GraduationCap = GraduationCap;
  protected readonly Search = Search;
}
