import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { CategoryService } from '../../categories/category.service';
import { CourseReviewService } from '../../admin/course-review.service';
import { Category } from '../../courses/courses.models';
import { ReviewCourse } from '../../trainer/trainer.models';
import { LangService } from '../../core/lang.service';
import { ToastService } from '../../core/toast.service';
import { Button } from '../../ui/button/button';
import { ErrorSlip } from '../../ui/error-slip/error-slip';

@Component({
  selector: 'app-admin-categories-page',
  imports: [FormsModule, RouterLink, Button, ErrorSlip],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="mx-auto max-w-6xl">
      <header class="flex flex-wrap items-end justify-between gap-3">
        <div>
          <a routerLink="/admin" class="text-sm font-medium text-primary hover:underline">
            {{ t('adminCategories.back') }}
          </a>
          <h1 class="mt-1 text-xl font-bold text-ink">{{ t('adminCategories.title') }}</h1>
          <p class="mt-1 text-sm text-muted">{{ t('adminCategories.text') }}</p>
        </div>
      </header>

      <div class="mt-6"><app-error-slip [message]="error()" /></div>

      <section class="mt-6 rounded-xl border border-line bg-surface p-5">
        <h2 class="text-sm font-semibold text-ink">{{ t('adminCategories.createTitle') }}</h2>
        <form class="mt-3 flex flex-wrap items-end gap-3" (ngSubmit)="create()">
          <label class="block">
            <span class="text-xs font-medium text-muted">{{ t('adminCategories.name') }}</span>
            <input
              type="text"
              maxlength="80"
              class="mt-1 block w-56 rounded-lg border border-line bg-bg px-3 py-2 text-sm text-ink focus:border-primary focus:outline-none focus:ring-2 focus:ring-primary/20"
              [value]="newName()"
              (input)="newName.set(value($event))"
            />
          </label>
          <label class="block">
            <span class="text-xs font-medium text-muted">{{ t('adminCategories.nameFr') }}</span>
            <input
              type="text"
              maxlength="80"
              class="mt-1 block w-56 rounded-lg border border-line bg-bg px-3 py-2 text-sm text-ink focus:border-primary focus:outline-none focus:ring-2 focus:ring-primary/20"
              [value]="newNameFr()"
              (input)="newNameFr.set(value($event))"
            />
          </label>
          <app-button type="submit" [loading]="saving()" compact>
            {{ t('adminCategories.create') }}
          </app-button>
        </form>
      </section>

      <section class="mt-6 overflow-x-auto rounded-xl border border-line bg-surface">
        <table class="w-full min-w-[640px] text-left text-sm">
          <thead class="border-b border-line bg-bg text-xs uppercase tracking-wide text-muted">
            <tr>
              <th class="px-4 py-3">{{ t('adminCategories.name') }}</th>
              <th class="px-4 py-3">{{ t('adminCategories.nameFr') }}</th>
              <th class="px-4 py-3">{{ t('adminCategories.slug') }}</th>
              <th class="px-4 py-3">{{ t('adminCategories.courses') }}</th>
              <th class="px-4 py-3"></th>
            </tr>
          </thead>
          <tbody>
            @if (categories() === null) {
              <tr><td class="px-4 py-6 text-muted" colspan="5">{{ t('adminCategories.loading') }}</td></tr>
            } @else if (categories()!.length === 0) {
              <tr><td class="px-4 py-6 text-muted" colspan="5">{{ t('adminCategories.empty') }}</td></tr>
            }
            @for (category of categories()!; track category.id) {
              <tr class="border-b border-line last:border-0">
                @if (editingId() === category.id) {
                  <td class="px-4 py-3">
                    <input
                      type="text"
                      maxlength="80"
                      class="w-full rounded-lg border border-line bg-bg px-2 py-1.5 text-sm text-ink focus:border-primary focus:outline-none"
                      [value]="editName()"
                      (input)="editName.set(value($event))"
                    />
                  </td>
                  <td class="px-4 py-3">
                    <input
                      type="text"
                      maxlength="80"
                      class="w-full rounded-lg border border-line bg-bg px-2 py-1.5 text-sm text-ink focus:border-primary focus:outline-none"
                      [value]="editNameFr()"
                      (input)="editNameFr.set(value($event))"
                    />
                  </td>
                  <td class="px-4 py-3 text-muted">{{ category.slug }}</td>
                  <td class="px-4 py-3">{{ category.courseCount }}</td>
                  <td class="px-4 py-3">
                    <div class="flex justify-end gap-2">
                      <button type="button" class="text-xs font-semibold text-primary hover:underline" (click)="saveRename(category)">
                        {{ t('adminCategories.save') }}
                      </button>
                      <button type="button" class="text-xs font-medium text-muted hover:text-ink" (click)="cancelRename()">
                        {{ t('adminCategories.cancel') }}
                      </button>
                    </div>
                  </td>
                } @else {
                  <td class="px-4 py-3 font-medium text-ink">{{ category.name }}</td>
                  <td class="px-4 py-3 text-muted">{{ category.nameFr || '—' }}</td>
                  <td class="px-4 py-3 text-muted">{{ category.slug }}</td>
                  <td class="px-4 py-3">{{ category.courseCount }}</td>
                  <td class="px-4 py-3">
                    <div class="flex justify-end gap-2">
                      <button type="button" class="text-xs font-semibold text-primary hover:underline" (click)="startRename(category)">
                        {{ t('adminCategories.rename') }}
                      </button>
                      @if (confirmDeleteId() === category.id) {
                        <button type="button" class="text-xs font-semibold text-red-600 hover:underline" (click)="deleteCategory(category)">
                          {{ t('adminCategories.confirmDelete') }}
                        </button>
                        <button type="button" class="text-xs font-medium text-muted hover:text-ink" (click)="confirmDeleteId.set(null)">
                          {{ t('adminCategories.cancel') }}
                        </button>
                      } @else {
                        <button type="button" class="text-xs font-medium text-muted hover:text-red-600" (click)="confirmDeleteId.set(category.id)">
                          {{ t('adminCategories.delete') }}
                        </button>
                      }
                    </div>
                  </td>
                }
              </tr>
            }
          </tbody>
        </table>
      </section>

      <section class="mt-8 overflow-x-auto rounded-xl border border-line bg-surface">
        <div class="border-b border-line px-4 py-3">
          <h2 class="text-sm font-semibold text-ink">{{ t('adminCategories.fileTitle') }}</h2>
          <p class="mt-1 text-xs text-muted">{{ t('adminCategories.fileText') }}</p>
        </div>
        <table class="w-full min-w-[640px] text-left text-sm">
          <thead class="border-b border-line bg-bg text-xs uppercase tracking-wide text-muted">
            <tr>
              <th class="px-4 py-3">{{ t('adminCategories.course') }}</th>
              <th class="px-4 py-3">{{ t('adminCategories.status') }}</th>
              <th class="px-4 py-3">{{ t('adminCategories.category') }}</th>
            </tr>
          </thead>
          <tbody>
            @for (course of courses(); track course.id) {
              <tr class="border-b border-line last:border-0">
                <td class="px-4 py-3 font-medium text-ink">{{ course.title }}</td>
                <td class="px-4 py-3 text-muted">{{ course.status }}</td>
                <td class="px-4 py-3">
                  <select
                    class="rounded-lg border border-line bg-bg px-2 py-1.5 text-sm text-ink focus:border-primary focus:outline-none"
                    [value]="course.category?.id ?? ''"
                    (change)="assign(course, $event)"
                  >
                    <option value="">{{ t('adminCategories.noCategory') }}</option>
                    @for (category of categories() ?? []; track category.id) {
                      <option [value]="category.id">{{ category.name }}</option>
                    }
                  </select>
                </td>
              </tr>
            }
          </tbody>
        </table>
      </section>
    </section>
  `,
})
export class AdminCategoriesPage {
  private readonly categoryService = inject(CategoryService);
  private readonly reviewService = inject(CourseReviewService);
  private readonly lang = inject(LangService);
  private readonly toast = inject(ToastService);

  readonly categories = signal<Category[] | null>(null);
  readonly courses = signal<ReviewCourse[]>([]);
  readonly error = signal('');
  readonly saving = signal(false);
  readonly newName = signal('');
  readonly newNameFr = signal('');
  readonly editingId = signal<number | null>(null);
  readonly editName = signal('');
  readonly editNameFr = signal('');
  readonly confirmDeleteId = signal<number | null>(null);

  readonly canCreate = computed(() => this.newName().trim().length > 0);

  constructor() {
    this.load();
  }

  t(key: string): string {
    return this.lang.t(key);
  }

  value(event: Event): string {
    return (event.target as HTMLInputElement).value;
  }

  load(): void {
    forkJoin({
      categories: this.categoryService.list(),
      courses: this.reviewService.history(),
    }).subscribe({
      next: ({ categories, courses }) => {
        this.categories.set(categories);
        this.courses.set(courses);
      },
      error: () => this.error.set(this.t('error.unreachable')),
    });
  }

  create(): void {
    if (!this.canCreate()) {
      return;
    }
    this.saving.set(true);
    this.error.set('');
    this.categoryService.create(this.newName(), this.newNameFr()).subscribe({
      next: () => {
        this.saving.set(false);
        this.newName.set('');
        this.newNameFr.set('');
        this.toast.success(this.t('toast.categorySaved'));
        this.load();
      },
      error: (err) => {
        this.saving.set(false);
        this.error.set(err?.error?.message ?? this.t('error.fallback'));
      },
    });
  }

  startRename(category: Category): void {
    this.editingId.set(category.id);
    this.editName.set(category.name);
    this.editNameFr.set(category.nameFr ?? '');
  }

  cancelRename(): void {
    this.editingId.set(null);
  }

  saveRename(category: Category): void {
    if (this.editName().trim().length === 0) {
      return;
    }
    this.categoryService.rename(category.id, this.editName(), this.editNameFr()).subscribe({
      next: () => {
        this.editingId.set(null);
        this.toast.success(this.t('toast.categorySaved'));
        this.load();
      },
      error: (err) => this.error.set(err?.error?.message ?? this.t('error.fallback')),
    });
  }

  deleteCategory(category: Category): void {
    this.categoryService.remove(category.id).subscribe({
      next: () => {
        this.confirmDeleteId.set(null);
        this.toast.success(this.t('toast.categoryDeleted'));
        this.load();
      },
      error: (err) => {
        this.confirmDeleteId.set(null);
        this.error.set(err?.error?.message ?? this.t('error.fallback'));
      },
    });
  }

  assign(course: ReviewCourse, event: Event): void {
    const raw = (event.target as HTMLSelectElement).value;
    const categoryId = raw === '' ? null : Number(raw);
    this.categoryService.assign(course.id, categoryId).subscribe({
      next: () => {
        this.toast.success(this.t('toast.categoryAssigned'));
        this.load();
      },
      error: (err) => this.error.set(err?.error?.message ?? this.t('error.fallback')),
    });
  }
}
