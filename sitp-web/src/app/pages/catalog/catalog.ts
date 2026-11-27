
import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { CourseService } from '../../courses/courses.service';
import { Category, CourseSummary } from '../../courses/courses.models';
import { CategoryService } from '../../categories/category.service';
import { ErrorSlip } from '../../ui/error-slip/error-slip';
import { Button } from '../../ui/button/button';
import { LangService } from '../../core/lang.service';
import { CourseCard } from '../../ui/course-card/course-card';

@Component({
  selector: 'app-catalog-page',
  imports: [ErrorSlip, Button, CourseCard],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="mx-auto max-w-6xl px-8 py-8">
      @if (courses() === null && !error()) {
        <div class="grid grid-cols-1 items-start gap-6 md:grid-cols-2 lg:grid-cols-3">
          @for (s of skeletons; track s) {
            <div class="h-64 animate-pulse rounded-xl bg-line"></div>
          }
        </div>
      } @else if (error()) {
        <h1 class="text-[28px] font-bold text-ink">{{ t('courses.heading') }}</h1>
        <div class="mt-6">
          <app-error-slip [message]="t('error.unreachable')" />
        </div>
        <div class="mt-4 max-w-xs">
          <app-button variant="secondary" (click)="retry()">
            {{ t('courses.retry') }}
          </app-button>
        </div>
      } @else if (isEmpty()) {
        <div class="mx-auto mt-8 max-w-md rounded-xl border border-line bg-surface p-8 text-center shadow-card">
          <h2 class="text-lg font-semibold text-ink">{{ t('courses.empty-title') }}</h2>
          <p class="mt-2 text-sm text-muted">{{ t('courses.empty-text') }}</p>
        </div>
      } @else if (hasCourses()) {
        <h1 class="text-[28px] font-bold text-ink">{{ t('courses.heading') }}</h1>

        <div class="mt-6 flex flex-wrap items-center gap-2">
          @for (option of filterOptions; track option.value) {
            <button
              type="button"
              (click)="filter.set(option.value)"
              class="inline-flex items-center rounded-full border px-3 py-1 text-sm font-medium transition-colors focus:outline-none focus:ring-2 focus:ring-primary"
              [class]="filter() === option.value
                ? 'border-primary bg-primary text-white'
                : 'border-line bg-surface text-muted hover:bg-bg'"
            >
              {{ t(option.label) }}
            </button>
          }
        </div>

        @if (categories().length > 0) {
          <div class="mt-3 flex flex-wrap items-center gap-2">
            <span class="text-xs font-semibold uppercase tracking-wide text-muted">{{ t('courses.filter-category') }}</span>
            <button
              type="button"
              (click)="categoryFilter.set('ALL')"
              class="inline-flex items-center rounded-full border px-3 py-1 text-sm font-medium transition-colors focus:outline-none focus:ring-2 focus:ring-primary"
              [class]="categoryFilter() === 'ALL'
                ? 'border-primary bg-primary text-white'
                : 'border-line bg-surface text-muted hover:bg-bg'"
            >
              {{ t('courses.filter-category-all') }}
            </button>
            @for (category of categories(); track category.id) {
              <button
                type="button"
                (click)="categoryFilter.set(category.slug)"
                class="inline-flex items-center rounded-full border px-3 py-1 text-sm font-medium transition-colors focus:outline-none focus:ring-2 focus:ring-primary"
                [class]="categoryFilter() === category.slug
                  ? 'border-primary bg-primary text-white'
                  : 'border-line bg-surface text-muted hover:bg-bg'"
              >
                {{ categoryLabel(category) }}
              </button>
            }
          </div>
        }

        @if (noMatches()) {
          <div class="mx-auto mt-8 max-w-md rounded-xl border border-line bg-surface p-8 text-center shadow-card">
            <h2 class="text-lg font-semibold text-ink">{{ t('courses.no-match-title') }}</h2>
            <p class="mt-2 text-sm text-muted">{{ t('courses.no-match-text') }}</p>
            <div class="mt-4 flex justify-center">
              <app-button variant="secondary" (click)="clearFilters()">
                {{ t('courses.clear-filters') }}
              </app-button>
            </div>
          </div>
        } @else {
          <div class="mt-6 grid grid-cols-1 items-start gap-6 md:grid-cols-2 lg:grid-cols-3">
            @for (course of visible(); track course.id) {
              <app-course-card [course]="course" />
            }
          </div>
        }
      }
    </section>
  `,
})
export class CatalogPage {
  private courseService = inject(CourseService);
  private langService = inject(LangService);
  private categoryService = inject(CategoryService);

  readonly courses = signal<CourseSummary[] | null>(null);
  readonly categories = signal<Category[]>([]);
  readonly error = signal(false);

  readonly skeletons = [1, 2, 3, 4, 5, 6];

  readonly isEmpty = computed(() => this.courses()?.length === 0);
  readonly hasCourses = computed(() => (this.courses()?.length ?? 0) > 0);

  readonly filter = signal<'ALL' | 'INTERN' | 'OUTSIDER'>('ALL');
  readonly categoryFilter = signal('ALL');

  readonly filterOptions = [
    { value: 'ALL', label: 'courses.filter-all' },
    { value: 'INTERN', label: 'courses.filter-intern' },
    { value: 'OUTSIDER', label: 'courses.filter-outsider' },
  ] as const;

  readonly noMatches = computed(() => {
    const list = this.visible();
    return list !== null && list.length === 0 && (this.courses()?.length ?? 0) > 0;
  });

  readonly visible = computed(() => {
    let list = this.courses();
    if (list === null) {
      return list;
    }
    if (this.filter() !== 'ALL') {
      list = list.filter((c) => c.targetAudience === this.filter());
    }
    const category = this.categoryFilter();
    if (category !== 'ALL') {
      list = list.filter((c) => c.category?.slug === category);
    }
    return list;
  });

  constructor() {
    this.load();
    this.categoryService.list().subscribe({
      next: (list) => this.categories.set(list),
      error: () => this.categories.set([]),
    });
  }

  load(): void {
    this.error.set(false);
    this.courseService.getAll().subscribe({
      next: (list) => this.courses.set(list),
      error: () => this.error.set(true),
    });
  }

  retry(): void {
    this.load();
  }

  clearFilters(): void {
    this.filter.set('ALL');
    this.categoryFilter.set('ALL');
  }

  t(key: string): string {
    return this.langService.t(key);
  }

  categoryLabel(category: Category): string {
    return this.langService.lang() === 'fr' && category.nameFr ? category.nameFr : category.name;
  }
}
