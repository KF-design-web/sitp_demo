import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import {
  ClipboardList,
  CreditCard,
  LucideAngularModule,
  Ticket,
} from 'lucide-angular';
import { AdminService } from '../../admin/admin.service';
import {
  AdminOperations,
  AdminOverview,
  AdminRevenue,
  AdminRevenuePoint,
} from '../../admin/admin.models';
import { formatXaf } from '../../courses/format-xaf';
import { registerAdminI18n } from '../../core/admin-i18n';
import { LangService } from '../../core/lang.service';
import { SessionService } from '../../core/session.service';
import { AttentionInbox } from '../../ui/attention-inbox/attention-inbox';
import { ActivityRowView } from '../../ui/activity-row/activity-row';
import { CountUp } from '../../ui/count-up/count-up';
import { ErrorSlip } from '../../ui/error-slip/error-slip';
import { InfinityLoader } from '../../ui/infinity-loader/infinity-loader';

registerAdminI18n();

@Component({
  selector: 'app-admin-dashboard-page',
  imports: [
    RouterLink,
    LucideAngularModule,
    AttentionInbox,
    ActivityRowView,
    CountUp,
    ErrorSlip,
    InfinityLoader,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  styles: [`
    @keyframes revenue-grow {
      from { transform: scaleY(0.05); opacity: 0.35; }
      to { transform: scaleY(1); opacity: 1; }
    }
    .revenue-bar {
      transform-origin: bottom;
      animation: revenue-grow 520ms cubic-bezier(0.22, 0.9, 0.3, 1) both;
    }
    @media (prefers-reduced-motion: reduce) {
      .revenue-bar { animation: none; }
    }
  `],
  template: `
    <section class="mx-auto max-w-6xl">
      <header class="flex flex-wrap items-end justify-between gap-4">
        <div>
          <p class="text-xs font-semibold uppercase tracking-wide text-accent-dark">
            {{ t(isBoss() ? 'adminDash.eyebrowBoss' : 'adminDash.eyebrowOps') }}
          </p>
          <h1 class="mt-2 text-2xl font-bold text-ink">
            {{ t(isBoss() ? 'adminDash.titleBoss' : 'adminDash.titleOps') }}
          </h1>
          <p class="mt-2 max-w-2xl text-sm text-muted">
            {{ t(isBoss() ? 'adminDash.subtitleBoss' : 'adminDash.subtitleOps') }}
          </p>
        </div>
        <div class="flex flex-wrap items-center gap-2">
          @if (generatedLabel()) {
            <span class="text-xs text-muted">{{ t('adminDash.generated') }} {{ generatedLabel() }}</span>
          }
          <button
            type="button"
            (click)="load()"
            [disabled]="loading()"
            class="rounded-full border border-line bg-surface px-4 py-2 text-sm font-medium text-ink hover:bg-bg disabled:opacity-50 focus:outline-none focus:ring-2 focus:ring-primary"
          >
            {{ t('adminDash.refresh') }}
          </button>
          @if (isBoss()) {
            <details class="relative">
              <summary
                class="cursor-pointer list-none rounded-full bg-primary px-4 py-2 text-sm font-semibold text-white hover:bg-primary-dark focus:outline-none focus:ring-2 focus:ring-primary"
              >
                + {{ t('adminDash.create') }}
              </summary>
              <div class="absolute right-0 top-full z-40 mt-2 w-56 rounded-xl border border-line bg-surface p-2 shadow-card">
                <a
                  routerLink="/admin/users"
                  [queryParams]="{ create: 1 }"
                  class="block rounded-lg px-3 py-2 text-sm text-muted hover:bg-bg hover:text-ink"
                >{{ t('adminDash.createUser') }}</a>
                <a
                  routerLink="/admin/categories"
                  class="block rounded-lg px-3 py-2 text-sm text-muted hover:bg-bg hover:text-ink"
                >{{ t('adminDash.createCategory') }}</a>
                <a
                  routerLink="/admin/codes/create"
                  class="block rounded-lg px-3 py-2 text-sm text-muted hover:bg-bg hover:text-ink"
                >{{ t('adminDash.createCodes') }}</a>
              </div>
            </details>
          }
        </div>
      </header>

      @if (loading()) {
        <div class="flex justify-center py-16">
          <app-infinity-loader [label]="t('adminDash.loading')" />
        </div>
      } @else if (error()) {
        <div class="mt-6">
          <app-error-slip [message]="error()" />
          <button
            type="button"
            (click)="load()"
            class="mt-3 rounded-full border border-line bg-surface px-4 py-2 text-sm font-medium text-ink hover:bg-bg"
          >{{ t('adminDash.retry') }}</button>
        </div>
      } @else if (isBoss()) {
        @if (overview(); as o) {
          <div class="mt-6 grid gap-3 sm:grid-cols-2 lg:grid-cols-5">
            <div class="rounded-xl border border-line bg-surface p-4 shadow-card">
              <p class="text-[10px] font-semibold uppercase tracking-wide text-muted">{{ t('adminDash.kpi.collected') }}</p>
              <p class="mt-2 text-xl font-bold leading-none text-ink">
                <app-count-up [value]="o.money.collected" format="currency" [locale]="locale()" />
              </p>
              <p class="mt-2 text-xs text-muted">{{ t('adminDash.kpi.collectedHint').replace('{amount}', money(o.money.collectedLast30)) }}</p>
            </div>
            <div class="rounded-xl border border-line bg-surface p-4 shadow-card">
              <p class="text-[10px] font-semibold uppercase tracking-wide text-muted">{{ t('adminDash.kpi.awaiting') }}</p>
              <p class="mt-2 text-xl font-bold leading-none text-accent-dark">
                <app-count-up [value]="o.money.awaiting" format="currency" [locale]="locale()" />
              </p>
              <p class="mt-2 text-xs text-muted">{{ t('adminDash.kpi.awaitingHint').replace('{count}', num(o.money.pendingCount)) }}</p>
            </div>
            <div class="rounded-xl border border-line bg-surface p-4 shadow-card">
              <p class="text-[10px] font-semibold uppercase tracking-wide text-muted">{{ t('adminDash.kpi.people') }}</p>
              <p class="mt-2 text-xl font-bold leading-none text-ink">
                <app-count-up [value]="o.people.total" [locale]="locale()" />
              </p>
              <p class="mt-2 text-xs text-muted">{{ t('adminDash.kpi.peopleHint').replace('{new}', num(o.people.newLast30)).replace('{disabled}', num(o.people.disabled)) }}</p>
            </div>
            <div class="rounded-xl border border-line bg-surface p-4 shadow-card">
              <p class="text-[10px] font-semibold uppercase tracking-wide text-muted">{{ t('adminDash.kpi.catalog') }}</p>
              <p class="mt-2 text-xl font-bold leading-none text-ink">
                <app-count-up [value]="o.catalog.total" [locale]="locale()" />
              </p>
              <p class="mt-2 text-xs text-muted">{{ t('adminDash.kpi.catalogHint').replace('{approved}', num(status(o, 'APPROVED'))).replace('{pending}', num(status(o, 'PENDING'))) }}</p>
            </div>
            <div class="rounded-xl border border-line bg-surface p-4 shadow-card">
              <p class="text-[10px] font-semibold uppercase tracking-wide text-muted">{{ t('adminDash.kpi.access') }}</p>
              <p class="mt-2 text-xl font-bold leading-none text-ink">
                <app-count-up [value]="o.access.total" [locale]="locale()" />
              </p>
              <p class="mt-2 text-xs text-muted">{{ t('adminDash.kpi.accessHint').replace('{active}', num(o.access.active)).replace('{claimed}', num(o.access.claimed)) }}</p>
            </div>
          </div>

          <section class="mt-8">
            <h2 class="text-sm font-semibold uppercase tracking-wide text-muted">{{ t('adminDash.attention.title') }}</h2>
            <p class="mt-1 text-sm text-muted">{{ t('adminDash.attention.subtitle') }}</p>
            <div class="mt-3">
              <app-attention-inbox
                [attention]="o.attention"
                [paymentsReadOnly]="true"
                (changed)="load()"
              />
            </div>
          </section>

          <section class="mt-8 grid gap-4 lg:grid-cols-[1.55fr_1fr]">
            <div class="rounded-xl border border-line bg-surface p-5 shadow-card">
              <div class="flex flex-wrap items-start justify-between gap-3">
                <div>
                  <h2 class="text-sm font-semibold text-ink">{{ t('adminDash.money.title') }}</h2>
                  <p class="mt-0.5 text-xs text-muted">{{ t('adminDash.money.subtitle') }}</p>
                </div>
                <div class="flex flex-wrap items-center gap-3 text-[11px] text-muted">
                  <span class="inline-flex items-center gap-1"><span class="h-2 w-2 rounded-full bg-primary"></span>{{ t('adminDash.money.chartCollected') }}</span>
                  <span class="inline-flex items-center gap-1"><span class="h-2 w-2 rounded-full bg-accent/60"></span>{{ t('adminDash.money.chartRequested') }}</span>
                  <button
                    type="button"
                    (click)="toggleRevenueFilters()"
                    [attr.aria-expanded]="revenueFiltersOpen()"
                    class="inline-flex items-center gap-2 rounded-full border border-line bg-surface px-3 py-1.5 text-xs font-medium text-ink hover:bg-bg focus:outline-none focus:ring-2 focus:ring-primary"
                  >
                    <svg viewBox="0 0 20 20" fill="none" stroke="currentColor" stroke-width="1.6" class="h-4 w-4" aria-hidden="true">
                      <path stroke-linecap="round" stroke-linejoin="round" d="M3 5h14l-5.5 6.5V16l-3-1.5v-3L3 5Z" />
                    </svg>
                    {{ t('adminDash.revenue.filterButton') }}
                    @if (revenueActiveFilters() > 0) {
                      <span class="rounded-full bg-primary px-1.5 py-0.5 text-[10px] font-semibold leading-none text-white">
                        {{ revenueActiveFilters() }}
                      </span>
                    }
                  </button>
                </div>
              </div>

              @if (revenueFiltersOpen()) {
                <div class="mt-3 flex flex-wrap items-end gap-3 rounded-xl border border-line bg-bg/70 p-3">
                  <label class="block w-36">
                    <span class="block text-[11px] font-medium text-muted">{{ t('adminDash.revenue.period') }}</span>
                    <select
                      class="mt-1 w-full rounded-lg border border-line bg-surface px-3 py-2 text-sm text-ink focus:outline-none focus:ring-2 focus:ring-primary"
                      [value]="revenuePeriod()"
                      (change)="setRevenuePeriod($any($event.target).value)"
                    >
                      <option value="7d">{{ t('adminDash.revenue.period7') }}</option>
                      <option value="30d">{{ t('adminDash.revenue.period30') }}</option>
                      <option value="90d">{{ t('adminDash.revenue.period90') }}</option>
                      <option value="12m">{{ t('adminDash.revenue.period12m') }}</option>
                    </select>
                  </label>
                  <label class="block w-52">
                    <span class="block text-[11px] font-medium text-muted">{{ t('adminDash.revenue.course') }}</span>
                    <select
                      class="mt-1 w-full rounded-lg border border-line bg-surface px-3 py-2 text-sm text-ink focus:outline-none focus:ring-2 focus:ring-primary"
                      [value]="revenueCourseId() ?? ''"
                      (change)="setRevenueCourse($any($event.target).value)"
                    >
                      <option value="">{{ t('adminDash.revenue.allCourses') }}</option>
                      @for (option of revenue()?.courses ?? []; track option.id) {
                        <option [value]="option.id">{{ option.name }}</option>
                      }
                    </select>
                  </label>
                  <label class="block w-44">
                    <span class="block text-[11px] font-medium text-muted">{{ t('adminDash.revenue.trainer') }}</span>
                    <select
                      class="mt-1 w-full rounded-lg border border-line bg-surface px-3 py-2 text-sm text-ink focus:outline-none focus:ring-2 focus:ring-primary"
                      [value]="revenueTrainerId() ?? ''"
                      (change)="setRevenueTrainer($any($event.target).value)"
                    >
                      <option value="">{{ t('adminDash.revenue.allTrainers') }}</option>
                      @for (option of revenue()?.trainers ?? []; track option.id) {
                        <option [value]="option.id">{{ option.name }}</option>
                      }
                    </select>
                  </label>
                  <label class="block w-44">
                    <span class="block text-[11px] font-medium text-muted">{{ t('adminDash.revenue.learner') }}</span>
                    <select
                      class="mt-1 w-full rounded-lg border border-line bg-surface px-3 py-2 text-sm text-ink focus:outline-none focus:ring-2 focus:ring-primary"
                      [value]="revenueLearnerId() ?? ''"
                      (change)="setRevenueLearner($any($event.target).value)"
                    >
                      <option value="">{{ t('adminDash.revenue.allLearners') }}</option>
                      @for (option of revenue()?.learners ?? []; track option.id) {
                        <option [value]="option.id">{{ option.name }}</option>
                      }
                    </select>
                  </label>
                  @if (revenueActiveFilters() > 0) {
                    <button
                      type="button"
                      (click)="clearRevenueFilters()"
                      class="mb-0.5 rounded-full px-2 py-1 text-xs font-semibold text-primary hover:underline focus:outline-none focus:ring-2 focus:ring-primary"
                    >{{ t('adminDash.revenue.clear') }}</button>
                  }
                </div>
              }

              @if (revenueLoading()) {
                <div class="flex justify-center py-12">
                  <app-infinity-loader [label]="t('adminDash.revenue.loading')" />
                </div>
              } @else if (revenueError()) {
                <div class="mt-4"><app-error-slip [message]="revenueError()" /></div>
              } @else if (revenue(); as r) {
                <div class="mt-4 flex flex-wrap items-end justify-between gap-3">
                  <div>
                    <p class="text-[10px] font-semibold uppercase tracking-wide text-muted">{{ t('adminDash.revenue.collectedTotal') }}</p>
                    <p class="mt-1 text-2xl font-bold leading-none text-ink">
                      <app-count-up [value]="r.collected" format="currency" [locale]="locale()" />
                    </p>
                    <p class="mt-1 text-xs text-muted">
                      {{ t('adminDash.revenue.requestedTotal') }}
                      <span class="font-medium text-ink">
                        <app-count-up [value]="r.requested" format="currency" [locale]="locale()" />
                      </span>
                    </p>
                  </div>
                  <p class="text-xs text-muted">{{ revenueRange(r) }}</p>
                </div>

                <div class="mt-5 overflow-x-auto">
                  <div class="min-w-[560px]">
                    <div class="relative">
                      <div class="pointer-events-none absolute inset-x-0 top-0 flex h-40 flex-col justify-between">
                        @for (line of gridLines; track line) {
                          <div class="border-t border-line/70"></div>
                        }
                      </div>
                      <div class="relative flex h-40 items-end gap-1">
                        @for (day of r.points; track chartVersion() + day.date) {
                          <div
                            class="revenue-bar flex h-full min-w-[8px] flex-1 flex-col justify-end"
                            [style.animation-delay.ms]="$index * 8"
                            [title]="revenuePointTitle(day)"
                          >
                            <div class="flex h-full items-end justify-center gap-0.5">
                              <span class="w-1/2 rounded-t-full bg-gradient-to-t from-primary to-primary/60" [style.height.%]="bar(day.collected)"></span>
                              <span class="w-1/2 rounded-t-full bg-gradient-to-t from-accent to-accent/40" [style.height.%]="bar(day.requested)"></span>
                            </div>
                          </div>
                        }
                      </div>
                    </div>
                    <div class="relative mt-1 h-4 text-[10px] text-muted">
                      @for (tick of revenueTicks(r); track tick.index) {
                        <span
                          class="absolute whitespace-nowrap"
                          [style.left.%]="tick.left"
                          [style.transform]="tick.align === 'end' ? 'translateX(-100%)' : tick.align === 'center' ? 'translateX(-50%)' : null"
                        >{{ tick.label }}</span>
                      }
                    </div>
                  </div>
                </div>
                @if (revenueEmpty()) {
                  <p class="mt-2 text-xs text-muted">{{ t('adminDash.revenue.empty') }}</p>
                }
              }
            </div>

            <div class="rounded-xl border border-line bg-surface p-5 shadow-card">
              <h2 class="text-sm font-semibold text-ink">{{ t('adminDash.money.byMethod') }}</h2>
              @if (o.money.byMethod.length === 0) {
                <p class="mt-3 text-sm text-muted">{{ t('adminDash.money.noMethod') }}</p>
              } @else {
                <ul class="mt-4 space-y-3">
                  @for (m of o.money.byMethod; track m.method) {
                    <li>
                      <div class="flex items-baseline justify-between gap-3 text-sm">
                        <span class="text-ink">{{ method(m.method) }}</span>
                        <span class="font-semibold text-ink">{{ money(m.amount) }}</span>
                      </div>
                      <div class="mt-1 h-1.5 rounded-full bg-bg">
                        <div class="h-1.5 rounded-full bg-primary" [style.width.%]="methodWidth(m.amount)"></div>
                      </div>
                      <p class="mt-1 text-[11px] text-muted">{{ m.count }} {{ t('adminDash.money.proofs') }}</p>
                    </li>
                  }
                </ul>
              }
            </div>
          </section>

          <section class="mt-8 grid gap-4 lg:grid-cols-2">
            <div class="rounded-xl border border-line bg-surface p-5 shadow-card">
              <h2 class="text-sm font-semibold text-ink">{{ t('adminDash.catalog.title') }}</h2>
              <p class="mt-0.5 text-xs text-muted">{{ t('adminDash.catalog.subtitle') }}</p>
              <div class="mt-4 grid grid-cols-3 gap-2">
                <div class="rounded-lg bg-bg px-3 py-2">
                  <p class="text-[10px] font-semibold uppercase tracking-wide text-muted">{{ t('adminDash.catalog.approved') }}</p>
                  <p class="mt-1 text-lg font-bold text-success">{{ status(o, 'APPROVED') }}</p>
                </div>
                <div class="rounded-lg bg-bg px-3 py-2">
                  <p class="text-[10px] font-semibold uppercase tracking-wide text-muted">{{ t('adminDash.catalog.pending') }}</p>
                  <p class="mt-1 text-lg font-bold text-accent-dark">{{ status(o, 'PENDING') }}</p>
                </div>
                <div class="rounded-lg bg-bg px-3 py-2">
                  <p class="text-[10px] font-semibold uppercase tracking-wide text-muted">{{ t('adminDash.catalog.rejected') }}</p>
                  <p class="mt-1 text-lg font-bold text-error">{{ status(o, 'REJECTED') }}</p>
                </div>
              </div>
              <p class="mt-3 text-xs text-muted">
                {{ t('adminDash.catalog.uncategorised') }}: <span class="font-semibold text-ink">{{ o.catalog.uncategorised }}</span>
                <span> · </span>
                {{ t('adminDash.catalog.trainers') }}: <span class="font-semibold text-ink">{{ o.catalog.trainersWithCourses }}</span>
              </p>
            </div>

            <div class="rounded-xl border border-line bg-surface p-5 shadow-card">
              <div class="flex items-center justify-between gap-3">
                <h2 class="text-sm font-semibold text-ink">{{ t('adminDash.catalog.categories') }}</h2>
                <a routerLink="/admin/categories" class="text-xs font-semibold text-primary hover:underline">
                  {{ t('adminDash.catalog.manage') }} →
                </a>
              </div>
              @if (o.catalog.categories.length === 0) {
                <p class="mt-3 text-sm text-muted">{{ t('adminDash.catalog.noCategories') }}</p>
              } @else {
                <ul class="mt-4 space-y-3">
                  @for (category of o.catalog.categories; track category.id) {
                    <li>
                      <div class="flex items-baseline justify-between gap-3 text-sm">
                        <span class="text-ink">{{ category.name }}</span>
                        <span class="font-semibold text-ink">{{ category.courses }}</span>
                      </div>
                      <div class="mt-1 h-1.5 rounded-full bg-bg">
                        <div class="h-1.5 rounded-full bg-accent-dark" [style.width.%]="categoryWidth(category.courses)"></div>
                      </div>
                    </li>
                  }
                </ul>
              }
            </div>
          </section>

          <section class="mt-8">
            <div class="flex flex-wrap items-end justify-between gap-3">
              <div>
                <h2 class="text-sm font-semibold uppercase tracking-wide text-muted">{{ t('adminDash.trainers.title') }}</h2>
                <p class="mt-1 text-sm text-muted">{{ t('adminDash.trainers.subtitle') }}</p>
              </div>
            </div>
            @if (o.trainers.length === 0) {
              <p class="mt-3 rounded-xl border border-dashed border-line bg-surface px-4 py-6 text-sm text-muted">
                {{ t('adminDash.trainers.empty') }}
              </p>
            } @else {
              <div class="mt-3 overflow-x-auto rounded-xl border border-line bg-surface">
                <table class="w-full min-w-[560px] text-left text-sm">
                  <thead class="bg-paper text-[10px] uppercase tracking-wide text-muted">
                    <tr>
                      <th class="px-4 py-3 font-semibold">{{ t('adminDash.trainers.colName') }}</th>
                      <th class="px-4 py-3 font-semibold">{{ t('adminDash.trainers.courses') }}</th>
                      <th class="px-4 py-3 font-semibold">{{ t('adminDash.trainers.approved') }}</th>
                      <th class="px-4 py-3 font-semibold">{{ t('adminDash.trainers.learners') }}</th>
                      <th class="px-4 py-3 text-right font-semibold">{{ t('adminDash.trainers.revenue') }}</th>
                    </tr>
                  </thead>
                  <tbody class="divide-y divide-line">
                    @for (trainer of o.trainers; track trainer.trainerId) {
                      <tr class="hover:bg-paper/60">
                        <td class="px-4 py-3 font-medium text-ink">{{ trainer.name }}</td>
                        <td class="px-4 py-3 text-muted">{{ trainer.courses }}</td>
                        <td class="px-4 py-3 text-success">{{ trainer.approved }}</td>
                        <td class="px-4 py-3 text-muted">{{ trainer.learners }}</td>
                        <td class="px-4 py-3 text-right font-semibold text-ink">{{ money(trainer.revenue) }}</td>
                      </tr>
                    }
                  </tbody>
                </table>
              </div>
            }
          </section>

          <section class="mt-8">
            <div class="flex flex-wrap items-end justify-between gap-3">
              <div>
                <h2 class="text-sm font-semibold uppercase tracking-wide text-muted">{{ t('adminDash.activity.title') }}</h2>
                <p class="mt-1 text-sm text-muted">{{ t('adminDash.activity.subtitle') }}</p>
              </div>
              <a routerLink="/admin/activity" class="text-xs font-semibold text-primary hover:underline">
                {{ t('adminDash.activity.open') }} →
              </a>
            </div>
            @if (o.recentActivity.length === 0) {
              <p class="mt-3 rounded-xl border border-dashed border-line bg-surface px-4 py-6 text-sm text-muted">
                {{ t('adminDash.activity.empty') }}
              </p>
            } @else {
              <div class="mt-3 divide-y divide-line rounded-xl border border-line bg-surface shadow-card">
                @for (row of o.recentActivity; track $index) {
                  <app-activity-row [row]="row" />
                }
              </div>
            }
          </section>

          <section class="mt-8 rounded-xl border border-dashed border-line bg-surface p-5">
            <div class="flex flex-wrap items-center gap-2">
              <span class="rounded-full bg-paper px-2 py-0.5 text-[10px] font-semibold uppercase tracking-wide text-muted">R8</span>
              <h2 class="text-sm font-semibold text-ink">{{ t('adminDash.r8.title') }}</h2>
            </div>
            <p class="mt-2 max-w-3xl text-sm text-muted">{{ t('adminDash.r8.text') }}</p>
            <div class="mt-4 grid grid-cols-2 gap-2 sm:grid-cols-4">
              @for (item of r8; track item) {
                <div class="rounded-lg border border-line bg-bg px-3 py-2">
                  <p class="text-xs text-muted">{{ t(item) }}</p>
                  <p class="mt-1 text-[10px] font-semibold uppercase tracking-wide text-muted">— {{ t('adminDash.r8.badge') }}</p>
                </div>
              }
            </div>
          </section>
        }
      } @else {
        @if (operations(); as o) {
          <div class="mt-6 grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
            <a routerLink="/admin/courses/review" class="rounded-xl border border-line bg-surface p-4 shadow-card hover:border-primary">
              <p class="text-[10px] font-semibold uppercase tracking-wide text-muted">{{ t('adminDash.ops.reviews') }}</p>
              <p class="mt-2 text-xl font-bold leading-none text-accent-dark">{{ o.pendingReviews }}</p>
              <p class="mt-2 text-xs text-muted">{{ t('adminDash.ops.reviewHint') }}</p>
            </a>
            <a routerLink="/admin/payments" class="rounded-xl border border-line bg-surface p-4 shadow-card hover:border-primary">
              <p class="text-[10px] font-semibold uppercase tracking-wide text-muted">{{ t('adminDash.ops.payments') }}</p>
              <p class="mt-2 text-xl font-bold leading-none text-accent-dark">{{ o.pendingPayments }}</p>
              <p class="mt-2 text-xs text-muted">{{ t('adminDash.ops.paymentHint') }}</p>
            </a>
            <a routerLink="/admin/codes" class="rounded-xl border border-line bg-surface p-4 shadow-card hover:border-primary">
              <p class="text-[10px] font-semibold uppercase tracking-wide text-muted">{{ t('adminDash.ops.codes') }}</p>
              <p class="mt-2 text-xl font-bold leading-none text-ink">{{ o.activeCodes }}</p>
              <p class="mt-2 text-xs text-muted">{{ t('adminDash.ops.codesHint') }}</p>
            </a>
            <div class="rounded-xl border border-line bg-surface p-4 shadow-card">
              <p class="text-[10px] font-semibold uppercase tracking-wide text-muted">{{ t('adminDash.ops.courses') }}</p>
              <p class="mt-2 text-xl font-bold leading-none text-ink">{{ o.totalCourses }}</p>
              <p class="mt-2 text-xs text-muted">{{ t('adminDash.ops.coursesHint') }}</p>
            </div>
          </div>

          <section class="mt-8">
            <h2 class="text-sm font-semibold uppercase tracking-wide text-muted">{{ t('adminDash.ops.quick') }}</h2>
            <div class="mt-3 grid gap-3 sm:grid-cols-3">
              <a routerLink="/admin/courses/review" class="group rounded-xl border border-line bg-surface p-4 shadow-card hover:border-primary">
                <span class="flex h-9 w-9 items-center justify-center rounded-lg bg-primary-soft text-primary">
                  <lucide-icon [img]="ClipboardList" [size]="18" />
                </span>
                <p class="mt-3 text-sm font-semibold text-ink group-hover:text-primary">{{ t('adminDash.ops.reviewQueue') }}</p>
                <p class="mt-1 text-xs text-muted">{{ t('adminDash.ops.reviewHint') }}</p>
              </a>
              <a routerLink="/admin/payments" class="group rounded-xl border border-line bg-surface p-4 shadow-card hover:border-primary">
                <span class="flex h-9 w-9 items-center justify-center rounded-lg bg-primary-soft text-primary">
                  <lucide-icon [img]="CreditCard" [size]="18" />
                </span>
                <p class="mt-3 text-sm font-semibold text-ink group-hover:text-primary">{{ t('adminDash.ops.paymentQueue') }}</p>
                <p class="mt-1 text-xs text-muted">{{ t('adminDash.ops.paymentHint') }}</p>
              </a>
              <a routerLink="/admin/codes/create" class="group rounded-xl border border-line bg-surface p-4 shadow-card hover:border-primary">
                <span class="flex h-9 w-9 items-center justify-center rounded-lg bg-primary-soft text-primary">
                  <lucide-icon [img]="Ticket" [size]="18" />
                </span>
                <p class="mt-3 text-sm font-semibold text-ink group-hover:text-primary">{{ t('adminDash.ops.createCodes') }}</p>
                <p class="mt-1 text-xs text-muted">{{ t('adminDash.ops.codesHint') }}</p>
              </a>
            </div>
          </section>

          <section class="mt-8">
            <h2 class="text-sm font-semibold uppercase tracking-wide text-muted">{{ t('adminDash.attention.title') }}</h2>
            <p class="mt-1 text-sm text-muted">{{ t('adminDash.attention.subtitle') }}</p>
            <div class="mt-3">
              <app-attention-inbox
                [attention]="o.attention"
                [paymentsReadOnly]="false"
                (changed)="load()"
              />
            </div>
          </section>

          <section class="mt-8">
            <div class="flex flex-wrap items-end justify-between gap-3">
              <div>
                <h2 class="text-sm font-semibold uppercase tracking-wide text-muted">{{ t('adminDash.activity.title') }}</h2>
                <p class="mt-1 text-sm text-muted">{{ t('adminDash.activity.subtitle') }}</p>
              </div>
            </div>
            @if (o.recentActivity.length === 0) {
              <p class="mt-3 rounded-xl border border-dashed border-line bg-surface px-4 py-6 text-sm text-muted">
                {{ t('adminDash.activity.empty') }}
              </p>
            } @else {
              <div class="mt-3 divide-y divide-line rounded-xl border border-line bg-surface shadow-card">
                @for (row of o.recentActivity; track $index) {
                  <app-activity-row [row]="row" />
                }
              </div>
            }
          </section>

          <section class="mt-8 rounded-xl border border-dashed border-line bg-surface p-5">
            <div class="flex flex-wrap items-center gap-2">
              <span class="rounded-full bg-paper px-2 py-0.5 text-[10px] font-semibold uppercase tracking-wide text-muted">R8</span>
              <h2 class="text-sm font-semibold text-ink">{{ t('adminDash.r8.title') }}</h2>
            </div>
            <p class="mt-2 max-w-3xl text-sm text-muted">{{ t('adminDash.r8.text') }}</p>
            <div class="mt-4 grid grid-cols-2 gap-2 sm:grid-cols-4">
              @for (item of r8; track item) {
                <div class="rounded-lg border border-line bg-bg px-3 py-2">
                  <p class="text-xs text-muted">{{ t(item) }}</p>
                  <p class="mt-1 text-[10px] font-semibold uppercase tracking-wide text-muted">— {{ t('adminDash.r8.badge') }}</p>
                </div>
              }
            </div>
          </section>
        }
      }
    </section>
  `,
})
export class AdminDashboardPage {
  private readonly admin = inject(AdminService);
  private readonly lang = inject(LangService);
  private readonly session = inject(SessionService);

  protected readonly isBoss = computed(() => this.session.user()?.role === 'BOSS');
  protected readonly loading = signal(true);
  protected readonly error = signal('');
  protected readonly overview = signal<AdminOverview | null>(null);
  protected readonly operations = signal<AdminOperations | null>(null);

  protected readonly revenue = signal<AdminRevenue | null>(null);
  protected readonly revenueLoading = signal(true);
  protected readonly revenueError = signal('');
  protected readonly revenueFiltersOpen = signal(false);
  protected readonly revenuePeriod = signal('30d');
  protected readonly revenueCourseId = signal<number | null>(null);
  protected readonly revenueTrainerId = signal<number | null>(null);
  protected readonly revenueLearnerId = signal<number | null>(null);
  protected readonly chartVersion = signal(0);
  protected readonly gridLines = [0, 1, 2, 3];
  protected readonly locale = computed(() => this.lang.lang() === 'fr' ? 'fr-FR' : 'en-GB');

  protected readonly r8 = [
    'adminDash.r8.tests',
    'adminDash.r8.certificates',
    'adminDash.r8.progress',
    'adminDash.r8.complaints',
  ];

  protected readonly generatedLabel = computed(() => {
    const at = this.isBoss()
      ? this.overview()?.generatedAt ?? null
      : this.operations()?.generatedAt ?? null;
    if (!at) {
      return '';
    }
    return new Date(at).toLocaleTimeString(
      this.lang.lang() === 'fr' ? 'fr-FR' : 'en-GB',
      { hour: '2-digit', minute: '2-digit' }
    );
  });

  private readonly revenueMax = computed(() => {
    const points = this.revenue()?.points ?? [];
    return Math.max(1, ...points.map((point) => Math.max(point.collected, point.requested)));
  });

  protected readonly revenueActiveFilters = computed(() => {
    let count = this.revenuePeriod() === '30d' ? 0 : 1;
    if (this.revenueCourseId() !== null) count++;
    if (this.revenueTrainerId() !== null) count++;
    if (this.revenueLearnerId() !== null) count++;
    return count;
  });

  protected readonly revenueEmpty = computed(() => {
    const revenue = this.revenue();
    return revenue !== null && revenue.collected === 0 && revenue.requested === 0;
  });

  private readonly methodMax = computed(() => {
    const methods = this.overview()?.money.byMethod ?? [];
    return Math.max(1, ...methods.map((method) => method.amount));
  });

  private readonly categoryMax = computed(() => {
    const categories = this.overview()?.catalog.categories ?? [];
    return Math.max(1, ...categories.map((category) => category.courses));
  });

  protected readonly ClipboardList = ClipboardList;
  protected readonly CreditCard = CreditCard;
  protected readonly Ticket = Ticket;

  constructor() {
    this.load();
  }

  protected load(): void {
    this.loading.set(true);
    this.error.set('');

    if (this.isBoss()) {
      this.admin.overview().subscribe({
        next: (data) => {
          this.overview.set(data);
          this.loading.set(false);
        },
        error: (err: { error?: { message?: string } }) => {
          this.error.set(this.lang.tApiError(err?.error?.message));
          this.loading.set(false);
        },
      });
      this.loadRevenue();
      return;
    }

    this.admin.operations().subscribe({
      next: (data) => {
        this.operations.set(data);
        this.loading.set(false);
      },
      error: (err: { error?: { message?: string } }) => {
        this.error.set(this.lang.tApiError(err?.error?.message));
        this.loading.set(false);
      },
    });
  }

  private loadRevenue(): void {
    this.revenueLoading.set(true);
    this.revenueError.set('');
    this.admin.revenue({
      period: this.revenuePeriod(),
      courseId: this.revenueCourseId(),
      trainerId: this.revenueTrainerId(),
      learnerId: this.revenueLearnerId(),
    }).subscribe({
      next: (data) => {
        this.revenue.set(data);
        this.chartVersion.update((version) => version + 1);
        this.revenueLoading.set(false);
      },
      error: (err: { error?: { message?: string } }) => {
        this.revenueError.set(this.lang.tApiError(err?.error?.message));
        this.revenueLoading.set(false);
      },
    });
  }

  protected toggleRevenueFilters(): void {
    this.revenueFiltersOpen.update((open) => !open);
  }

  protected setRevenuePeriod(period: string): void {
    this.revenuePeriod.set(period);
    this.loadRevenue();
  }

  protected setRevenueCourse(raw: string): void {
    this.revenueCourseId.set(raw === '' ? null : Number(raw));
    this.loadRevenue();
  }

  protected setRevenueTrainer(raw: string): void {
    this.revenueTrainerId.set(raw === '' ? null : Number(raw));
    this.loadRevenue();
  }

  protected setRevenueLearner(raw: string): void {
    this.revenueLearnerId.set(raw === '' ? null : Number(raw));
    this.loadRevenue();
  }

  protected clearRevenueFilters(): void {
    this.revenuePeriod.set('30d');
    this.revenueCourseId.set(null);
    this.revenueTrainerId.set(null);
    this.revenueLearnerId.set(null);
    this.loadRevenue();
  }

  protected t(key: string): string {
    return this.lang.t(key);
  }

  protected money(value: number): string {
    return formatXaf(Number(value ?? 0));
  }

  protected num(value: number): string {
    return Number(value ?? 0).toLocaleString(this.lang.lang() === 'fr' ? 'fr-FR' : 'en-GB');
  }

  protected status(overview: AdminOverview, key: string): number {
    return overview.catalog.byStatus[key] ?? 0;
  }

  protected bar(value: number): number {
    if (value <= 0) {
      return 0;
    }
    return Math.max(4, Math.round((value / this.revenueMax()) * 100));
  }

  protected methodWidth(value: number): number {
    if (value <= 0) {
      return 0;
    }
    return Math.max(4, Math.round((value / this.methodMax()) * 100));
  }

  protected categoryWidth(value: number): number {
    if (value <= 0) {
      return 0;
    }
    return Math.max(4, Math.round((value / this.categoryMax()) * 100));
  }

  protected revenuePointLabel(date: string | undefined, granularity: 'DAY' | 'MONTH'): string {
    if (!date) {
      return '';
    }
    return new Date(`${date}T00:00:00`).toLocaleDateString(
      this.locale(),
      granularity === 'MONTH'
        ? { month: 'short', year: 'numeric' }
        : { day: '2-digit', month: 'short' }
    );
  }

  protected revenueRange(revenue: AdminRevenue): string {
    return `${this.revenuePointLabel(revenue.from, 'DAY')} — ${this.revenuePointLabel(revenue.to, 'DAY')}`;
  }

  protected revenuePointTitle(point: AdminRevenuePoint): string {
    return `${this.revenueExactDate(point.date)} · ${this.t('adminDash.money.chartCollected')} ${this.money(point.collected)} · ${this.t('adminDash.money.chartRequested')} ${this.money(point.requested)}`;
  }

  protected revenueTicks(revenue: AdminRevenue): {
    index: number;
    label: string;
    left: number;
    align: 'start' | 'center' | 'end';
  }[] {
    const points = revenue.points;
    const count = points.length;
    if (count === 0) {
      return [];
    }
    const maxTicks = count <= 7 ? count : 6;
    const indices: number[] = [];
    for (let i = 0; i < maxTicks; i++) {
      const index = Math.round((i * (count - 1)) / Math.max(1, maxTicks - 1));
      if (!indices.includes(index)) {
        indices.push(index);
      }
    }
    return indices.map((index, position) => ({
      index,
      label: this.revenueTickLabel(points[index].date, revenue.granularity),
      left: count === 1 ? 0 : (index / (count - 1)) * 100,
      align: position === 0 ? 'start' : position === indices.length - 1 ? 'end' : 'center',
    }));
  }

  protected revenueTickLabel(date: string | undefined, granularity: 'DAY' | 'MONTH'): string {
    if (!date) {
      return '';
    }
    return new Date(`${date}T00:00:00`).toLocaleDateString(
      this.locale(),
      granularity === 'MONTH'
        ? { month: 'short', year: 'numeric' }
        : { day: '2-digit', month: 'short', year: 'numeric' }
    );
  }

  protected revenueExactDate(date: string | undefined): string {
    if (!date) {
      return '';
    }
    return new Date(`${date}T00:00:00`).toLocaleDateString(this.locale(), {
      day: '2-digit',
      month: 'short',
      year: 'numeric',
    });
  }

  protected method(value: string): string {
    const key = `payments.method-${value}`;
    const label = this.t(key);
    return label === key ? value : label;
  }
}
