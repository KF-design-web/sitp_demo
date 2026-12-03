import {
  ChangeDetectionStrategy,
  Component,
  OnInit,
  inject,
  signal,
} from '@angular/core';
import { RouterLink } from '@angular/router';
import { LangService } from '../../core/lang.service';
import { SessionService } from '../../core/session.service';
import { ToastService } from '../../core/toast.service';
import { Button } from '../../ui/button/button';
import { ErrorSlip } from '../../ui/error-slip/error-slip';
import { InfinityLoader } from '../../ui/infinity-loader/infinity-loader';
import { AppNotification } from '../../notifications/notification.models';
import { NotificationService } from '../../notifications/notification.service';

@Component({
  selector: 'app-notifications-page',
  imports: [RouterLink, Button, ErrorSlip, InfinityLoader],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="mx-auto max-w-5xl px-4 py-8">
      <div class="flex flex-wrap items-end justify-between gap-3">
        <div>
          <a [routerLink]="boardLink()" class="text-sm font-medium text-primary hover:underline">
            {{ t('notifications.back') }}
          </a>
          <h1 class="mt-1 text-xl font-bold text-ink">{{ t('notifications.title') }}</h1>
          <p class="mt-1 text-sm text-muted">{{ t('notifications.text') }}</p>
        </div>
        <div class="flex flex-wrap items-center gap-2">
          <label class="flex items-center gap-2 rounded-lg border border-line bg-surface px-3 py-2 text-xs font-semibold text-muted">
            <input
              type="checkbox"
              [checked]="unreadOnly()"
              (change)="setUnreadOnly($any($event.target).checked)"
            />
            {{ t('notifications.unreadOnly') }}
          </label>
          <app-button
            type="button"
            variant="secondary"
            [compact]="true"
            [disabled]="unread() === 0"
            (click)="markAllRead()"
          >{{ t('notifications.markAll') }}</app-button>
        </div>
      </div>

      @if (error()) {
        <div class="mt-5">
          <app-error-slip [message]="error()" />
        </div>
      }

      @if (loading()) {
        <div class="mt-8 flex items-center gap-3 text-sm text-muted">
          <app-infinity-loader size="sm" />
          {{ t('notifications.loading') }}
        </div>
      } @else if (items().length === 0) {
        <div class="mt-8 rounded-2xl border border-line bg-surface p-10 text-center shadow-card">
          <p class="text-base font-semibold text-ink">{{ t('notifications.emptyTitle') }}</p>
          <p class="mt-2 text-sm text-muted">{{ t('notifications.emptyText') }}</p>
          <a
            [routerLink]="boardLink()"
            class="mt-5 inline-flex rounded-xl bg-primary px-4 py-2.5 text-sm font-semibold text-white hover:bg-primary-dark"
          >{{ t('notifications.openBoard') }}</a>
        </div>
      } @else {
        <div class="mt-6 overflow-hidden rounded-2xl border border-line bg-surface shadow-card">
          @for (item of items(); track item.id) {
            <article
              class="flex gap-3 border-b border-line px-4 py-4 last:border-b-0"
              [class.bg-primary-soft/40]="!item.read"
            >
              <span
                class="mt-1.5 h-2 w-2 shrink-0 rounded-full"
                [class.bg-accent]="!item.read"
                [class.bg-line]="item.read"
                aria-hidden="true"
              ></span>
              <div class="min-w-0 flex-1">
                <div class="flex flex-wrap items-center gap-2">
                  <span class="rounded-full bg-bg px-2 py-0.5 text-[11px] font-semibold text-muted">
                    {{ t('notifications.type.' + item.type) }}
                  </span>
                  <span class="text-xs text-muted">{{ dateLabel(item.createdAt) }}</span>
                </div>
                <p class="mt-2 text-sm text-ink">{{ description(item) }}</p>
                <div class="mt-2 flex flex-wrap items-center gap-3">
                  <a
                    [routerLink]="boardLink(item)"
                    class="text-xs font-semibold text-primary hover:underline"
                  >{{ t('notifications.openBoard') }}</a>
                  @if (!item.read) {
                    <button
                      type="button"
                      class="text-xs font-semibold text-muted hover:text-ink"
                      (click)="markRead(item)"
                    >{{ t('notifications.markRead') }}</button>
                  }
                </div>
              </div>
            </article>
          }
        </div>

        @if (totalPages() > 1) {
          <div class="mt-4 flex items-center justify-between text-sm text-muted">
            <button
              type="button"
              class="rounded-lg border border-line px-3 py-1.5 font-semibold disabled:opacity-40"
              [disabled]="page() === 0"
              (click)="goPage(page() - 1)"
            >{{ t('notifications.previous') }}</button>
            <span>{{ page() + 1 }} / {{ totalPages() }}</span>
            <button
              type="button"
              class="rounded-lg border border-line px-3 py-1.5 font-semibold disabled:opacity-40"
              [disabled]="page() + 1 >= totalPages()"
              (click)="goPage(page() + 1)"
            >{{ t('notifications.next') }}</button>
          </div>
        }
      }
    </section>
  `,
})
export class NotificationsPage implements OnInit {
  private readonly notificationService = inject(NotificationService);
  private readonly langService = inject(LangService);
  private readonly session = inject(SessionService);
  private readonly toast = inject(ToastService);

  readonly items = signal<AppNotification[]>([]);
  readonly loading = signal(true);
  readonly error = signal('');
  readonly unreadOnly = signal(false);
  readonly page = signal(0);
  readonly totalPages = signal(0);
  readonly unread = this.notificationService.unread;
  boardLink(item?: AppNotification): string {
    const role = this.session.user()?.role;
    if (role === 'BOSS') {
      const params = new URLSearchParams();
      if (item) {
        params.set('learner', String(item.learnerId));
        params.set('course', String(item.courseId));
      }
      const query = params.toString();
      return `/admin/performance${query ? `?${query}` : ''}`;
    }
    if (role === 'ADMIN_ASSISTANT') {
      return '/admin';
    }
    if (role === 'TRAINER') {
      return item ? `/trainer/courses/${item.courseId}/manage` : '/trainer';
    }
    return '/my-learning';
  }

  ngOnInit(): void {
    this.load();
  }

  setUnreadOnly(value: boolean): void {
    this.unreadOnly.set(value);
    this.page.set(0);
    this.load();
  }

  goPage(page: number): void {
    if (page < 0) {
      return;
    }
    this.page.set(page);
    this.load();
  }

  markRead(item: AppNotification): void {
    if (item.read) {
      return;
    }
    this.notificationService.markRead(item.id).subscribe({
      next: () => {
        this.items.update((items) =>
          items.map((row) =>
            row.id === item.id ? { ...row, read: true, readAt: new Date().toISOString() } : row,
          ),
        );
        if (this.unreadOnly()) {
          this.load();
        }
      },
      error: (err) => this.toast.error(this.langService.tApiError(err?.error?.message)),
    });
  }

  markAllRead(): void {
    this.notificationService.markAllRead().subscribe({
      next: () => {
        if (this.unreadOnly()) {
          this.load();
          return;
        }
        this.items.update((items) =>
          items.map((row) => ({ ...row, read: true, readAt: row.readAt ?? new Date().toISOString() })),
        );
      },
      error: (err) => this.toast.error(this.langService.tApiError(err?.error?.message)),
    });
  }

  description(item: AppNotification): string {
    const chapter = item.chapterTitle ? ` (${item.chapterTitle})` : '';
    const score = item.scorePercent === null ? '' : ` - ${item.scorePercent}%`;
    switch (item.type) {
      case 'QUIZ_SUBMITTED':
        return `${item.learnerName}${chapter} - ${item.courseTitle}${score}`;
      case 'EXAM_SUBMITTED':
        return `${item.learnerName} - ${item.courseTitle}${score}`;
      case 'QUIZ_RETAKE_GRANTED':
        return `${item.learnerName}${chapter} - ${item.courseTitle}`;
      case 'EXAM_RETAKE_GRANTED':
        return `${item.learnerName} - ${item.courseTitle}`;
      case 'CERTIFICATE_OVERRIDE_ISSUED':
        return `${item.learnerName} - ${item.courseTitle}`;
      default:
        return item.courseTitle;
    }
  }

  dateLabel(value: string): string {
    return new Date(value).toLocaleString(this.langService.lang() === 'fr' ? 'fr-FR' : 'en-GB', {
      dateStyle: 'medium',
      timeStyle: 'short',
    });
  }

  t(key: string): string {
    return this.langService.t(key);
  }

  private load(): void {
    this.loading.set(true);
    this.error.set('');
    this.notificationService.list(this.unreadOnly(), this.page()).subscribe({
      next: (result) => {
        this.items.set(result.items);
        this.page.set(result.page);
        this.totalPages.set(result.totalPages);
        this.loading.set(false);
      },
      error: (err) => {
        this.error.set(this.langService.tApiError(err?.error?.message));
        this.loading.set(false);
      },
    });
  }
}
