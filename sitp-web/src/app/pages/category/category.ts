import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { forkJoin } from 'rxjs';
import { CategoryService } from '../../categories/category.service';
import { CourseService } from '../../courses/courses.service';
import { Category, CourseSummary } from '../../courses/courses.models';
import { LangService } from '../../core/lang.service';
import { CourseCard } from '../../ui/course-card/course-card';
import { ErrorSlip } from '../../ui/error-slip/error-slip';

@Component({
  selector: 'app-category-page',
  imports: [RouterLink, CourseCard, ErrorSlip],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="mx-auto max-w-6xl px-8 py-8">
      @if (notFound()) {
        <div class="mx-auto mt-8 max-w-md rounded-xl border border-line bg-surface p-8 text-center shadow-card">
          <h1 class="text-lg font-semibold text-ink">{{ t('category.notFound') }}</h1>
          <p class="mt-2 text-sm text-muted">{{ t('category.notFoundHint') }}</p>
          <a routerLink="/categories" class="mt-6 inline-flex text-sm font-semibold text-primary hover:underline">
            {{ t('category.back') }}
          </a>
        </div>
      } @else if (error()) {
        <div class="mt-6"><app-error-slip [message]="t('error.unreachable')" /></div>
      } @else if (loading()) {
        <div class="h-8 w-56 animate-pulse rounded bg-line"></div>
        <div class="mt-6 grid grid-cols-1 gap-6 md:grid-cols-2 lg:grid-cols-3">
          @for (s of skeletons; track s) {
            <div class="h-64 animate-pulse rounded-xl bg-line"></div>
          }
        </div>
      } @else if (category(); as c) {
        <p class="text-xs font-semibold uppercase tracking-wide text-muted">{{ t('category.label') }}</p>
        <h1 class="mt-1 text-[28px] font-bold text-ink">{{ label(c) }}</h1>
        <p class="mt-2 text-sm text-muted">
          {{ c.courseCount }} {{ t('category.coursesLabel') }}
        </p>

        @if (courses().length === 0) {
          <div class="mt-8 max-w-md rounded-xl border border-line bg-surface p-8 text-center shadow-card">
            <h2 class="text-lg font-semibold text-ink">{{ t('category.empty') }}</h2>
            <p class="mt-2 text-sm text-muted">{{ t('category.emptyHint') }}</p>
          </div>
        } @else {
          <div class="mt-6 grid grid-cols-1 items-start gap-6 md:grid-cols-2 lg:grid-cols-3">
            @for (course of courses(); track course.id) {
              <app-course-card [course]="course" />
            }
          </div>
        }
      }
    </section>
  `,
})
export class CategoryPage {
  private readonly route = inject(ActivatedRoute);
  private readonly categoryService = inject(CategoryService);
  private readonly courseService = inject(CourseService);
  private readonly lang = inject(LangService);

  readonly category = signal<Category | null>(null);
  readonly courses = signal<CourseSummary[]>([]);
  readonly loading = signal(true);
  readonly error = signal(false);
  readonly notFound = signal(false);
  readonly skeletons = [1, 2, 3];

  constructor() {
    this.route.paramMap.pipe(takeUntilDestroyed()).subscribe((params) => {
      this.loading.set(true);
      this.error.set(false);
      this.notFound.set(false);
      this.load(params.get('slug') ?? '');
    });
  }

  private load(slug: string): void {
    if (!slug) {
      this.notFound.set(true);
      this.loading.set(false);
      return;
    }
    forkJoin({
      category: this.categoryService.bySlug(slug),
      courses: this.courseService.getAll(),
    }).subscribe({
      next: ({ category, courses }) => {
        this.category.set(category);
        this.courses.set(courses.filter((course) => course.category?.slug === slug));
        this.loading.set(false);
      },
      error: (err) => {
        this.loading.set(false);
        if (err?.status === 404) {
          this.notFound.set(true);
        } else {
          this.error.set(true);
        }
      },
    });
  }

  t(key: string): string {
    return this.lang.t(key);
  }

  label(category: Category): string {
    return this.lang.lang() === 'fr' && category.nameFr ? category.nameFr : category.name;
  }
}
