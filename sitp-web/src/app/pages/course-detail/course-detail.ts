
import {
  ChangeDetectionStrategy,
  Component,
  computed,
  inject,
  signal,
} from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { CourseService } from '../../courses/courses.service';
import { ChapterSummary, CourseDetail } from '../../courses/courses.models';
import { formatXaf } from '../../courses/format-xaf';
import { youtubeThumbnailUrl } from '../../core/video-thumbnail';
import { CodesService } from '../../codes/codes.service';
import { RedeemConfirmation } from '../../codes/codes.models';
import { PaymentsService } from '../../payments/payments.service';
import { PaymentMethodOption } from '../../payments/payments.models';
import { SessionService } from '../../core/session.service';
import { ErrorSlip } from '../../ui/error-slip/error-slip';
import { Button } from '../../ui/button/button';
import { InfinityLoader } from '../../ui/infinity-loader/infinity-loader';
import { LangService } from '../../core/lang.service';
import { ToastService } from '../../core/toast.service';

@Component({
  selector: 'app-course-detail-page',
  imports: [ErrorSlip, Button, InfinityLoader, RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="mx-auto max-w-4xl px-8 py-8">
      @if (course() === null && !notFound() && !error() && !locked() && confirmation() === null) {
        <div class="h-10 w-2/3 animate-pulse rounded-xl bg-line"></div>
        <div class="mt-4 h-6 w-1/3 animate-pulse rounded-xl bg-line"></div>
        <div class="mt-6">
          <app-infinity-loader [label]="t('detail.loading')" />
        </div>
        <div class="mt-8 space-y-3">
          @for (s of skeletons; track s) {
            <div class="flex h-20 items-center gap-4">
              <div class="h-14 w-24 animate-pulse rounded-xl bg-line"></div>
              <div class="h-6 flex-1 animate-pulse rounded-xl bg-line"></div>
            </div>
          }
        </div>
      } @else if (notFound()) {
        <div class="mx-auto mt-8 max-w-md rounded-xl border border-line bg-surface p-8 text-center shadow-card">
          <h1 class="text-lg font-semibold text-ink">{{ t('detail.not-found-title') }}</h1>
          <p class="mt-2 text-sm text-muted">{{ t('detail.not-found-text') }}</p>
          <div class="mt-6">
            <app-button variant="secondary" (click)="backToCourses()">
              {{ t('detail.back-to-courses') }}
            </app-button>
          </div>
        </div>
      } @else if (error()) {
        <h2 class="text-lg font-semibold text-ink">{{ t('detail.error-title') }}</h2>
        <div class="mt-6">
          <app-error-slip [message]="t('error.unreachable')" />
        </div>
        <div class="mt-4 max-w-xs">
          <app-button variant="secondary" (click)="load()">
            {{ t('detail.retry') }}
          </app-button>
        </div>
      } @else if (confirmation() !== null) {
        <div class="mx-auto mt-8 max-w-md rounded-xl border border-line bg-surface p-8 text-center shadow-card">
          <div class="mx-auto flex h-12 w-12 items-center justify-center rounded-full bg-primary-soft">
            <svg viewBox="0 0 24 24" class="h-6 w-6 text-primary" fill="currentColor" aria-hidden="true">
              <path d="M9 16.2l-3.5-3.5 1.4-1.4L9 13.4l8.1-8.1 1.4 1.4z" />
            </svg>
          </div>
          <h1 class="mt-4 text-lg font-semibold text-ink">{{ t('codes.redeemed-title') }}</h1>
          <p class="mt-2 text-sm text-muted">
            {{ t('codes.redeemed-text') }}
            <span class="font-semibold text-ink">{{ tText(confirmation()!.courseTitle) }}</span>
          </p>
          <p class="mt-1 text-sm text-muted">{{ accessUntilText(confirmation()!.accessUntil) }}</p>
          <div class="mt-6">
            <app-button (click)="openTheCourse()">
              {{ t('codes.redeemed-open') }}
            </app-button>
          </div>
        </div>
      } @else if (locked()) {
        <div class="mx-auto mt-8 max-w-md rounded-xl border border-line bg-surface p-8 shadow-card">
          <h1 class="text-lg font-semibold text-ink">{{ t('codes.locked-title') }}</h1>
          <p class="mt-2 text-sm text-muted">{{ t('codes.locked-text') }}</p>

          @if (isOutsider()) {
            @if (paidSent()) {
              <div class="mt-6 rounded-xl border border-line bg-bg p-4 text-center">
                <h2 class="text-base font-semibold text-ink">{{ t('payments.pane-sent-title') }}</h2>
                <p class="mt-2 text-sm text-muted">{{ t('payments.pane-sent-text') }}</p>
              </div>
            } @else {
              <div class="mt-6 rounded-xl border border-line bg-bg p-4">
                <h2 class="text-base font-semibold text-ink">{{ t('payments.pane-title') }}</h2>
                <p class="mt-2 text-sm text-muted">{{ t('payments.pane-text') }}</p>

                <div class="mt-4 grid grid-cols-1 gap-4 sm:grid-cols-2">
                  <div>
                    <label class="block text-sm font-medium text-ink" for="pane-method">
                      {{ t('payments.pane-method-label') }}
                    </label>
                    <select
                      id="pane-method"
                      class="mt-2 w-full rounded-xl border border-line bg-surface px-4 py-3 text-base text-ink focus:outline-none focus:ring-2 focus:ring-primary"
                      [value]="paneMethod()"
                      (change)="onPaneMethodChange($event)"
                    >
                      <option value="">{{ t('payments.pane-method-placeholder') }}</option>
                      @for (method of paymentMethods(); track method.value) {
                        <option [value]="method.value">{{ t('payments.method-' + method.value) }}</option>
                      }
                    </select>
                  </div>
                  <div>
                    <label class="block text-sm font-medium text-ink" for="pane-amount">
                      {{ t('payments.pane-amount-label') }}
                    </label>
                    <input
                      id="pane-amount"
                      type="number"
                      min="0"
                      class="mt-2 w-full rounded-xl border border-line bg-surface px-4 py-3 text-base text-ink focus:outline-none focus:ring-2 focus:ring-primary"
                      [value]="paneAmount()"
                      (input)="onPaneAmountInput($event)"
                    />
                  </div>
                </div>

                @if (referenceRequired()) {
                  <div class="mt-4">
                    <label class="block text-sm font-medium text-ink" for="pane-reference">
                      {{ t('payments.pane-reference-label') }}
                    </label>
                    <input
                      id="pane-reference"
                      type="text"
                      class="mt-2 w-full rounded-xl border border-line bg-surface px-4 py-3 text-base text-ink focus:outline-none focus:ring-2 focus:ring-primary"
                      [value]="paneReference()"
                      (input)="onPaneReferenceInput($event)"
                    />
                    <p class="mt-1 text-xs text-muted">{{ t('payments.pane-reference-hint') }}</p>
                  </div>
                }

                <label class="mt-4 inline-block cursor-pointer rounded-xl border border-line bg-surface px-4 py-2 text-sm font-medium text-ink hover:border-primary focus-within:outline-none focus-within:ring-2 focus-within:ring-primary">
                  {{ t('payments.pane-receipt-choose') }}
                  <input type="file" class="hidden" (change)="onPaneReceiptInput($event)" />
                </label>
                @if (paneReceipt() !== null) {
                  <p class="mt-2 text-xs text-muted">{{ paneReceipt()!.name }}</p>
                }

                @if (paneError()) {
                  <div class="mt-3">
                    <app-error-slip [message]="paneError()" />
                  </div>
                }

                <div class="mt-4">
                  <app-button
                    type="button"
                    [loading]="paneSubmitting()"
                    [loadingLabel]="t('payments.pane-submitting')"
                    (click)="submitProof()"
                  >
                    {{ t('payments.pane-submit') }}
                  </app-button>
                </div>
              </div>
            }
            <p class="mt-6 text-center text-xs uppercase text-muted">{{ t('payments.pane-redeem-divider') }}</p>
          }

          <label class="mt-6 block text-sm font-medium text-ink" for="redeem-code">
            {{ t('codes.redeem-label') }}
          </label>
          <input
            id="redeem-code"
            type="text"
            [placeholder]="t('codes.redeem-placeholder')"
            class="mt-2 w-full rounded-xl border border-line bg-bg px-4 py-3 font-mono text-base uppercase text-ink focus:outline-none focus:ring-2 focus:ring-primary"
            [value]="redeemCode()"
            (input)="onRedeemCodeInput($event)"
          />
          @if (redeemError()) {
            <div class="mt-3">
              <app-error-slip [message]="redeemError()" />
            </div>
          }
          <div class="mt-4">
            <app-button
              type="button"
              [loading]="redeeming()"
              [loadingLabel]="t('codes.redeem-loading')"
              (click)="redeem()"
            >
              {{ t('codes.redeem-submit') }}
            </app-button>
          </div>

          <div class="mt-6">
            <app-button variant="secondary" (click)="backToCourses()">
              {{ t('detail.back-to-courses') }}
            </app-button>
          </div>
        </div>
      } @else if (course() !== null) {
        <button
          type="button"
          (click)="backToCourses()"
          class="text-sm font-medium text-muted hover:text-ink hover:underline focus:outline-none"
        >
          ← {{ t('detail.back-to-courses') }}
        </button>

        <h1 class="mt-4 text-[28px] font-bold text-ink">{{ tText(course()!.title) }}</h1>
        <p class="mt-2 whitespace-pre-line text-base text-muted">{{ tText(course()!.description) }}</p>
        <div class="mt-4 flex flex-wrap items-center gap-3">
          <span
            class="inline-flex items-center rounded-full border px-3 py-1 text-sm font-medium"
            [class]="course()!.targetAudience === 'INTERN'
              ? 'border-primary bg-primary-soft text-primary'
              : 'border-line bg-bg text-muted'"
          >
            {{ t('courses.audience-' + course()!.targetAudience) }}
          </span>
          @if (course()!.priceVisible && course()!.price != null) {
            <span class="text-lg font-bold text-primary">{{ formatXaf(course()!.price!) }}</span>
          }
        </div>

        <h2 class="mt-10 text-xl font-semibold text-ink">{{ t('detail.chapters-heading') }}</h2>
        <ol class="mt-4 space-y-3">
          @for (chapter of course()!.chapters; track chapter.id) {
            <li>
              <a
                [routerLink]="['/learn', course()!.id, chapter.id]"
                class="flex items-center gap-4 rounded-xl border border-line bg-surface p-4 shadow-card transition hover:border-primary"
              >
                <span class="w-8 text-center text-lg font-bold text-primary">{{ chapter.position }}</span>
                <div class="relative h-14 w-24 shrink-0 overflow-hidden rounded-lg bg-gradient-to-br from-primary-soft to-line">
                  @if (chapterThumbnail(chapter) && !thumbFailed().has(chapter.id)) {
                    <img
                      [src]="chapterThumbnail(chapter)"
                      [alt]="tText(chapter.title)"
                      class="h-full w-full object-cover"
                      (error)="failThumbnail(chapter.id)"
                    />
                  } @else {
                    <div class="absolute inset-0 flex items-center justify-center">
                      <svg viewBox="0 0 24 24" class="h-6 w-6 text-primary" fill="currentColor" aria-hidden="true">
                        <path d="M8 5v14l11-7z" />
                      </svg>
                    </div>
                  }
                </div>
                <span class="flex-1 font-medium text-ink">{{ tText(chapter.title) || t('detail.chapter-fallback-title') }}</span>
                <span class="text-sm font-semibold text-primary">▶</span>
              </a>
            </li>
          }
        </ol>
        @if (course()!.chapters.length > 0) {
          <div class="mt-6">
            <a
              [routerLink]="['/learn', course()!.id, course()!.chapters[0].id]"
              class="inline-flex items-center rounded-xl bg-primary px-5 py-3 text-sm font-semibold text-white hover:bg-primary-dark"
            >
              {{ t('detail.start-learning') }}
            </a>
          </div>
        }
      }
    </section>
  `,
})
export class CourseDetailPage {
  private courseService = inject(CourseService);
  private codesService = inject(CodesService);
  private paymentsService = inject(PaymentsService);
  private langService = inject(LangService);
  private toast = inject(ToastService);
  private session = inject(SessionService);
  private route = inject(ActivatedRoute);
  private router = inject(Router);

  readonly course = signal<CourseDetail | null>(null);
  readonly notFound = signal(false);
  readonly error = signal(false);
  readonly locked = signal(false);
  readonly confirmation = signal<RedeemConfirmation | null>(null);
  readonly redeemCode = signal('');
  readonly redeeming = signal(false);
  readonly redeemError = signal('');

  readonly paidSent = signal(false);
  readonly paymentMethods = signal<PaymentMethodOption[]>([]);
  readonly paneMethod = signal('');
  readonly paneReference = signal('');
  readonly paneAmount = signal('');
  readonly paneReceipt = signal<File | null>(null);
  readonly paneSubmitting = signal(false);
  readonly paneError = signal('');

  readonly referenceRequired = computed(() => {
    const option = this.paymentMethods().find((m) => m.value === this.paneMethod());
    return option?.referenceRequired ?? false;
  });

  readonly skeletons = [1, 2, 3, 4];

  chapterThumbnail(chapter: ChapterSummary): string {
    return (chapter.thumbnailUrl ?? '').trim() || youtubeThumbnailUrl(chapter.videoUrl);
  }

  readonly thumbFailed = signal<Set<number>>(new Set());

  failThumbnail(chapterId: number): void {
    this.thumbFailed.update((current) => new Set(current).add(chapterId));
  }

  private readonly courseId = computed(() =>
    Number(this.route.snapshot.paramMap.get('id')),
  );

  constructor() {
    this.load();
  }

  load(): void {
    this.error.set(false);
    this.notFound.set(false);
    this.locked.set(false);
    this.course.set(null);

    this.courseService.getById(this.courseId()).subscribe({
      next: (card) => this.course.set(card),
      error: (err: { status?: number }) => {
        if (err?.status === 404) {
          this.notFound.set(true);
        } else if (err?.status === 401) {
          this.router.navigate(['/login'], { queryParams: { from: 'detail' } });
        } else if (err?.status === 403) {
          this.locked.set(true);
          this.primePaidPane();
          this.loadPaymentMethods();
        } else {
          this.error.set(true);
        }
      },
    });
  }

  isOutsider(): boolean {
    const u = this.session.user();
    return u !== null && u.accountType === 'OUTSIDER';
  }

  primePaidPane(): void {
    this.courseService.getAll().subscribe({
      next: (list) => {
        const row = list.find((c) => c.id === this.courseId());
        if (row && row.priceVisible && row.price != null && this.paneAmount() === '') {
          this.paneAmount.set(String(row.price));
        }
      },
    });
  }

  loadPaymentMethods(): void {
    this.paymentsService.methods().subscribe({
      next: (list) => this.paymentMethods.set(list),
      error: () => this.paymentMethods.set([]),
    });
  }

  onRedeemCodeInput(event: Event): void {
    this.redeemCode.set((event.target as HTMLInputElement).value);
  }

  onPaneMethodChange(event: Event): void {
    this.paneMethod.set((event.target as HTMLSelectElement).value);
  }

  onPaneReferenceInput(event: Event): void {
    this.paneReference.set((event.target as HTMLInputElement).value);
  }

  onPaneAmountInput(event: Event): void {
    this.paneAmount.set((event.target as HTMLInputElement).value);
  }

  onPaneReceiptInput(event: Event): void {
    this.paneReceipt.set((event.target as HTMLInputElement).files?.[0] ?? null);
  }

  submitProof(): void {
    const amount = this.paneAmount().trim();
    const method = this.paneMethod().trim();
    const reference = this.paneReference().trim();
    const receipt = this.paneReceipt();
    this.paneError.set('');
    if (!amount) {
      this.paneError.set(this.t('payments.pane-required-amount'));
      return;
    }
    if (!method) {
      this.paneError.set(this.t('payments.pane-required-method'));
      return;
    }
    if (this.referenceRequired() && !reference) {
      this.paneError.set(this.t('payments.pane-required-reference'));
      return;
    }
    if (receipt === null) {
      this.paneError.set(this.t('payments.pane-required-file'));
      return;
    }

    this.paneSubmitting.set(true);
    this.paymentsService.submit(this.courseId(), amount, method, reference, receipt).subscribe({
      next: () => {
        this.paneSubmitting.set(false);
        this.paidSent.set(true);
        this.toast.success(this.t('toast.proofSubmitted'));
      },
      error: (err: { status?: number; error?: { message?: string } }) => {
        this.paneSubmitting.set(false);
        const apiMsg = err?.error?.message;
        this.paneError.set(
          err?.status === 401
            ? this.t('detail.login-notice')
            : apiMsg
              ? this.tApiError(apiMsg)
              : this.t('error.unreachable'),
        );
      },
    });
  }

  redeem(): void {
    const code = this.redeemCode().trim();
    if (!code) {
      this.redeemError.set(this.t('codes.redeem-required'));
      return;
    }

    this.redeemError.set('');
    this.redeeming.set(true);
    this.codesService.redeem(code).subscribe({
      next: (card) => {
        this.redeeming.set(false);
        this.locked.set(false);
        this.error.set(false);
        this.notFound.set(false);
        this.confirmation.set(card);
      },
      error: (err: { status?: number; error?: { message?: string } }) => {
        this.redeeming.set(false);
        const apiMsg = err?.error?.message;
        this.redeemError.set(
          err?.status === 409
            ? (apiMsg ? this.tApiError(apiMsg) : this.t('error.400-code'))
            : err?.status === 401
              ? this.t('detail.login-notice')
              : this.t('error.unreachable'),
        );
      },
    });
  }

  openTheCourse(): void {
    this.confirmation.set(null);
    this.redeemCode.set('');
    this.redeemError.set('');
    this.load();
  }

  backToCourses(): void {
    this.router.navigate(['/courses']);
  }

  readonly formatXaf = formatXaf;

  t(key: string): string {
    return this.langService.t(key);
  }

  tApiError(msg?: string): string {
    return this.langService.tApiError(msg);
  }

  accessUntilText(accessUntil: string): string {
    if (accessUntil === 'lifetime') {
      return this.t('codes.access-lifetime');
    }
    const match = accessUntil.match(/^(\d+) days left$/);
    if (match) {
      return this.t('codes.access-days').replace('{{days}}', match[1]);
    }
    return accessUntil;
  }

  tText(en: string): string {
    return this.langService.tText(en);
  }
}
