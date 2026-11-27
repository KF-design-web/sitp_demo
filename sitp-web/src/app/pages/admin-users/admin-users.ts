import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { AdminService } from '../../admin/admin.service';
import { AdminUserPage, AdminUserRow } from '../../admin/admin.models';
import { registerAdminI18n } from '../../core/admin-i18n';
import { LangService } from '../../core/lang.service';
import { SessionService } from '../../core/session.service';
import { ToastService } from '../../core/toast.service';
import { ErrorSlip } from '../../ui/error-slip/error-slip';
import { InfinityLoader } from '../../ui/infinity-loader/infinity-loader';

registerAdminI18n();

type StatusFilter = '' | 'true' | 'false';

@Component({
  selector: 'app-admin-users-page',
  imports: [ErrorSlip, InfinityLoader],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="mx-auto max-w-6xl">
      <header class="flex flex-wrap items-end justify-between gap-3">
        <div>
          <p class="text-xs font-semibold uppercase tracking-wide text-accent-dark">
            {{ t('adminUsers.eyebrow') }}
          </p>
          <h1 class="mt-2 text-2xl font-bold text-ink">{{ t('adminUsers.heading') }}</h1>
          <p class="mt-2 max-w-2xl text-sm text-muted">
            {{ t(isBoss() ? 'adminUsers.subtitleBoss' : 'adminUsers.subtitleAssistant') }}
          </p>
        </div>
        <div class="flex flex-wrap items-center gap-2">
          @if (isBoss()) {
            <button
              type="button"
              (click)="toggleCreate()"
              class="rounded-full bg-primary px-4 py-2 text-sm font-semibold text-white shadow-button hover:bg-primary-dark focus:outline-none focus:ring-2 focus:ring-primary"
            >+ {{ t('adminUsers.addUser') }}</button>
          }
          <button
            type="button"
            (click)="toggleFilters()"
            [attr.aria-expanded]="filtersOpen()"
            class="inline-flex items-center gap-2 rounded-full border border-line bg-surface px-4 py-2 text-sm font-medium text-ink hover:bg-bg focus:outline-none focus:ring-2 focus:ring-primary"
          >
            <svg viewBox="0 0 20 20" fill="none" stroke="currentColor" stroke-width="1.6" class="h-4 w-4" aria-hidden="true">
              <path stroke-linecap="round" stroke-linejoin="round" d="M3 5h14l-5.5 6.5V16l-3-1.5v-3L3 5Z" />
            </svg>
            {{ t('adminUsers.filterButton') }}
            @if (activeFilters() > 0) {
              <span class="rounded-full bg-primary px-1.5 py-0.5 text-[10px] font-semibold leading-none text-white">
                {{ activeFilters() }}
              </span>
            }
          </button>
        </div>
      </header>

      @if (isBoss() && createOpen()) {
        <section class="mt-4 rounded-xl border border-line bg-surface p-4 shadow-card">
          <div class="flex flex-wrap items-start justify-between gap-3">
            <div>
              <h2 class="text-sm font-semibold text-ink">{{ t('adminUsers.createTitle') }}</h2>
              <p class="mt-1 text-xs text-muted">{{ t('adminUsers.createText') }}</p>
            </div>
            <button
              type="button"
              (click)="closeCreate()"
              class="rounded-full border border-line px-3 py-1.5 text-xs font-medium text-muted hover:bg-bg focus:outline-none focus:ring-2 focus:ring-primary"
            >{{ t('adminUsers.cancel') }}</button>
          </div>

          <div class="mt-3 grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
            <label class="block">
              <span class="block text-xs font-medium text-ink">{{ t('adminUsers.firstName') }}</span>
              <input
                type="text"
                class="mt-1 w-full rounded-lg border border-line bg-bg px-3 py-2 text-sm text-ink focus:outline-none focus:ring-2 focus:ring-primary"
                [value]="newFirstName()"
                (input)="newFirstName.set(value($event))"
              />
            </label>
            <label class="block">
              <span class="block text-xs font-medium text-ink">{{ t('adminUsers.lastName') }}</span>
              <input
                type="text"
                class="mt-1 w-full rounded-lg border border-line bg-bg px-3 py-2 text-sm text-ink focus:outline-none focus:ring-2 focus:ring-primary"
                [value]="newLastName()"
                (input)="newLastName.set(value($event))"
              />
            </label>
            <label class="block">
              <span class="block text-xs font-medium text-ink">{{ t('adminUsers.username') }}</span>
              <input
                type="text"
                class="mt-1 w-full rounded-lg border border-line bg-bg px-3 py-2 text-sm text-ink focus:outline-none focus:ring-2 focus:ring-primary"
                [value]="newUsername()"
                (input)="newUsername.set(value($event))"
              />
            </label>
            <label class="block">
              <span class="block text-xs font-medium text-ink">{{ t('adminUsers.email') }}</span>
              <input
                type="email"
                class="mt-1 w-full rounded-lg border border-line bg-bg px-3 py-2 text-sm text-ink focus:outline-none focus:ring-2 focus:ring-primary"
                [value]="newEmail()"
                (input)="newEmail.set(value($event))"
              />
            </label>
            <label class="block">
              <span class="block text-xs font-medium text-ink">{{ t('adminUsers.password') }}</span>
              <input
                type="password"
                class="mt-1 w-full rounded-lg border border-line bg-bg px-3 py-2 text-sm text-ink focus:outline-none focus:ring-2 focus:ring-primary"
                [value]="newPassword()"
                (input)="newPassword.set(value($event))"
              />
            </label>
            <label class="block">
              <span class="block text-xs font-medium text-ink">{{ t('adminUsers.role') }}</span>
              <select
                class="mt-1 w-full rounded-lg border border-line bg-bg px-3 py-2 text-sm text-ink focus:outline-none focus:ring-2 focus:ring-primary"
                [value]="newRole()"
                (change)="newRole.set($any($event.target).value)"
              >
                <option value="TRAINEE">{{ t('role.TRAINEE') }}</option>
                <option value="TRAINER">{{ t('role.TRAINER') }}</option>
                <option value="ADMIN_ASSISTANT">{{ t('role.ADMIN_ASSISTANT') }}</option>
                <option value="BOSS">{{ t('role.BOSS') }}</option>
              </select>
            </label>
            <label class="block">
              <span class="block text-xs font-medium text-ink">{{ t('adminUsers.accountType') }}</span>
              <select
                class="mt-1 w-full rounded-lg border border-line bg-bg px-3 py-2 text-sm text-ink focus:outline-none focus:ring-2 focus:ring-primary"
                [value]="newAccountType()"
                (change)="newAccountType.set($any($event.target).value)"
              >
                <option value="INTERN">{{ t('accountType.INTERN') }}</option>
                <option value="OUTSIDER">{{ t('accountType.OUTSIDER') }}</option>
              </select>
            </label>
            <div class="flex items-end gap-2">
              <button
                type="button"
                (click)="create()"
                [disabled]="creating() || !canCreate()"
                class="rounded-full bg-primary px-4 py-2 text-sm font-semibold text-white hover:bg-primary-dark disabled:cursor-not-allowed disabled:opacity-50 focus:outline-none focus:ring-2 focus:ring-primary"
              >{{ creating() ? t('adminUsers.creating') : t('adminUsers.create') }}</button>
              <button
                type="button"
                (click)="closeCreate()"
                class="rounded-full border border-line px-4 py-2 text-sm font-medium text-ink hover:bg-bg focus:outline-none focus:ring-2 focus:ring-primary"
              >{{ t('adminUsers.cancel') }}</button>
            </div>
          </div>
        </section>
      }

      @if (filtersOpen()) {
        <div class="mt-4 rounded-xl border border-line bg-surface p-3 shadow-card">
          <div class="grid gap-3 sm:grid-cols-2 lg:grid-cols-7">
            <label class="block lg:col-span-2">
              <span class="block text-xs font-medium text-ink">{{ t('adminUsers.search') }}</span>
              <input
                type="search"
                class="mt-1 w-full rounded-lg border border-line bg-bg px-3 py-2 text-sm text-ink focus:outline-none focus:ring-2 focus:ring-primary"
                [value]="search()"
                (input)="search.set(value($event))"
                [placeholder]="t('adminUsers.searchPlaceholder')"
              />
            </label>
            <label class="block">
              <span class="block text-xs font-medium text-ink">{{ t('adminUsers.role') }}</span>
              <select
                class="mt-1 w-full rounded-lg border border-line bg-bg px-3 py-2 text-sm text-ink focus:outline-none focus:ring-2 focus:ring-primary"
                [value]="role()"
                (change)="role.set($any($event.target).value)"
              >
                <option value="">{{ t('adminUsers.allRoles') }}</option>
                <option value="BOSS">{{ t('role.BOSS') }}</option>
                <option value="ADMIN_ASSISTANT">{{ t('role.ADMIN_ASSISTANT') }}</option>
                <option value="TRAINER">{{ t('role.TRAINER') }}</option>
                <option value="TRAINEE">{{ t('role.TRAINEE') }}</option>
              </select>
            </label>
            <label class="block">
              <span class="block text-xs font-medium text-ink">{{ t('adminUsers.accountType') }}</span>
              <select
                class="mt-1 w-full rounded-lg border border-line bg-bg px-3 py-2 text-sm text-ink focus:outline-none focus:ring-2 focus:ring-primary"
                [value]="accountType()"
                (change)="accountType.set($any($event.target).value)"
              >
                <option value="">{{ t('adminUsers.allTypes') }}</option>
                <option value="INTERN">{{ t('accountType.INTERN') }}</option>
                <option value="OUTSIDER">{{ t('accountType.OUTSIDER') }}</option>
              </select>
            </label>
            <label class="block">
              <span class="block text-xs font-medium text-ink">{{ t('adminUsers.status') }}</span>
              <select
                class="mt-1 w-full rounded-lg border border-line bg-bg px-3 py-2 text-sm text-ink focus:outline-none focus:ring-2 focus:ring-primary"
                [value]="status()"
                (change)="status.set($any($event.target).value)"
              >
                <option value="">{{ t('adminUsers.allStatuses') }}</option>
                <option value="true">{{ t('adminUsers.enabled') }}</option>
                <option value="false">{{ t('adminUsers.disabled') }}</option>
              </select>
            </label>
            <div class="flex flex-wrap items-end gap-2 lg:col-span-2">
              <button
                type="button"
                (click)="applyFilters()"
                class="rounded-full bg-primary px-4 py-2 text-sm font-semibold text-white hover:bg-primary-dark focus:outline-none focus:ring-2 focus:ring-primary"
              >{{ t('adminUsers.apply') }}</button>
              <button
                type="button"
                (click)="clearFilters()"
                class="rounded-full border border-line px-4 py-2 text-sm font-medium text-ink hover:bg-bg focus:outline-none focus:ring-2 focus:ring-primary"
              >{{ t('adminUsers.clear') }}</button>
            </div>
          </div>
        </div>
      }

      <div class="mt-4">
        <app-error-slip [message]="error()" />
      </div>

      @if (loading()) {
        <div class="flex justify-center py-16">
          <app-infinity-loader [label]="t('adminUsers.loading')" />
        </div>
      } @else if (page(); as p) {
        <div class="mt-4 flex flex-wrap items-center justify-between gap-2">
          <p class="text-sm text-muted">{{ t('adminUsers.count').replace('{count}', p.total.toString()) }}</p>
          @if (p.totalPages > 1) {
            <span class="text-xs text-muted">
              {{ t('adminUsers.page').replace('{page}', (p.page + 1).toString()).replace('{total}', totalPages(p).toString()) }}
            </span>
          }
        </div>

        @if (p.items.length === 0) {
          <p class="mt-3 rounded-xl border border-dashed border-line bg-surface px-4 py-8 text-sm text-muted">
            {{ t('adminUsers.empty') }}
          </p>
        } @else {
          <div class="mt-3 overflow-x-auto rounded-xl border border-line bg-surface">
            <table class="w-full min-w-[900px] text-left text-sm">
              <thead class="bg-paper text-[10px] uppercase tracking-wide text-muted">
                <tr>
                  <th class="px-4 py-3 font-semibold">{{ t('adminUsers.col-user') }}</th>
                  <th class="px-4 py-3 font-semibold">{{ t('adminUsers.col-role') }}</th>
                  <th class="px-4 py-3 font-semibold">{{ t('adminUsers.col-type') }}</th>
                  <th class="px-4 py-3 font-semibold">{{ t('adminUsers.col-status') }}</th>
                  <th class="px-4 py-3 font-semibold">{{ t('adminUsers.col-created') }}</th>
                  @if (isBoss()) {
                    <th class="px-4 py-3 text-right font-semibold">{{ t('adminUsers.actions') }}</th>
                  }
                </tr>
              </thead>
              <tbody class="divide-y divide-line">
                @for (user of p.items; track user.id) {
                  <tr class="hover:bg-paper/60">
                    <td class="px-4 py-3">
                      <div class="flex items-center gap-2">
                        <span class="flex h-8 w-8 shrink-0 items-center justify-center rounded-full bg-primary-soft text-xs font-bold uppercase text-primary">
                          {{ initials(user) }}
                        </span>
                        <div class="min-w-0">
                          <p class="truncate font-medium text-ink">{{ user.fullName || user.username }}</p>
                          <p class="truncate text-xs text-muted">{{ user.email }}</p>
                        </div>
                      </div>
                    </td>
                    <td class="px-4 py-3">
                      <span class="rounded-full bg-paper px-2 py-0.5 text-[11px] font-semibold text-ink">{{ roleLabel(user.role) }}</span>
                    </td>
                    <td class="px-4 py-3 text-muted">{{ accountLabel(user.accountType) }}</td>
                    <td class="px-4 py-3">
                      @if (user.enabled) {
                        <span class="rounded-full bg-green-100 px-2 py-0.5 text-[11px] font-semibold text-green-700">{{ t('adminUsers.enabled') }}</span>
                      } @else {
                        <span class="rounded-full bg-red-100 px-2 py-0.5 text-[11px] font-semibold text-red-700">{{ t('adminUsers.disabled') }}</span>
                      }
                    </td>
                    <td class="whitespace-nowrap px-4 py-3 text-muted">{{ user.createdAt ? date(user.createdAt) : '—' }}</td>
                    @if (isBoss()) {
                      <td class="px-4 py-3">
                        @if (canModify(user)) {
                          <div class="flex flex-wrap justify-end gap-1.5">
                            <button
                              type="button"
                              (click)="toggleEnabled(user)"
                              class="rounded-full border border-line px-2.5 py-1 text-[11px] font-semibold text-ink hover:bg-bg focus:outline-none focus:ring-2 focus:ring-primary"
                            >{{ user.enabled ? t('adminUsers.disable') : t('adminUsers.enable') }}</button>
                            @if (confirmDeleteId() === user.id) {
                              <button
                                type="button"
                                (click)="remove(user)"
                                class="rounded-full bg-red-600 px-2.5 py-1 text-[11px] font-semibold text-white hover:bg-red-700 focus:outline-none focus:ring-2 focus:ring-red-500"
                              >{{ t('adminUsers.confirmDelete') }}</button>
                              <button
                                type="button"
                                (click)="confirmDeleteId.set(null)"
                                class="rounded-full border border-line px-2.5 py-1 text-[11px] font-medium text-muted hover:bg-bg focus:outline-none focus:ring-2 focus:ring-primary"
                              >{{ t('adminUsers.cancel') }}</button>
                            } @else {
                              <button
                                type="button"
                                (click)="confirmDeleteId.set(user.id)"
                                class="rounded-full border border-red-200 px-2.5 py-1 text-[11px] font-semibold text-red-600 hover:bg-red-50 focus:outline-none focus:ring-2 focus:ring-red-500"
                              >{{ t('adminUsers.delete') }}</button>
                            }
                          </div>
                        } @else {
                          <span class="block text-right text-[11px] text-muted">{{ t('adminUsers.protected') }}</span>
                        }
                      </td>
                    }
                  </tr>
                }
              </tbody>
            </table>
          </div>
        }

        @if (p.totalPages > 1) {
          <div class="mt-4 flex items-center justify-between gap-3">
            <button
              type="button"
              (click)="prev()"
              [disabled]="p.page === 0"
              class="rounded-full border border-line bg-surface px-4 py-2 text-sm font-medium text-ink hover:bg-bg disabled:opacity-40"
            >{{ t('adminUsers.prev') }}</button>
            <span class="text-xs text-muted">
              {{ t('adminUsers.page').replace('{page}', (p.page + 1).toString()).replace('{total}', totalPages(p).toString()) }}
            </span>
            <button
              type="button"
              (click)="next()"
              [disabled]="p.page + 1 >= p.totalPages"
              class="rounded-full border border-line bg-surface px-4 py-2 text-sm font-medium text-ink hover:bg-bg disabled:opacity-40"
            >{{ t('adminUsers.next') }}</button>
          </div>
        }
      }
    </section>
  `,
})
export class AdminUsersPage {
  private readonly admin = inject(AdminService);
  private readonly lang = inject(LangService);
  private readonly session = inject(SessionService);
  private readonly toast = inject(ToastService);
  private readonly route = inject(ActivatedRoute);

  protected readonly page = signal<AdminUserPage | null>(null);
  protected readonly loading = signal(true);
  protected readonly error = signal('');
  protected readonly search = signal('');
  protected readonly role = signal('');
  protected readonly accountType = signal('');
  protected readonly status = signal<StatusFilter>('');
  protected readonly pageIndex = signal(0);
  protected readonly size = 20;

  protected readonly filtersOpen = signal(false);
  protected readonly createOpen = signal(false);
  protected readonly creating = signal(false);
  protected readonly confirmDeleteId = signal<number | null>(null);

  protected readonly newFirstName = signal('');
  protected readonly newLastName = signal('');
  protected readonly newUsername = signal('');
  protected readonly newEmail = signal('');
  protected readonly newPassword = signal('');
  protected readonly newRole = signal('TRAINEE');
  protected readonly newAccountType = signal('OUTSIDER');

  protected readonly isBoss = computed(() => this.session.user()?.role === 'BOSS');

  protected readonly activeFilters = computed(() => {
    let count = 0;
    if (this.search().trim()) count++;
    if (this.role()) count++;
    if (this.accountType()) count++;
    if (this.status()) count++;
    return count;
  });

  protected readonly canCreate = computed(() =>
    this.newFirstName().trim().length > 0
    && this.newLastName().trim().length > 0
    && this.newUsername().trim().length > 0
    && this.newEmail().trim().length > 0
    && this.newPassword().length >= 8
    && this.newRole().length > 0
    && this.newAccountType().length > 0
  );

  constructor() {
    if (this.isBoss() && this.route.snapshot.queryParamMap.get('create') === '1') {
      this.createOpen.set(true);
    }
    this.load();
  }

  protected load(): void {
    this.loading.set(true);
    this.error.set('');
    this.admin.users({
      search: this.search().trim(),
      role: this.role(),
      accountType: this.accountType(),
      enabled: this.status() === '' ? null : this.status() === 'true',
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

  protected applyFilters(): void {
    this.pageIndex.set(0);
    this.load();
  }

  protected clearFilters(): void {
    this.search.set('');
    this.role.set('');
    this.accountType.set('');
    this.status.set('');
    this.pageIndex.set(0);
    this.load();
  }

  protected toggleCreate(): void {
    this.createOpen.update((open) => !open);
    this.error.set('');
  }

  protected closeCreate(): void {
    this.createOpen.set(false);
  }

  protected create(): void {
    if (!this.canCreate() || this.creating()) {
      return;
    }
    this.creating.set(true);
    this.error.set('');
    this.admin.createUser({
      firstName: this.newFirstName(),
      lastName: this.newLastName(),
      username: this.newUsername(),
      email: this.newEmail(),
      password: this.newPassword(),
      role: this.newRole(),
      accountType: this.newAccountType(),
    }).subscribe({
      next: () => {
        this.creating.set(false);
        this.createOpen.set(false);
        this.newFirstName.set('');
        this.newLastName.set('');
        this.newUsername.set('');
        this.newEmail.set('');
        this.newPassword.set('');
        this.newRole.set('TRAINEE');
        this.newAccountType.set('OUTSIDER');
        this.pageIndex.set(0);
        this.toast.success(this.t('adminUsers.created'));
        this.load();
      },
      error: (err: { error?: { message?: string } }) => {
        this.creating.set(false);
        this.error.set(this.lang.tApiError(err?.error?.message) || this.t('adminUsers.createFailed'));
      },
    });
  }

  protected toggleEnabled(user: AdminUserRow): void {
    this.admin.setUserEnabled(user.id, !user.enabled).subscribe({
      next: () => {
        this.toast.success(this.t(user.enabled ? 'adminUsers.disabledToast' : 'adminUsers.enabledToast'));
        this.load();
      },
      error: (err: { error?: { message?: string } }) => {
        this.error.set(this.lang.tApiError(err?.error?.message));
      },
    });
  }

  protected remove(user: AdminUserRow): void {
    this.admin.deleteUser(user.id).subscribe({
      next: () => {
        this.confirmDeleteId.set(null);
        this.toast.success(this.t('adminUsers.deleted'));
        this.load();
      },
      error: (err: { error?: { message?: string } }) => {
        this.confirmDeleteId.set(null);
        this.error.set(this.lang.tApiError(err?.error?.message));
      },
    });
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

  protected totalPages(page: AdminUserPage): number {
    return Math.max(page.totalPages, 1);
  }

  protected canModify(user: AdminUserRow): boolean {
    return this.isBoss()
      && user.role !== 'BOSS'
      && user.id !== this.session.user()?.id;
  }

  protected value(event: Event): string {
    return (event.target as HTMLInputElement).value;
  }

  protected initials(user: AdminUserRow): string {
    const first = user.fullName.trim().charAt(0);
    const last = user.fullName.trim().split(/\s+/).at(-1)?.charAt(0) ?? '';
    return (first + last || user.username.charAt(0) || '?').toUpperCase();
  }

  protected roleLabel(role: string): string {
    const key = `role.${role}`;
    const label = this.t(key);
    return label === key ? role : label;
  }

  protected accountLabel(type: string): string {
    const key = `accountType.${type}`;
    const label = this.t(key);
    return label === key ? type : label;
  }

  protected date(iso: string): string {
    return new Date(iso).toLocaleDateString(
      this.lang.lang() === 'fr' ? 'fr-FR' : 'en-GB',
      { dateStyle: 'medium' }
    );
  }

  protected t(key: string): string {
    return this.lang.t(key);
  }
}
