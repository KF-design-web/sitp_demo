import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { CategoryService } from '../../categories/category.service';
import { Category } from '../../courses/courses.models';
import { LangService } from '../../core/lang.service';
import { ErrorSlip } from '../../ui/error-slip/error-slip';

@Component({
  selector: 'app-categories-page',
  imports: [RouterLink, ErrorSlip],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="mx-auto max-w-6xl px-8 py-8">
      <h1 class="text-[28px] font-bold text-ink">{{ t('categories.title') }}</h1>
      <p class="mt-2 max-w-2xl text-sm text-muted">{{ t('categories.text') }}</p>

      @if (error()) {
        <div class="mt-6"><app-error-slip [message]="t('error.unreachable')" /></div>
      } @else if (categories() === null) {
        <div class="mt-6 grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
          @for (s of skeletons; track s) {
            <div class="h-28 animate-pulse rounded-xl bg-line"></div>
          }
        </div>
      } @else if (categories()!.length === 0) {
        <div class="mt-8 max-w-md rounded-xl border border-line bg-surface p-8 text-center shadow-card">
          <h2 class="text-lg font-semibold text-ink">{{ t('categories.empty') }}</h2>
          <p class="mt-2 text-sm text-muted">{{ t('categories.emptyHint') }}</p>
        </div>
      } @else {
        <div class="mt-6 grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
          @for (category of categories()!; track category.id) {
            <a
              [routerLink]="['/categories', category.slug]"
              class="rounded-xl border border-line bg-surface p-5 shadow-card transition-colors hover:border-primary focus:outline-none focus:ring-2 focus:ring-primary"
            >
              <div class="flex items-start justify-between gap-3">
                <div>
                  <h2 class="text-lg font-semibold text-ink">{{ label(category) }}</h2>
                  @if (category.nameFr && category.nameFr !== label(category)) {
                    <p class="mt-0.5 text-xs text-muted">{{ category.name }}</p>
                  }
                </div>
                <span class="rounded-full bg-bg px-2 py-0.5 text-xs font-semibold text-muted">
                  {{ category.courseCount }}
                </span>
              </div>
              <p class="mt-3 text-sm text-muted">{{ t('categories.courseCount') }}</p>
            </a>
          }
        </div>
      }
    </section>
  `,
})
export class CategoriesPage {
  private readonly categoryService = inject(CategoryService);
  private readonly lang = inject(LangService);

  readonly categories = signal<Category[] | null>(null);
  readonly error = signal(false);
  readonly skeletons = [1, 2, 3, 4, 5, 6];

  constructor() {
    this.categoryService.list().subscribe({
      next: (list) => this.categories.set(list),
      error: () => this.error.set(true),
    });
  }

  t(key: string): string {
    return this.lang.t(key);
  }

  label(category: Category): string {
    return this.lang.lang() === 'fr' && category.nameFr ? category.nameFr : category.name;
  }
}
