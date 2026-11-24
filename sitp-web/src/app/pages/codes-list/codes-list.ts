import {
  ChangeDetectionStrategy,
  Component,
  computed,
  inject,
  signal,
} from '@angular/core';
import { RouterLink } from '@angular/router';
import { CourseService } from '../../courses/courses.service';
import { CourseSummary } from '../../courses/courses.models';
import { CodesService } from '../../codes/codes.service';
import { CodeFilters, CreatedCode } from '../../codes/codes.models';
import { ErrorSlip } from '../../ui/error-slip/error-slip';
import { Button } from '../../ui/button/button';
import { ConfirmModal } from '../../ui/confirm-modal/confirm-modal';
import { LangService } from '../../core/lang.service';
import { ToastService } from '../../core/toast.service';

import { InfinityLoader } from '../../ui/infinity-loader/infinity-loader';

type StateFilter = '' | 'AVAILABLE' | 'CLAIMED' | 'REVOKED';
type SortOrder = 'newest' | 'oldest';
type DateField = 'createdFrom' | 'createdTo';

const INPUT_CLASS =
  'mt-1 w-full rounded-lg border border-line bg-bg px-3 py-2 text-sm text-ink focus:outline-none focus:ring-2 focus:ring-primary';

@Component({
  selector: 'app-codes-list-page',
  imports: [ErrorSlip, Button, ConfirmModal, RouterLink, InfinityLoader],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="mx-auto max-w-6xl px-8 py-8">
      <div class="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 class="text-[28px] font-bold text-ink">{{ t('codes.list-heading') }}</h1>
          <p class="mt-2 text-sm text-muted">{{ t('codes.list-subtitle') }}</p>
        </div>
        <app-button
          variant="primary"
          [routerLink]="'/admin/codes/create'"
          [queryParams]="createParams()"
        >
          {{ t('codes.list-generate') }}
        </app-button>
      </div>

      <div class="mt-6 rounded-xl border border-line bg-surface p-6 shadow-card">
        <div class="flex flex-wrap items-center justify-between gap-3">
          <h2 class="text-lg font-semibold text-ink">{{ t('codes.list-table-heading') }}</h2>
          <div class="flex items-center gap-3">
            <span class="text-sm text-muted">
              {{ rows()?.length ?? 0 }} {{ t('codes.list-count-suffix') }}
            </span>
            <button
              type="button"
              (click)="toggleFilters()"
              [attr.aria-expanded]="filtersOpen()"
              class="inline-flex items-center gap-2 rounded-lg border border-line bg-surface px-3 py-2 text-sm font-medium text-ink hover:bg-bg focus:outline-none focus:ring-2 focus:ring-primary"
            >
              <svg
                viewBox="0 0 20 20"
                fill="none"
                stroke="currentColor"
                stroke-width="1.6"
                class="h-4 w-4"
                aria-hidden="true"
              >
                <path
                  stroke-linecap="round"
                  stroke-linejoin="round"
                  d="M3 5h14l-5.5 6.5V16l-3-1.5v-3L3 5Z"
                />
              </svg>
              {{ t('codes.filter-button') }}
              @if (activeFilters() > 0) {
                <span class="rounded-full bg-primary px-1.5 py-0.5 text-[10px] font-semibold leading-none text-white">
                  {{ activeFilters() }}
                </span>
              }
            </button>
          </div>
        </div>

        @if (filtersOpen()) {
          @if (coursesError()) {
            <div class="mt-3">
              <app-error-slip [message]="coursesError()" />
            </div>
            <div class="mt-2 max-w-xs">
              <app-button variant="secondary" compact (click)="loadCourses()">
                {{ t('courses.retry') }}
              </app-button>
            </div>
          }

          <div class="mt-3 flex flex-wrap items-end gap-3 rounded-lg border border-line bg-bg p-3">
            <label class="block w-full sm:w-52">
              <span class="block text-xs font-medium text-ink">{{ t('codes.filter-search') }}</span>
              <input
                type="text"
                [class]="inputClass"
                placeholder="{{ t('codes.filter-search-hint') }}"
                [value]="search()"
                (change)="onSearchChange($event)"
              />
            </label>

            <label class="block w-full sm:w-60">
              <span class="block text-xs font-medium text-ink">{{ t('codes.filter-course') }}</span>
              <select
                [class]="inputClass"
                [value]="courseId() ?? ''"
                (change)="onCourseChange($event)"
              >
                <option value="">{{ t('codes.filter-all-courses') }}</option>
                @for (course of courses(); track course.id) {
                  <option [value]="course.id">{{ tText(course.title) }}</option>
                }
              </select>
            </label>

            <label class="block w-full sm:w-40">
              <span class="block text-xs font-medium text-ink">{{ t('codes.filter-state') }}</span>
              <select
                [class]="inputClass"
                [value]="state()"
                (change)="onStateChange($event)"
              >
                <option value="">{{ t('codes.filter-all-states') }}</option>
                <option value="AVAILABLE">{{ t('codes.filter-available') }}</option>
                <option value="CLAIMED">{{ t('codes.filter-claimed-only') }}</option>
                <option value="REVOKED">{{ t('codes.list-status-REVOKED') }}</option>
              </select>
            </label>

            <label class="block w-full sm:w-36">
              <span class="block text-xs font-medium text-ink">{{ t('codes.filter-created-from') }}</span>
              <input
                type="date"
                [class]="inputClass"
                [value]="createdFrom()"
                (change)="onDateChange('createdFrom', $event)"
              />
            </label>

            <label class="block w-full sm:w-36">
              <span class="block text-xs font-medium text-ink">{{ t('codes.filter-created-to') }}</span>
              <input
                type="date"
                [class]="inputClass"
                [value]="createdTo()"
                (change)="onDateChange('createdTo', $event)"
              />
            </label>

            <label class="block w-full sm:w-40">
              <span class="block text-xs font-medium text-ink">{{ t('codes.filter-sort') }}</span>
              <select
                [class]="inputClass"
                [value]="sort()"
                (change)="onSortChange($event)"
              >
                <option value="newest">{{ t('codes.filter-newest') }}</option>
                <option value="oldest">{{ t('codes.filter-oldest') }}</option>
              </select>
            </label>

            @if (activeFilters() > 0) {
              <button
                type="button"
                (click)="clearFilters()"
                class="mb-0.5 text-sm font-medium text-primary underline-offset-4 hover:underline focus:outline-none focus:ring-2 focus:ring-primary"
              >
                {{ t('codes.filter-clear') }}
              </button>
            }
          </div>

          @if (state() === 'REVOKED') {
            <p class="mt-2 text-xs text-muted">{{ t('codes.filter-revoked-hint') }}</p>
          }
        }

        @if (loading()) {
          <div class="mt-4">
            <app-infinity-loader [label]="t('codes.list-loading')" />
          </div>
        }

        @if (listError()) {
          <div class="mt-4">
            <app-error-slip [message]="listError()" />
          </div>
          <div class="mt-4 max-w-xs">
            <app-button variant="secondary" (click)="load()">
              {{ t('courses.retry') }}
            </app-button>
          </div>
        }

        @if (rows() !== null && !loading() && !listError()) {
          @if (rows()!.length === 0) {
            <p class="mt-4 text-sm text-muted">{{ t('codes.list-empty') }}</p>
          } @else {
            <div class="mt-4 hidden sm:block">
              <table class="w-full text-left text-sm">
                <thead>
                  <tr class="border-b border-line text-xs uppercase text-muted">
                    <th class="py-2 pr-4 font-medium">{{ t('codes.list-col-code') }}</th>
                    <th class="py-2 pr-4 font-medium">{{ t('codes.list-col-course') }}</th>
                    <th class="py-2 pr-4 font-medium">{{ t('codes.list-col-status') }}</th>
                    <th class="py-2 pr-4 font-medium">{{ t('codes.list-col-claimed') }}</th>
                    <th class="py-2 pr-4 font-medium">{{ t('codes.list-col-created') }}</th>
                    <th class="py-2 pr-4 font-medium">{{ t('codes.list-col-revoked') }}</th>
                    <th class="py-2 font-medium"></th>
                  </tr>
                </thead>
                <tbody class="divide-y divide-line">
                  @for (row of rows()!; track row.id) {
                    <tr>
                      <td class="py-3 pr-4 font-mono font-semibold text-ink">{{ row.code }}</td>
                      <td class="py-3 pr-4 text-muted">{{ tText(row.courseTitle) }}</td>
                      <td class="py-3 pr-4">
                        <span
                          class="inline-flex items-center rounded-full border px-3 py-1 text-xs font-medium"
                          [class]="statusClass(row.status)"
                        >
                          {{ t('codes.list-status-' + row.status) }}
                        </span>
                      </td>
                      <td class="py-3 pr-4 text-muted">
                        {{ row.claimantUsername ?? t('codes.list-unclaimed') }}
                      </td>
                      <td class="py-3 pr-4 text-muted">{{ formatDate(row.createdAt) }}</td>
                      <td class="py-3 pr-4 text-muted">
                        {{ row.revokedAt ? formatDate(row.revokedAt) : (row.status === 'REVOKED' ? t('codes.list-revoked-unknown') : '—') }}
                      </td>
                      <td class="py-3 text-right">
                        @if (row.status === 'ACTIVE') {
                          <app-button
                            variant="secondary"
                            compact
                            [disabled]="revokeAsk() !== null || revoking()"
                            (click)="askRevoke(row.code)"
                          >
                            {{ t('codes.revoke') }}
                          </app-button>
                        }
                      </td>
                    </tr>
                  }
                </tbody>
              </table>
            </div>

            <ul class="mt-2 divide-y divide-line sm:hidden">
              @for (row of rows()!; track row.id) {
                <li class="py-3">
                  <div class="flex items-center justify-between gap-4">
                    <span class="font-mono text-base font-semibold text-ink">{{ row.code }}</span>
                    <span
                      class="inline-flex items-center rounded-full border px-3 py-1 text-xs font-medium"
                      [class]="statusClass(row.status)"
                    >
                      {{ t('codes.list-status-' + row.status) }}
                    </span>
                  </div>
                  <p class="mt-1 text-xs text-muted">{{ tText(row.courseTitle) }}</p>
                  <p class="mt-1 text-xs text-muted">
                    {{ t('codes.list-col-claimed') }}:
                    {{ row.claimantUsername ?? t('codes.list-unclaimed') }}
                  </p>
                  <p class="mt-1 text-xs text-muted">
                    {{ t('codes.list-col-created') }}: {{ formatDate(row.createdAt) }}
                    @if (row.revokedAt) {
                      · {{ t('codes.list-col-revoked') }}: {{ formatDate(row.revokedAt) }}
                    } @else if (row.status === 'REVOKED') {
                      · {{ t('codes.list-col-revoked') }}: {{ t('codes.list-revoked-unknown') }}
                    }
                  </p>
                  @if (row.status === 'ACTIVE') {
                    <div class="mt-2 max-w-[10rem]">
                      <app-button
                        variant="secondary"
                        compact
                        [disabled]="revokeAsk() !== null || revoking()"
                        (click)="askRevoke(row.code)"
                      >
                        {{ t('codes.revoke') }}
                      </app-button>
                    </div>
                  }
                </li>
              }
            </ul>
          }
        }

        @if (revokeError()) {
          <div class="mt-4">
            <app-error-slip [message]="revokeError()" />
          </div>
        }
      </div>

      @if (revokeAsk() !== null) {
        <app-confirm-modal
          [title]="t('codes.revoke-confirm-title')"
          [text]="t('codes.revoke-confirm-text')"
          [confirmLabel]="t('codes.revoke-confirm-go')"
          [cancelLabel]="t('codes.revoke-cancel')"
          (confirm)="doRevoke()"
          (cancel)="closeRevoke()"
        />
      }
    </section>
  `,
})
export class CodesListPage {
  private courseService = inject(CourseService);
  private codesService = inject(CodesService);
  private langService = inject(LangService);
  private toast = inject(ToastService);

  readonly courses = signal<CourseSummary[]>([]);
  readonly coursesError = signal('');

  readonly courseId = signal<number | null>(null);
  readonly state = signal<StateFilter>('');
  readonly sort = signal<SortOrder>('newest');
  readonly createdFrom = signal('');
  readonly createdTo = signal('');
  readonly search = signal('');

  readonly filters = computed<CodeFilters>(() => {
    const state = this.state();
    return {
      courseId: this.courseId(),
      status: state === 'AVAILABLE' ? 'ACTIVE' : state === 'REVOKED' ? 'REVOKED' : '',
      claimed: state === 'AVAILABLE' ? false : state === 'CLAIMED' ? true : null,
      createdFrom: this.createdFrom(),
      createdTo: this.createdTo(),
      search: this.search(),
      sort: this.sort(),
    };
  });

  readonly createParams = computed<{ courseId?: number }>(() => {
    const id = this.courseId();
    return id === null ? {} : { courseId: id };
  });

  readonly rows = signal<CreatedCode[] | null>(null);
  readonly loading = signal(false);
  readonly listError = signal('');
  readonly filtersOpen = signal(false);
  readonly revokeAsk = signal<string | null>(null);
  readonly revoking = signal(false);
  readonly revokeError = signal('');

  readonly activeFilters = computed(
    () =>
      (this.courseId() === null ? 0 : 1) +
      (this.state() === '' ? 0 : 1) +
      (this.createdFrom() === '' ? 0 : 1) +
      (this.createdTo() === '' ? 0 : 1) +
      (this.search().trim() === '' ? 0 : 1),
  );

  readonly inputClass = INPUT_CLASS;

  constructor() {
    this.loadCourses();
    this.load();
  }

  loadCourses(): void {
    this.coursesError.set('');
    this.courseService.getAll().subscribe({
      next: (list) => {
        this.courses.set(list);
      },
      error: () => {
        this.coursesError.set(this.t('error.unreachable'));
      },
    });
  }

  load(): void {
    this.listError.set('');
    this.loading.set(true);
    this.codesService.search(this.filters()).subscribe({
      next: (rows) => {
        this.loading.set(false);
        this.rows.set(rows);
      },
      error: (err: { status?: number; error?: { message?: string } }) => {
        this.loading.set(false);
        this.listError.set(
          err?.status === 400
            ? this.langService.tApiError(err?.error?.message)
            : err?.status === 403
              ? this.t('error.403-access')
              : this.t('error.unreachable'),
        );
      },
    });
  }

  onCourseChange(event: Event): void {
    const value = (event.target as HTMLSelectElement).value;
    this.courseId.set(value === '' ? null : Number(value));
    this.load();
  }

  toggleFilters(): void {
    this.filtersOpen.update((open) => !open);
  }

  onStateChange(event: Event): void {
    this.state.set((event.target as HTMLSelectElement).value as StateFilter);
    this.load();
  }

  onSortChange(event: Event): void {
    this.sort.set((event.target as HTMLSelectElement).value as SortOrder);
    this.load();
  }

  onDateChange(field: DateField, event: Event): void {
    const value = (event.target as HTMLInputElement).value;
    if (field === 'createdFrom') {
      this.createdFrom.set(value);
    } else {
      this.createdTo.set(value);
    }
    this.load();
  }

  onSearchChange(event: Event): void {
    this.search.set((event.target as HTMLInputElement).value);
    this.load();
  }

  clearFilters(): void {
    this.courseId.set(null);
    this.state.set('');
    this.sort.set('newest');
    this.createdFrom.set('');
    this.createdTo.set('');
    this.search.set('');
    this.load();
  }

  askRevoke(code: string): void {
    this.revokeError.set('');
    this.revokeAsk.set(code);
  }

  closeRevoke(): void {
    this.revokeAsk.set(null);
  }

  doRevoke(): void {
    const code = this.revokeAsk();
    if (code === null) {
      return;
    }
    this.revoking.set(true);
    this.revokeError.set('');
    this.codesService.revoke(code).subscribe({
      next: () => {
        this.revoking.set(false);
        this.revokeAsk.set(null);
        this.toast.success(this.t('toast.codeRevoked'));
        this.load();
      },
      error: (err: { error?: { message?: string } }) => {
        this.revoking.set(false);
        this.revokeAsk.set(null);
        this.revokeError.set(this.langService.tApiError(err?.error?.message));
      },
    });
  }

  statusClass(status: 'ACTIVE' | 'REVOKED'): string {
    return status === 'ACTIVE'
      ? 'border-primary bg-primary/10 text-primary'
      : 'border-line bg-bg text-muted line-through';
  }

  formatDate(iso: string | null | undefined): string {
    if (!iso) {
      return '—';
    }
    const d = new Date(iso);
    return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(
      d.getDate(),
    ).padStart(2, '0')}`;
  }

  tText(en: string): string {
    return this.langService.tText(en);
  }

  t(key: string): string {
    return this.langService.t(key);
  }
}
