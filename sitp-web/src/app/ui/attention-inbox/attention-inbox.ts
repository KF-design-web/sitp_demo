import { ChangeDetectionStrategy, Component, inject, input, output, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { CourseReviewService } from '../../admin/course-review.service';
import { AdminAttention, AdminPendingReview } from '../../admin/admin.models';
import { formatXaf } from '../../courses/format-xaf';
import { LangService } from '../../core/lang.service';
import { ToastService } from '../../core/toast.service';

@Component({
  selector: 'app-attention-inbox',
  imports: [FormsModule, RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="grid gap-4 lg:grid-cols-2">
      <section class="rounded-xl border border-line bg-surface shadow-card">
        <div class="flex items-start justify-between gap-3 border-b border-line px-4 py-3">
          <div>
            <h3 class="text-sm font-semibold text-ink">{{ t('adminDash.attention.reviews') }}</h3>
            <p class="mt-0.5 text-xs text-muted">
              {{ attention().reviews.length }} {{ t('adminDash.attention.waitingSuffix') }}
              @if (attention().oldestReviewDays !== null) {
                <span> · {{ t('adminDash.attention.oldest') }} {{ attention().oldestReviewDays }} {{ t('adminDash.attention.days') }}</span>
              }
            </p>
          </div>
          <a
            routerLink="/admin/courses/review"
            class="shrink-0 text-xs font-semibold text-primary hover:underline"
          >
            {{ t('adminDash.attention.openQueue') }} →
          </a>
        </div>

        @if (attention().reviews.length === 0) {
          <p class="px-4 py-6 text-sm text-muted">{{ t('adminDash.attention.emptyReviews') }}</p>
        } @else {
          <ul class="divide-y divide-line">
            @for (review of attention().reviews; track review.id) {
              <li class="px-4 py-3">
                <div class="flex flex-wrap items-start justify-between gap-3">
                  <div class="min-w-0">
                    <a
                      routerLink="/admin/courses/review"
                      class="block truncate text-sm font-semibold text-ink hover:text-primary"
                    >{{ review.title }}</a>
                    <p class="mt-0.5 text-xs text-muted">
                      {{ t('adminDash.attention.trainer') }} {{ review.trainerName }}
                      <span> · {{ submitted(review) }}</span>
                    </p>
                  </div>
                  <div class="flex shrink-0 items-center gap-2">
                    <button
                      type="button"
                      (click)="approve(review.id)"
                      [disabled]="busyId() === review.id"
                      class="rounded-full bg-success px-3 py-1 text-[11px] font-semibold text-white transition-opacity hover:opacity-90 disabled:opacity-50"
                    >
                      {{ t('review.approve') }}
                    </button>
                    <button
                      type="button"
                      (click)="startReject(review.id)"
                      [disabled]="busyId() === review.id"
                      class="rounded-full border border-line px-3 py-1 text-[11px] font-semibold text-error transition-colors hover:border-error disabled:opacity-50"
                    >
                      {{ t('review.reject') }}
                    </button>
                  </div>
                </div>

                @if (rejectId() === review.id) {
                  <div class="mt-2 rounded-lg border border-line bg-bg p-3">
                    <label class="block text-xs font-medium text-ink" [attr.for]="'reject-' + review.id">
                      {{ t('review.reason') }}
                    </label>
                    <textarea
                      [id]="'reject-' + review.id"
                      rows="2"
                      class="mt-1 w-full rounded-lg border border-line bg-surface px-3 py-2 text-sm text-ink focus:outline-none focus:ring-2 focus:ring-primary"
                      [ngModel]="reason()"
                      (ngModelChange)="reason.set($event)"
                    ></textarea>
                    <div class="mt-2 flex justify-end gap-2">
                      <button
                        type="button"
                        (click)="cancelReject()"
                        class="rounded-full border border-line px-3 py-1 text-[11px] font-semibold text-ink hover:bg-surface"
                      >
                        {{ t('review.cancelReject') }}
                      </button>
                      <button
                        type="button"
                        (click)="confirmReject(review.id)"
                        [disabled]="busyId() === review.id"
                        class="rounded-full bg-error px-3 py-1 text-[11px] font-semibold text-white disabled:opacity-50"
                      >
                        {{ t('review.confirmReject') }}
                      </button>
                    </div>
                  </div>
                }
              </li>
            }
          </ul>
        }
      </section>

      <section class="rounded-xl border border-line bg-surface shadow-card">
        <div class="flex items-start justify-between gap-3 border-b border-line px-4 py-3">
          <div>
            <h3 class="text-sm font-semibold text-ink">{{ t('adminDash.attention.payments') }}</h3>
            <p class="mt-0.5 text-xs text-muted">
              {{ attention().payments.length }} {{ t('adminDash.attention.waitingSuffix') }}
              @if (attention().oldestPaymentDays !== null) {
                <span> · {{ t('adminDash.attention.oldest') }} {{ attention().oldestPaymentDays }} {{ t('adminDash.attention.days') }}</span>
              }
            </p>
          </div>
          <a
            routerLink="/admin/payments"
            class="shrink-0 text-xs font-semibold text-primary hover:underline"
          >
            {{ t('adminDash.attention.openQueue') }} →
          </a>
        </div>

        @if (attention().payments.length === 0) {
          <p class="px-4 py-6 text-sm text-muted">{{ t('adminDash.attention.emptyPayments') }}</p>
        } @else {
          <ul class="divide-y divide-line">
            @for (payment of attention().payments; track payment.id) {
              <li class="px-4 py-3">
                <div class="flex flex-wrap items-baseline justify-between gap-2">
                  <p class="text-sm font-semibold text-ink">{{ amount(payment.amount) }}</p>
                  <span class="text-xs text-muted">{{ method(payment.method) }}</span>
                </div>
                <p class="mt-0.5 truncate text-xs text-muted">
                  {{ payment.buyerName }} · {{ payment.courseTitle }}
                </p>
                <p class="mt-1 text-[11px] text-muted">{{ age(payment.ageDays) }}</p>
              </li>
            }
          </ul>
          <p class="border-t border-line px-4 py-3 text-xs text-muted">
            {{ paymentsReadOnly() ? t('adminDash.attention.paymentsLaw') : t('adminDash.attention.paymentsAssistant') }}
          </p>
        }
      </section>
    </div>
  `,
})
export class AttentionInbox {
  readonly attention = input.required<AdminAttention>();
  readonly paymentsReadOnly = input(true);
  readonly changed = output<void>();

  private readonly reviewService = inject(CourseReviewService);
  private readonly lang = inject(LangService);
  private readonly toast = inject(ToastService);

  protected readonly rejectId = signal<number | null>(null);
  protected readonly reason = signal('');
  protected readonly busyId = signal<number | null>(null);

  protected t(key: string): string {
    return this.lang.t(key);
  }

  protected submitted(review: AdminPendingReview): string {
    if (review.submittedAt === null) {
      return this.t('adminDash.attention.unknownAge');
    }
    return new Date(review.submittedAt).toLocaleDateString(
      this.lang.lang() === 'fr' ? 'fr-FR' : 'en-GB'
    );
  }

  protected age(days: number | null): string {
    if (days === null) {
      return this.t('adminDash.attention.unknownAge');
    }
    return `${days} ${this.t('adminDash.attention.days')}`;
  }

  protected amount(value: number): string {
    return formatXaf(Number(value));
  }

  protected method(value: string): string {
    const key = `payments.method-${value}`;
    const label = this.t(key);
    return label === key ? value : label;
  }

  protected approve(id: number): void {
    this.busyId.set(id);
    this.reviewService.approve(id).subscribe({
      next: () => {
        this.busyId.set(null);
        this.toast.success(this.t('adminDash.review.approved'));
        this.changed.emit();
      },
      error: (err: { error?: { message?: string } }) => {
        this.busyId.set(null);
        this.toast.error(this.lang.tApiError(err?.error?.message));
      },
    });
  }

  protected startReject(id: number): void {
    this.rejectId.set(id);
    this.reason.set('');
  }

  protected cancelReject(): void {
    this.rejectId.set(null);
    this.reason.set('');
  }

  protected confirmReject(id: number): void {
    const reason = this.reason().trim();
    if (!reason) {
      this.toast.error(this.t('adminDash.review.reasonRequired'));
      return;
    }
    this.busyId.set(id);
    this.reviewService.reject(id, reason).subscribe({
      next: () => {
        this.busyId.set(null);
        this.rejectId.set(null);
        this.reason.set('');
        this.toast.success(this.t('adminDash.review.rejected'));
        this.changed.emit();
      },
      error: (err: { error?: { message?: string } }) => {
        this.busyId.set(null);
        this.toast.error(this.lang.tApiError(err?.error?.message));
      },
    });
  }
}
