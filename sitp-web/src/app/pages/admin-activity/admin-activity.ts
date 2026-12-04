import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { AdminService } from '../../admin/admin.service';
import { ActivityPage } from '../../admin/admin.models';
import { registerAdminI18n } from '../../core/admin-i18n';
import { LangService } from '../../core/lang.service';
import { ActivityRowView } from '../../ui/activity-row/activity-row';
import { ErrorSlip } from '../../ui/error-slip/error-slip';
import { InfinityLoader } from '../../ui/infinity-loader/infinity-loader';

registerAdminI18n();

@Component({
  selector: 'app-admin-activity-page',
  imports: [ActivityRowView, ErrorSlip, InfinityLoader],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="mx-auto max-w-6xl">
      <header class="flex flex-wrap items-end justify-between gap-3">
        <div>
          <p class="text-xs font-semibold uppercase tracking-wide text-accent-dark">
            {{ t('activityPage.eyebrow') }}
          </p>
          <h1 class="mt-2 text-2xl font-bold text-ink">{{ t('activityPage.title') }}</h1>
          <p class="mt-2 max-w-2xl text-sm text-muted">{{ t('activityPage.subtitle') }}</p>
        </div>
        <button
          type="button"
          (click)="toggleFilters()"
          [attr.aria-expanded]="filtersOpen()"
          class="inline-flex items-center gap-2 rounded-full border border-line bg-surface px-4 py-2 text-sm font-medium text-ink hover:bg-bg focus:outline-none focus:ring-2 focus:ring-primary"
        >
          <svg viewBox="0 0 20 20" fill="none" stroke="currentColor" stroke-width="1.6" class="h-4 w-4" aria-hidden="true">
            <path stroke-linecap="round" stroke-linejoin="round" d="M3 5h14l-5.5 6.5V16l-3-1.5v-3L3 5Z" />
          </svg>
          {{ t('activityPage.filterButton') }}
          @if (activeFilters() > 0) {
            <span class="rounded-full bg-primary px-1.5 py-0.5 text-[10px] font-semibold leading-none text-white">
              {{ activeFilters() }}
            </span>
          }
        </button>
      </header>

      @if (filtersOpen()) {
        <div class="mt-4 rounded-xl border border-line bg-surface p-3 shadow-card">
          <div class="grid gap-3 sm:grid-cols-2 lg:grid-cols-7">
            <label class="block">
              <span class="block text-xs font-medium text-ink">{{ t('activityPage.actor') }}</span>
              <input
                type="text"
                class="mt-1 w-full rounded-lg border border-line bg-bg px-3 py-2 text-sm text-ink focus:outline-none focus:ring-2 focus:ring-primary"
                [value]="actor()"
                (input)="actor.set($any($event.target).value)"
                [placeholder]="t('activityPage.actorPlaceholder')"
              />
            </label>
            <label class="block">
              <span class="block text-xs font-medium text-ink">{{ t('activityPage.action') }}</span>
              <select
                class="mt-1 w-full rounded-lg border border-line bg-bg px-3 py-2 text-sm text-ink focus:outline-none focus:ring-2 focus:ring-primary"
                [value]="action()"
                (change)="action.set($any($event.target).value)"
              >
                <option value="">{{ t('activityPage.allActions') }}</option>
                @for (option of actionOptions; track option) {
                  <option [value]="option">{{ actionLabel(option) }}</option>
                }
              </select>
            </label>
            <label class="block">
              <span class="block text-xs font-medium text-ink">{{ t('activityPage.target') }}</span>
              <select
                class="mt-1 w-full rounded-lg border border-line bg-bg px-3 py-2 text-sm text-ink focus:outline-none focus:ring-2 focus:ring-primary"
                [value]="targetType()"
                (change)="targetType.set($any($event.target).value)"
              >
                <option value="">{{ t('activityPage.allTargets') }}</option>
                @for (option of targetOptions; track option) {
                  <option [value]="option">{{ option }}</option>
                }
              </select>
            </label>
            <label class="block">
              <span class="block text-xs font-medium text-ink">{{ t('activityPage.from') }}</span>
              <input
                type="date"
                class="mt-1 w-full rounded-lg border border-line bg-bg px-3 py-2 text-sm text-ink focus:outline-none focus:ring-2 focus:ring-primary"
                [value]="from()"
                (input)="from.set($any($event.target).value)"
              />
            </label>
            <label class="block">
              <span class="block text-xs font-medium text-ink">{{ t('activityPage.to') }}</span>
              <input
                type="date"
                class="mt-1 w-full rounded-lg border border-line bg-bg px-3 py-2 text-sm text-ink focus:outline-none focus:ring-2 focus:ring-primary"
                [value]="to()"
                (input)="to.set($any($event.target).value)"
              />
            </label>
            <div class="flex flex-wrap items-end gap-2 lg:col-span-2">
              <button
                type="button"
                (click)="apply()"
                class="rounded-full bg-primary px-4 py-2 text-sm font-semibold text-white hover:bg-primary-dark focus:outline-none focus:ring-2 focus:ring-primary"
              >{{ t('activityPage.apply') }}</button>
              <button
                type="button"
                (click)="clear()"
                class="rounded-full border border-line px-4 py-2 text-sm font-medium text-ink hover:bg-bg focus:outline-none focus:ring-2 focus:ring-primary"
              >{{ t('activityPage.clear') }}</button>
            </div>
          </div>
        </div>
      }

      @if (loading()) {
        <div class="flex justify-center py-16">
          <app-infinity-loader [label]="t('activityPage.loading')" />
        </div>
      } @else if (error()) {
        <div class="mt-4">
          <app-error-slip [message]="error()" />
        </div>
      } @else if (page(); as p) {
        <div class="mt-4 flex flex-wrap items-center justify-between gap-2">
          <p class="text-sm text-muted">{{ t('activityPage.count').replace('{count}', p.total.toString()) }}</p>
          @if (p.auditStartedAt) {
            <span class="text-xs text-muted">{{ t('activityPage.recordedStart') }} {{ date(p.auditStartedAt) }}</span>
          }
        </div>

        @if (p.items.length === 0) {
          <p class="mt-3 rounded-xl border border-dashed border-line bg-surface px-4 py-8 text-sm text-muted">
            {{ t('activityPage.empty') }}
          </p>
        } @else {
          <div class="mt-3 divide-y divide-line rounded-xl border border-line bg-surface shadow-card">
            @for (row of p.items; track row.id) {
              <app-activity-row [row]="row" />
            }
          </div>
        }

        @if (p.totalPages > 1) {
          <div class="mt-4 flex items-center justify-between gap-3">
            <button
              type="button"
              (click)="prev()"
              [disabled]="p.page === 0"
              class="rounded-full border border-line bg-surface px-4 py-2 text-sm font-medium text-ink hover:bg-bg disabled:opacity-40"
            >{{ t('activityPage.prev') }}</button>
            <span class="text-xs text-muted">
              {{ t('activityPage.page').replace('{page}', (p.page + 1).toString()).replace('{total}', totalPages(p).toString()) }}
            </span>
            <button
              type="button"
              (click)="next()"
              [disabled]="p.page + 1 >= p.totalPages"
              class="rounded-full border border-line bg-surface px-4 py-2 text-sm font-medium text-ink hover:bg-bg disabled:opacity-40"
            >{{ t('activityPage.next') }}</button>
          </div>
        }

        @if (earlierRows().length > 0) {
          <details class="mt-6 rounded-xl border border-dashed border-line bg-surface">
            <summary class="cursor-pointer px-4 py-3 text-sm font-semibold text-ink">
              {{ t('activityPage.earlierTitle') }} ({{ earlierRows().length }})
            </summary>
            <p class="border-t border-line px-4 py-3 text-xs text-muted">
              {{ t('activityPage.earlierText').replace('{date}', p.auditStartedAt ? date(p.auditStartedAt) : '—') }}
            </p>
            <div class="divide-y divide-line border-t border-line">
              @for (row of earlierRows(); track $index) {
                <app-activity-row [row]="row" />
              }
            </div>
          </details>
        }
      }
    </section>
  `,
})
export class AdminActivityPage {
  private readonly admin = inject(AdminService);
  private readonly lang = inject(LangService);

  protected readonly page = signal<ActivityPage | null>(null);
  protected readonly loading = signal(true);
  protected readonly error = signal('');
  protected readonly actor = signal('');
  protected readonly action = signal('');
  protected readonly targetType = signal('');
  protected readonly from = signal('');
  protected readonly to = signal('');
  protected readonly pageIndex = signal(0);
  protected readonly size = 20;
  protected readonly filtersOpen = signal(false);

  protected readonly activeFilters = computed(() => {
    let count = 0;
    if (this.actor().trim()) count++;
    if (this.action()) count++;
    if (this.targetType()) count++;
    if (this.from()) count++;
    if (this.to()) count++;
    return count;
  });

  protected readonly earlierRows = computed(() => {
    const page = this.page();
    if (!page || this.actor().trim()) {
      return [];
    }
    const action = this.action();
    const target = this.targetType();
    const from = this.from();
    const to = this.to();
    return page.earlier.filter((row) => {
      if (action && row.action !== action) {
        return false;
      }
      if (target && row.targetType !== target) {
        return false;
      }
      const day = row.createdAt.slice(0, 10);
      if (from && day < from) {
        return false;
      }
      if (to && day > to) {
        return false;
      }
      return true;
    });
  });

  protected readonly actionOptions = [
    'COURSE_CREATED',
    'COURSE_UPDATED',
    'COURSE_SUBMITTED',
    'COURSE_APPROVED',
    'COURSE_REJECTED',
    'COURSE_DELETED',
    'CHAPTER_CREATED',
    'CHAPTER_UPDATED',
    'CHAPTER_DELETED',
    'QUIZ_UPDATED',
    'QUIZ_DELETED',
    'QUIZ_SUBMITTED',
    'QUIZ_RETAKE_GRANTED',
    'EXAM_UPDATED',
    'EXAM_DELETED',
    'EXAM_SUBMITTED',
    'EXAM_RETAKE_GRANTED',
    'ASSESSMENT_SETTINGS_UPDATED',
    'CERTIFICATE_OVERRIDE_ISSUED',
    'CODING_EXERCISE_UPDATED',
    'CODING_EXERCISE_DELETED',
    'CATEGORY_CREATED',
    'CATEGORY_RENAMED',
    'CATEGORY_DELETED',
    'COURSE_CATEGORISED',
    'CODE_MINTED',
    'CODE_REDEEMED',
    'CODE_REVOKED',
    'PAYMENT_SUBMITTED',
    'PAYMENT_APPROVED',
    'PAYMENT_REJECTED',
    'USER_REGISTERED',
    'USER_VERIFIED',
    'USER_PROFILE_UPDATED',
    'USER_PASSWORD_RESET',
    'USER_CREATED',
    'USER_DELETED',
    'USER_DISABLED',
    'USER_ENABLED',
    'TRAINER_PAYOUT_UPDATED',
    'LOGIN',
    'LOGOUT',
  ];

  protected readonly targetOptions = [
    'COURSE',
    'CHAPTER',
    'QUIZ',
    'EXAM',
    'ASSESSMENT',
    'CERTIFICATE',
    'CATEGORY',
    'CODE',
    'PAYMENT',
    'USER',
    'SESSION',
  ];

  constructor() {
    this.load();
  }

  protected load(): void {
    this.loading.set(true);
    this.error.set('');
    this.admin.activity({
      actor: this.actor().trim(),
      action: this.action(),
      targetType: this.targetType(),
      from: this.from(),
      to: this.to(),
      page: this.pageIndex(),
      size: this.size,
    }).subscribe({
      next: (data) => {
        this.page.set(data);
        this.loading.set(false);
      },
      error: (err: { error?: { message?: string } }) => {
        this.error.set(this.lang.tApiError(err?.error?.message));
        this.loading.set(false);
      },
    });
  }

  protected toggleFilters(): void {
    this.filtersOpen.update((open) => !open);
  }

  protected apply(): void {
    this.pageIndex.set(0);
    this.load();
  }

  protected clear(): void {
    this.actor.set('');
    this.action.set('');
    this.targetType.set('');
    this.from.set('');
    this.to.set('');
    this.pageIndex.set(0);
    this.load();
  }

  protected prev(): void {
    if (this.pageIndex() > 0) {
      this.pageIndex.update((value) => value - 1);
      this.load();
    }
  }

  protected next(): void {
    const page = this.page();
    if (page && page.page + 1 < page.totalPages) {
      this.pageIndex.set(page.page + 1);
      this.load();
    }
  }

  protected totalPages(page: ActivityPage): number {
    return Math.max(page.totalPages, 1);
  }

  protected date(iso: string): string {
    return new Date(iso).toLocaleDateString(
      this.lang.lang() === 'fr' ? 'fr-FR' : 'en-GB',
      { dateStyle: 'medium' }
    );
  }

  protected actionLabel(action: string): string {
    const key = `activity.action.${action}`;
    const label = this.t(key);
    return label === key ? action.replaceAll('_', ' ') : label;
  }

  protected t(key: string): string {
    return this.lang.t(key);
  }
}
