
import {
  ChangeDetectionStrategy,
  Component,
  computed,
  ElementRef,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { DomSanitizer, SafeResourceUrl } from '@angular/platform-browser';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { CourseService } from '../../courses/courses.service';
import { ChapterSummary, CourseDetail, CategoryRef } from '../../courses/courses.models';
import { CourseRatingService, CourseRatingSummary } from '../../courses/course-rating.service';
import { formatXaf } from '../../courses/format-xaf';
import { youtubeThumbnailUrl } from '../../core/video-thumbnail';
import { parseVideoEmbed } from '../../core/video-embed';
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
import { CrumbLabelService } from '../../core/crumb-label.service';

interface PlayerEmbed {
  kind: 'iframe' | 'video' | 'none';
  src: SafeResourceUrl | null;
}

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
        @if (course()!.trainerId && course()!.trainerName) {
          <p class="mt-2 text-sm text-muted">
            {{ t('detail.trainer') }}
            <a
              [routerLink]="['/trainer', course()!.trainerId]"
              class="font-semibold text-primary hover:underline"
            >
              {{ course()!.trainerName }}
            </a>
          </p>
        }
        <div class="mt-4 flex flex-wrap items-center gap-3">
          @if (course()!.category; as category) {
            <a
              [routerLink]="['/categories', category.slug]"
              class="inline-flex items-center rounded-full border border-line bg-bg px-3 py-1 text-sm font-medium text-muted hover:border-primary hover:text-primary"
            >
              {{ categoryLabel(category) }}
            </a>
          }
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

        <section class="mt-6 rounded-xl border border-line bg-surface p-4 shadow-card">
          <div class="flex flex-wrap items-center justify-between gap-3">
            <div>
              <h2 class="text-sm font-semibold text-ink">{{ t('rating.heading') }}</h2>
              <p class="mt-1 text-xs text-muted">
                @if (rating(); as summary) {
                  @if (summary.count > 0) {
                    <span class="font-semibold text-ink">{{ summary.average.toFixed(1) }}</span>
                    / 5 · {{ summary.count }}
                    {{ summary.count === 1 ? t('rating.one') : t('rating.many') }}
                  } @else {
                    {{ t('rating.none') }}
                  }
                } @else {
                  {{ t('rating.loading') }}
                }
              </p>
            </div>
            <div class="flex items-center gap-1" role="group" [attr.aria-label]="t('rating.heading')">
              @for (star of [1, 2, 3, 4, 5]; track star) {
                <button
                  type="button"
                  class="rounded-full p-1 text-2xl leading-none transition hover:scale-110 focus:outline-none focus:ring-2 focus:ring-primary"
                  [class]="star <= ratingStars() ? 'text-amber-400' : 'text-line'"
                  [attr.aria-label]="star + ' / 5'"
                  [attr.aria-pressed]="star === ratingStars()"
                  (click)="setRatingStars(star)"
                >★</button>
              }
            </div>
          </div>

          <div class="mt-3 flex flex-col gap-2 sm:flex-row sm:items-center">
            <input
              type="text"
              maxlength="1000"
              class="w-full rounded-full border border-line bg-bg px-4 py-2 text-sm text-ink focus:border-primary focus:outline-none focus:ring-2 focus:ring-primary/20"
              [placeholder]="t('rating.commentPlaceholder')"
              [value]="ratingComment()"
              (input)="onRatingCommentInput($event)"
            />
            <app-button type="button" compact [loading]="ratingSaving()" (click)="submitRating()">
              {{ t('rating.submit') }}
            </app-button>
          </div>
          @if (ratingError()) {
            <p class="mt-2 text-xs text-red-600">{{ ratingError() }}</p>
          }
          @if (ratingSaved()) {
            <p class="mt-2 text-xs text-green-700">{{ t('rating.saved') }}</p>
          }
        </section>

        @if (selectedChapter(); as active) {
          <section
            #playerShell
            class="mt-8 overflow-hidden rounded-xl border border-line bg-surface shadow-card"
          >
            <div class="flex flex-wrap items-center justify-between gap-3 border-b border-line px-4 py-3">
              <div class="min-w-0">
                <p class="text-[11px] font-semibold uppercase tracking-wide text-muted">{{ t('detail.now-playing') }}</p>
                <h2 class="truncate text-sm font-semibold text-ink">
                  {{ tText(active.title) || t('detail.chapter-fallback-title') }}
                </h2>
              </div>
              <a
                [routerLink]="['/learn', course()!.id, active.id]"
                class="shrink-0 rounded-full border border-line px-3 py-1.5 text-xs font-semibold text-ink hover:border-primary hover:text-primary"
              >
                {{ t('detail.open-classroom') }}
              </a>
            </div>
            @if (playerEmbed().kind === 'iframe') {
              <iframe
                class="aspect-video w-full bg-black"
                [src]="playerEmbed().src"
                title="episode player"
                allow="autoplay; encrypted-media; picture-in-picture; fullscreen"
                allowfullscreen
              ></iframe>
            } @else if (playerEmbed().kind === 'video') {
              <video class="aspect-video w-full bg-black" [src]="playerEmbed().src" controls></video>
            } @else {
              <div class="flex aspect-video items-center justify-center bg-black/90 px-6 text-center text-sm text-white/70">
                {{ t('learn.no-video') }}
              </div>
            }
          </section>
        }

        <h2 class="mt-10 text-xl font-semibold text-ink">{{ t('detail.chapters-heading') }}</h2>
        <ol class="mt-4 space-y-3">
          @for (chapter of course()!.chapters; track chapter.id) {
            <li class="flex items-center gap-2">
              <a
                [routerLink]="['/learn', course()!.id, chapter.id]"
                class="flex flex-1 items-center gap-4 rounded-xl border border-line bg-surface p-4 shadow-card transition hover:border-primary"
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
                @if (!hasVideo(chapter)) {
                  <span class="text-xs text-muted">{{ t('detail.no-video') }}</span>
                }
              </a>
              @if (hasVideo(chapter)) {
                <button
                  type="button"
                  class="shrink-0 px-2 text-lg font-semibold text-primary hover:text-primary-dark"
                  [attr.aria-label]="t('detail.play')"
                  [title]="t('detail.play')"
                  (click)="selectChapter(chapter)"
                >
                  ▶
                </button>
              }
            </li>
          }
        </ol>
      }
    </section>
  `,
})
export class CourseDetailPage {
  private courseService = inject(CourseService);
  private ratingService = inject(CourseRatingService);
  private codesService = inject(CodesService);
  private paymentsService = inject(PaymentsService);
  private langService = inject(LangService);
  private toast = inject(ToastService);
  private session = inject(SessionService);
  private route = inject(ActivatedRoute);
  private router = inject(Router);
  private sanitizer = inject(DomSanitizer);
  private crumbLabels = inject(CrumbLabelService);

  readonly course = signal<CourseDetail | null>(null);
  readonly selectedChapter = signal<ChapterSummary | null>(null);

  private readonly playerShell = viewChild<ElementRef<HTMLElement>>('playerShell');

  readonly playerEmbed = computed<PlayerEmbed>(() => {
    const embed = parseVideoEmbed(this.selectedChapter()?.videoUrl);
    if (embed.kind === 'none') {
      return { kind: 'none', src: null };
    }
    return {
      kind: embed.kind === 'direct' ? 'video' : 'iframe',
      src: this.sanitizer.bypassSecurityTrustResourceUrl(embed.src),
    };
  });
  readonly notFound = signal(false);
  readonly error = signal(false);
  readonly locked = signal(false);
  readonly rating = signal<CourseRatingSummary | null>(null);
  readonly ratingStars = signal(0);
  readonly ratingComment = signal('');
  readonly ratingSaving = signal(false);
  readonly ratingError = signal('');
  readonly ratingSaved = signal(false);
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

  hasVideo(chapter: ChapterSummary): boolean {
    return parseVideoEmbed(chapter.videoUrl).kind !== 'none';
  }

  selectChapter(chapter: ChapterSummary): void {
    this.selectedChapter.set(chapter);
    this.playerShell()?.nativeElement.scrollIntoView({ behavior: 'smooth', block: 'center' });
  }

  readonly thumbFailed = signal<Set<number>>(new Set());

  failThumbnail(chapterId: number): void {
    this.thumbFailed.update((current) => new Set(current).add(chapterId));
  }

  setRatingStars(stars: number): void {
    this.ratingStars.set(stars);
    this.ratingSaved.set(false);
    this.ratingError.set('');
  }

  onRatingCommentInput(event: Event): void {
    this.ratingComment.set((event.target as HTMLInputElement).value);
    this.ratingSaved.set(false);
  }

  submitRating(): void {
    const course = this.course();
    if (!course) {
      return;
    }
    const stars = this.ratingStars();
    this.ratingError.set('');
    this.ratingSaved.set(false);
    if (stars < 1) {
      this.ratingError.set(this.t('rating.choose'));
      return;
    }

    this.ratingSaving.set(true);
    this.ratingService.rate(course.id, stars, this.ratingComment()).subscribe({
      next: (summary) => {
        this.rating.set(summary);
        this.ratingStars.set(summary.myStars ?? stars);
        this.ratingComment.set(summary.myComment ?? '');
        this.ratingSaving.set(false);
        this.ratingSaved.set(true);
        this.toast.success(this.t('rating.saved'));
      },
      error: (err) => {
        this.ratingSaving.set(false);
        this.ratingError.set(this.langService.tApiError(err?.error?.message));
      },
    });
  }

  private loadRating(courseId: number): void {
    this.rating.set(null);
    this.ratingService.get(courseId).subscribe({
      next: (summary) => {
        this.rating.set(summary);
        this.ratingStars.set(summary.myStars ?? 0);
        this.ratingComment.set(summary.myComment ?? '');
      },
      error: () => this.rating.set(null),
    });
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
    this.selectedChapter.set(null);
    this.rating.set(null);
    this.ratingStars.set(0);
    this.ratingComment.set('');
    this.ratingError.set('');
    this.ratingSaved.set(false);

    this.courseService.getById(this.courseId()).subscribe({
      next: (card) => {
        this.course.set(card);
        this.crumbLabels.set('/courses/' + card.id, card.title);
        this.selectedChapter.set(
          card.chapters.find((chapter) => parseVideoEmbed(chapter.videoUrl).kind !== 'none')
            ?? card.chapters[0]
            ?? null,
        );
        this.loadRating(card.id);
      },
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

  categoryLabel(category: CategoryRef): string {
    return this.langService.lang() === 'fr' && category.nameFr ? category.nameFr : category.name;
  }
}
