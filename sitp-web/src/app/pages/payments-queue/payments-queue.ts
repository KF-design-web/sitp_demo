import {
  ChangeDetectionStrategy,
  Component,
  computed,
  inject,
  signal,
} from '@angular/core';
import { PaymentsService } from '../../payments/payments.service';
import { PaymentMethodOption, PaymentProofRow } from '../../payments/payments.models';
import { formatXaf } from '../../courses/format-xaf';
import { ErrorSlip } from '../../ui/error-slip/error-slip';
import { Button } from '../../ui/button/button';
import { ConfirmModal } from '../../ui/confirm-modal/confirm-modal';
import { LangService } from '../../core/lang.service';
import { ToastService } from '../../core/toast.service';
import { SessionService } from '../../core/session.service';

type Verdict = 'approve' | 'reject';
type StatusFilter = '' | PaymentProofRow['status'];

import { InfinityLoader } from '../../ui/infinity-loader/infinity-loader';

@Component({
  selector: 'app-payments-queue-page',
  imports: [ErrorSlip, Button, ConfirmModal, InfinityLoader],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="mx-auto max-w-5xl px-8 py-8">
      <h1 class="text-[28px] font-bold text-ink">{{ t('payments.heading') }}</h1>
      <p class="mt-2 text-sm text-muted">{{ t('payments.subtitle') }}</p>

      @if (!canView()) {
        <div class="mx-auto mt-8 max-w-md rounded-xl border border-line bg-surface p-8 text-center shadow-card">
          <h2 class="text-lg font-semibold text-ink">{{ t('payments.denied-title') }}</h2>
          <p class="mt-2 text-sm text-muted">{{ t('payments.denied-text') }}</p>
        </div>
      } @else {
        @if (error()) {
          <div class="mt-8">
            <app-error-slip [message]="error()" />
          </div>
          <div class="mt-4 max-w-xs">
            <app-button variant="secondary" (click)="load()">
              {{ t('courses.retry') }}
            </app-button>
          </div>
        }

        @if (loading()) {
          <div class="mt-8">
            <app-infinity-loader [label]="t('payments.loading')" />
          </div>
        }

        @if (!loading() && !error()) {
          @if (rows().length === 0) {
            <div class="mx-auto mt-8 max-w-md rounded-xl border border-line bg-surface p-8 text-center shadow-card">
              <h2 class="text-lg font-semibold text-ink">{{ t('payments.empty-title') }}</h2>
              <p class="mt-2 text-sm text-muted">{{ t('payments.empty-text') }}</p>
            </div>
          } @else {
            <div class="mt-8 flex flex-wrap items-center justify-between gap-3">
              <p class="text-sm text-muted">
                {{ rows().length }} {{ t('payments.count-suffix') }}
                <span class="mx-1">·</span>
                <span class="font-medium text-accent-dark">
                  {{ pendingCount() }} {{ t('payments.pending-suffix') }}
                </span>
              </p>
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
                {{ t('payments.filter-button') }}
                @if (activeFilters() > 0) {
                  <span class="rounded-full bg-primary px-1.5 py-0.5 text-[10px] font-semibold leading-none text-white">
                    {{ activeFilters() }}
                  </span>
                }
              </button>
            </div>

            @if (filtersOpen()) {
              <div class="mt-3 flex flex-wrap items-end gap-3 rounded-xl border border-line bg-surface p-3 shadow-card">
                <label class="block w-44">
                  <span class="block text-xs font-medium text-ink">{{ t('payments.filter-status') }}</span>
                  <select
                    class="mt-1 w-full rounded-lg border border-line bg-bg px-3 py-2 text-sm text-ink focus:outline-none focus:ring-2 focus:ring-primary"
                    [value]="statusFilter()"
                    (change)="onStatusFilterChange($event)"
                  >
                    <option value="">{{ t('payments.filter-all-statuses') }}</option>
                    <option value="PENDING">{{ t('payments.status-PENDING') }}</option>
                    <option value="APPROVED">{{ t('payments.status-APPROVED') }}</option>
                    <option value="REJECTED">{{ t('payments.status-REJECTED') }}</option>
                  </select>
                </label>
                <label class="block w-52">
                  <span class="block text-xs font-medium text-ink">{{ t('payments.filter-method') }}</span>
                  <select
                    class="mt-1 w-full rounded-lg border border-line bg-bg px-3 py-2 text-sm text-ink focus:outline-none focus:ring-2 focus:ring-primary"
                    [value]="methodFilter()"
                    (change)="onMethodFilterChange($event)"
                  >
                    <option value="">{{ t('payments.filter-all-methods') }}</option>
                    @for (method of methods(); track method.value) {
                      <option [value]="method.value">{{ t('payments.method-' + method.value) }}</option>
                    }
                  </select>
                </label>
                @if (activeFilters() > 0) {
                  <button
                    type="button"
                    (click)="clearFilters()"
                    class="mb-0.5 text-sm font-medium text-primary underline-offset-4 hover:underline focus:outline-none focus:ring-2 focus:ring-primary"
                  >
                    {{ t('payments.filter-clear') }}
                  </button>
                }
              </div>
            }

            @if (verdictError() !== '') {
              <div class="mt-4">
                <app-error-slip [message]="verdictError()" />
              </div>
            }

            @if (filtered().length === 0) {
              <p class="mt-6 text-sm text-muted">{{ t('payments.empty-filtered') }}</p>
            } @else {
              <ul class="mt-4 space-y-3">
                @for (row of filtered(); track row.id) {
                  <li class="rounded-xl border border-line bg-surface p-6 shadow-card">
                    <div class="flex flex-wrap items-start justify-between gap-4">
                      <div>
                        <p class="text-sm font-semibold text-ink">{{ row.uploaderName }}</p>
                        <p class="text-xs text-muted">{{ row.uploaderUsername }}</p>
                      </div>
                      <div class="flex items-center gap-3">
                        <span [class]="statusClass(row.status)">
                          {{ t('payments.status-' + row.status) }}
                        </span>
                        <span class="text-xs text-muted">{{ formatDate(row.createdAt) }}</span>
                      </div>
                    </div>

                    <div class="mt-4 grid grid-cols-2 gap-4 sm:grid-cols-4">
                      <div>
                        <p class="text-xs uppercase text-muted">{{ t('payments.col-course') }}</p>
                        <p class="mt-1 text-sm font-medium text-ink">{{ tText(row.courseTitle) }}</p>
                      </div>
                      <div>
                        <p class="text-xs uppercase text-muted">{{ t('payments.col-method') }}</p>
                        <p class="mt-1 text-sm font-medium text-ink">{{ methodLabel(row.paymentMethod) }}</p>
                        @if (row.transactionReference) {
                          <p class="mt-1 text-xs text-muted">
                            {{ t('payments.col-reference') }}: {{ row.transactionReference }}
                          </p>
                        }
                      </div>
                      <div>
                        <p class="text-xs uppercase text-muted">{{ t('payments.col-amount') }}</p>
                        <p class="mt-1 text-sm font-bold text-primary">{{ formatXaf(row.amount) }}</p>
                      </div>
                      <div>
                        <p class="text-xs uppercase text-muted">{{ t('payments.col-receipt') }}</p>
                        <a
                          [href]="paymentsService.receiptUrl(row.id)"
                          target="_blank"
                          rel="noopener"
                          class="mt-1 inline-block text-sm font-medium text-primary hover:underline focus:outline-none focus:ring-2 focus:ring-primary"
                        >
                          {{ t('payments.view-receipt') }}
                        </a>
                      </div>
                    </div>

                    @if (row.decidedAt) {
                      <p class="mt-3 text-xs text-muted">
                        {{ t('payments.decided-on') }} {{ formatDate(row.decidedAt) }}
                      </p>
                    }

                    @if (row.status === 'PENDING' && isAssistant()) {
                      <div class="mt-4 flex items-center gap-2">
                        <app-button
                          variant="primary"
                          compact
                          [disabled]="decidingId() !== null"
                          (click)="openAsk(row.id, 'approve')"
                        >
                          {{ t('payments.approve') }}
                        </app-button>
                        <app-button
                          variant="secondary"
                          compact
                          [disabled]="decidingId() !== null"
                          (click)="openAsk(row.id, 'reject')"
                        >
                          {{ t('payments.reject') }}
                        </app-button>
                      </div>
                    }
                  </li>
                }
              </ul>
            }
          }
        }

        @if (ask() !== null) {
          <app-confirm-modal
            [title]="ask()!.verdict === 'approve'
              ? t('payments.approve-confirm-title')
              : t('payments.reject-confirm-title')"
            [text]="ask()!.verdict === 'approve'
              ? t('payments.approve-confirm-text')
              : t('payments.reject-confirm-text')"
            [confirmLabel]="t('payments.confirm-go')"
            [cancelLabel]="t('payments.confirm-cancel')"
            (confirm)="decide()"
            (cancel)="closeAsk()"
          />
        }
      }
    </section>
  `,
})
export class PaymentsQueuePage {
  readonly paymentsService = inject(PaymentsService);
  private langService = inject(LangService);
  private toast = inject(ToastService);
  private session = inject(SessionService);

  readonly rows = signal<PaymentProofRow[]>([]);
  readonly methods = signal<PaymentMethodOption[]>([]);
  readonly filtersOpen = signal(false);
  readonly statusFilter = signal<StatusFilter>('');
  readonly methodFilter = signal('');
  readonly loading = signal(true);
  readonly error = signal('');
  readonly ask = signal<{ id: number; verdict: Verdict } | null>(null);
  readonly decidingId = signal<number | null>(null);
  readonly verdictError = signal('');

  readonly pendingCount = computed(
    () => this.rows().filter((row) => row.status === 'PENDING').length,
  );

  readonly activeFilters = computed(
    () => (this.statusFilter() === '' ? 0 : 1) + (this.methodFilter() === '' ? 0 : 1),
  );

  readonly filtered = computed(() => {
    const status = this.statusFilter();
    const method = this.methodFilter();
    const option = this.methods().find((m) => m.value === method);
    const label = option === undefined ? '' : option.label.trim().toLowerCase();
    const rows = this.rows()
      .filter((row) => status === '' || row.status === status)
      .filter(
        (row) => method === '' || (row.paymentMethod ?? '').trim().toLowerCase() === label,
      );
    return [...rows].sort((a, b) => {
      const rankA = a.status === 'PENDING' ? 0 : 1;
      const rankB = b.status === 'PENDING' ? 0 : 1;
      if (rankA !== rankB) {
        return rankA - rankB;
      }
      return (b.createdAt ?? '').localeCompare(a.createdAt ?? '');
    });
  });

  constructor() {
    this.loadMethods();
    this.load();
  }

  loadMethods(): void {
    this.paymentsService.methods().subscribe({
      next: (list) => this.methods.set(list),
      error: () => this.methods.set([]),
    });
  }

  toggleFilters(): void {
    this.filtersOpen.update((open) => !open);
  }

  onStatusFilterChange(event: Event): void {
    this.statusFilter.set((event.target as HTMLSelectElement).value as StatusFilter);
  }

  onMethodFilterChange(event: Event): void {
    this.methodFilter.set((event.target as HTMLSelectElement).value);
  }

  clearFilters(): void {
    this.statusFilter.set('');
    this.methodFilter.set('');
  }

  methodLabel(label: string): string {
    const key = (label ?? '').trim().toLowerCase();
    const option = this.methods().find((m) => m.label.trim().toLowerCase() === key);
    return option ? this.t('payments.method-' + option.value) : label;
  }

  statusClass(status: PaymentProofRow['status']): string {
    if (status === 'APPROVED') {
      return 'inline-flex items-center rounded-full border border-success bg-success/10 px-3 py-1 text-xs font-medium text-success';
    }
    if (status === 'REJECTED') {
      return 'inline-flex items-center rounded-full border border-error bg-error-soft px-3 py-1 text-xs font-medium text-error';
    }
    return 'inline-flex items-center rounded-full border border-accent bg-accent-soft px-3 py-1 text-xs font-medium text-accent-dark';
  }

  canView(): boolean {
    const u = this.session.user();
    return u !== null && (u.role === 'ADMIN_ASSISTANT' || u.role === 'BOSS');
  }

  isAssistant(): boolean {
    const u = this.session.user();
    return u !== null && u.role === 'ADMIN_ASSISTANT';
  }

  load(): void {
    this.error.set('');
    this.loading.set(true);
    this.paymentsService.history().subscribe({
      next: (rows) => {
        this.rows.set(rows);
        this.loading.set(false);
      },
      error: (err: { status?: number }) => {
        this.loading.set(false);
        this.error.set(
          err?.status === 403
            ? this.t('error.403-access')
            : this.t('error.unreachable'),
        );
      },
    });
  }

  openAsk(id: number, verdict: Verdict): void {
    this.verdictError.set('');
    this.ask.set({ id, verdict });
  }

  closeAsk(): void {
    this.ask.set(null);
  }

  decide(): void {
    const ask = this.ask();
    if (ask === null) {
      return;
    }
    this.decidingId.set(ask.id);
    this.verdictError.set('');
    const call = ask.verdict === 'approve'
      ? this.paymentsService.approve(ask.id)
      : this.paymentsService.reject(ask.id);
    call.subscribe({
      next: () => {
        this.decidingId.set(null);
        this.ask.set(null);
        this.toast.success(
          this.t(ask.verdict === 'approve' ? 'toast.paymentApproved' : 'toast.paymentRejected'),
        );
        this.load();
      },
      error: (err: { error?: { message?: string } }) => {
        this.decidingId.set(null);
        this.ask.set(null);
        this.verdictError.set(this.langService.tApiError(err?.error?.message));
      },
    });
  }

  formatDate(iso: string | null | undefined): string {
    if (!iso) {
      return '';
    }
    const d = new Date(iso);
    return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(
      d.getDate(),
    ).padStart(2, '0')}`;
  }

  readonly formatXaf = formatXaf;

  tText(en: string): string {
    return this.langService.tText(en);
  }

  t(key: string): string {
    return this.langService.t(key);
  }
}
