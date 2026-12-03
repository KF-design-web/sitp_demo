import { ChangeDetectionStrategy, Component, OnInit, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AdminService } from '../../admin/admin.service';
import { CertificateRow, CertificateSettings } from '../../admin/admin.models';
import { CourseService } from '../../courses/courses.service';
import { CourseSummary } from '../../courses/courses.models';
import { BRAND } from '../../core/brand';
import { LangService } from '../../core/lang.service';
import { ToastService } from '../../core/toast.service';
import { Button } from '../../ui/button/button';
import { ErrorSlip } from '../../ui/error-slip/error-slip';
import { PictureUpload } from '../../ui/picture-upload/picture-upload';

type LogoMode = 'APP_ONLY' | 'COMPANY_ONLY' | 'BOTH';

@Component({
  selector: 'app-admin-certificates-page',
  imports: [RouterLink, Button, ErrorSlip, PictureUpload],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="mx-auto max-w-6xl">
      <header class="flex flex-wrap items-end justify-between gap-3">
        <div>
          <a routerLink="/admin" class="text-sm font-medium text-primary hover:underline">
            {{ t('adminCerts.back') }}
          </a>
          <h1 class="mt-1 text-xl font-bold text-ink">{{ t('adminCerts.title') }}</h1>
          <p class="mt-1 text-sm text-muted">{{ t('adminCerts.text') }}</p>
        </div>
        <span
          class="rounded-full px-3 py-1 text-xs font-semibold"
          [class]="settings()?.ready ? 'bg-primary-soft text-primary' : 'bg-bg text-muted'"
        >
          {{ settings()?.ready ? t('adminCerts.ready') : t('adminCerts.notReady') }}
        </span>
      </header>

      <div class="mt-6">
        <app-error-slip [message]="error()" />
      </div>

      <div class="mt-6 grid gap-6 lg:grid-cols-[minmax(0,1fr)_340px]">
        <div class="space-y-6">
          <section class="rounded-xl border border-line bg-surface p-5">
            <h2 class="text-sm font-semibold text-ink">{{ t('adminCerts.settingsTitle') }}</h2>
            <p class="mt-1 text-xs text-muted">{{ t('adminCerts.settingsText') }}</p>

            <div class="mt-4 grid gap-4 sm:grid-cols-2">
              <label class="block">
                <span class="text-xs font-medium text-muted">{{ t('adminCerts.institution') }}</span>
                <input
                  type="text"
                  maxlength="200"
                  class="mt-1 block w-full rounded-lg border border-line bg-bg px-3 py-2 text-sm text-ink focus:border-primary focus:outline-none focus:ring-2 focus:ring-primary/20"
                  [value]="institutionLine()"
                  (input)="institutionLine.set(value($event))"
                />
              </label>
              <label class="block">
                <span class="text-xs font-medium text-muted">{{ t('adminCerts.certificateTitle') }}</span>
                <input
                  type="text"
                  maxlength="200"
                  class="mt-1 block w-full rounded-lg border border-line bg-bg px-3 py-2 text-sm text-ink focus:border-primary focus:outline-none focus:ring-2 focus:ring-primary/20"
                  [value]="certificateTitle()"
                  (input)="certificateTitle.set(value($event))"
                />
              </label>
              <label class="block">
                <span class="text-xs font-medium text-muted">{{ t('adminCerts.signatoryName') }}</span>
                <input
                  type="text"
                  maxlength="160"
                  class="mt-1 block w-full rounded-lg border border-line bg-bg px-3 py-2 text-sm text-ink focus:border-primary focus:outline-none focus:ring-2 focus:ring-primary/20"
                  [value]="signatoryName()"
                  (input)="signatoryName.set(value($event))"
                />
              </label>
              <label class="block">
                <span class="text-xs font-medium text-muted">{{ t('adminCerts.signatoryTitle') }}</span>
                <input
                  type="text"
                  maxlength="160"
                  class="mt-1 block w-full rounded-lg border border-line bg-bg px-3 py-2 text-sm text-ink focus:border-primary focus:outline-none focus:ring-2 focus:ring-primary/20"
                  [value]="signatoryTitle()"
                  (input)="signatoryTitle.set(value($event))"
                />
              </label>
              <label class="block sm:col-span-2">
                <span class="text-xs font-medium text-muted">{{ t('adminCerts.footer') }}</span>
                <input
                  type="text"
                  maxlength="500"
                  class="mt-1 block w-full rounded-lg border border-line bg-bg px-3 py-2 text-sm text-ink focus:border-primary focus:outline-none focus:ring-2 focus:ring-primary/20"
                  [value]="footerNote()"
                  (input)="footerNote.set(value($event))"
                />
              </label>
            </div>

            <div class="mt-5 grid gap-4 sm:grid-cols-2">
              <div>
                <p class="text-xs font-medium text-muted">{{ t('adminCerts.signatureTitle') }}</p>
                <p class="mt-1 text-[11px] text-muted">{{ t('adminCerts.signatureText') }}</p>
                <div class="mt-2">
                  <app-picture-upload
                    [currentUrl]="signatureUrl()"
                    (uploaded)="signatureUrl.set($event)"
                    (removed)="signatureUrl.set('')"
                  />
                </div>
              </div>
              <div>
                <p class="text-xs font-medium text-muted">{{ t('adminCerts.logoTitle') }}</p>
                <p class="mt-1 text-[11px] text-muted">{{ t('adminCerts.logoText') }}</p>
                <div class="mt-2">
                  <app-picture-upload
                    [currentUrl]="logoUrl()"
                    (uploaded)="logoUrl.set($event)"
                    (removed)="logoUrl.set('')"
                  />
                </div>
                <label class="mt-3 block">
                  <span class="text-xs font-medium text-muted">{{ t('adminCerts.logoMode') }}</span>
                  <select
                    class="mt-1 block w-full rounded-lg border border-line bg-bg px-3 py-2 text-sm text-ink focus:border-primary focus:outline-none focus:ring-2 focus:ring-primary/20"
                    [value]="logoMode()"
                    (change)="onLogoModeChange($event)"
                  >
                    <option value="BOTH">{{ t('adminCerts.logoModeBoth') }}</option>
                    <option value="COMPANY_ONLY">{{ t('adminCerts.logoModeCompany') }}</option>
                    <option value="APP_ONLY">{{ t('adminCerts.logoModeApp') }}</option>
                  </select>
                </label>
              </div>
            </div>

            <div class="mt-4 flex flex-wrap items-center gap-3">
              <app-button type="button" compact [loading]="savingSettings()" (click)="saveSettings()">
                {{ t('adminCerts.save') }}
              </app-button>
              @if (settings()?.updatedByName) {
                <span class="text-xs text-muted">
                  {{ t('adminCerts.savedBy') }} {{ settings()!.updatedByName }}
                </span>
              }
            </div>
          </section>

          <section class="rounded-xl border border-line bg-surface p-5">
            <h2 class="text-sm font-semibold text-ink">{{ t('adminCerts.issueTitle') }}</h2>
            <p class="mt-1 text-xs text-muted">{{ t('adminCerts.issueText') }}</p>

            <div class="mt-4 flex flex-wrap items-end gap-3">
              <label class="block w-full sm:w-72">
                <span class="text-xs font-medium text-muted">{{ t('adminCerts.learnerEmail') }}</span>
                <input
                  type="email"
                  class="mt-1 block w-full rounded-lg border border-line bg-bg px-3 py-2 text-sm text-ink focus:border-primary focus:outline-none focus:ring-2 focus:ring-primary/20"
                  [value]="email()"
                  (input)="email.set(value($event))"
                />
              </label>
              <label class="block w-full sm:w-72">
                <span class="text-xs font-medium text-muted">{{ t('adminCerts.course') }}</span>
                <select
                  class="mt-1 block w-full rounded-lg border border-line bg-bg px-3 py-2 text-sm text-ink focus:border-primary focus:outline-none focus:ring-2 focus:ring-primary/20"
                  [value]="courseId()"
                  (change)="onCourseChange($event)"
                >
                  <option value="0">{{ t('adminCerts.chooseCourse') }}</option>
                  @for (course of courses(); track course.id) {
                    <option [value]="course.id">{{ course.title }}</option>
                  }
                </select>
              </label>
              <label class="block w-full sm:w-72">
                <span class="text-xs font-medium text-muted">{{ t('adminCerts.courseTitle') }}</span>
                <input
                  type="text"
                  maxlength="300"
                  class="mt-1 block w-full rounded-lg border border-line bg-bg px-3 py-2 text-sm text-ink focus:border-primary focus:outline-none focus:ring-2 focus:ring-primary/20"
                  [value]="courseTitle()"
                  (input)="courseTitle.set(value($event))"
                  [placeholder]="t('adminCerts.courseTitleHint')"
                />
              </label>
              <app-button
                type="button"
                compact
                [loading]="issuing()"
                [disabled]="!canIssue()"
                (click)="issue()"
              >
                {{ t('adminCerts.issue') }}
              </app-button>
            </div>
          </section>
        </div>

        <aside class="h-fit lg:sticky lg:top-24">
          <section class="rounded-xl border border-line bg-surface p-4">
            <h2 class="text-sm font-semibold text-ink">{{ t('adminCerts.previewTitle') }}</h2>
            <p class="mt-1 text-xs text-muted">{{ t('adminCerts.previewText') }}</p>

            <article
              class="mt-3 overflow-hidden rounded-lg border-2 border-primary/30 bg-white p-5 text-center shadow-card"
            >
              <div class="flex items-center justify-center gap-3">
                @if (showAppLogo()) {
                  <img
                    [src]="brand.logoPath"
                    alt=""
                    class="h-9 w-auto max-w-[120px] object-contain"
                  />
                }
                @if (showCompanyLogo()) {
                  <img
                    [src]="logoUrl()"
                    alt=""
                    class="h-9 w-auto max-w-[120px] object-contain"
                  />
                }
              </div>
              <p class="mt-3 text-[9px] font-semibold uppercase tracking-[0.22em] text-slate-500">
                {{ institutionLine() || t('adminCerts.previewInstitution') }}
              </p>
              <h3 class="mt-2 text-base font-bold text-slate-900">
                {{ certificateTitle() || t('adminCerts.previewCertificateTitle') }}
              </h3>

              <p class="mt-4 text-[9px] text-slate-500">{{ t('adminCerts.previewAwarded') }}</p>
              <p class="mt-1 border-b border-slate-300 pb-1 text-sm font-bold text-primary">
                {{ t('adminCerts.previewHolder') }}
              </p>

              <p class="mt-3 text-[9px] text-slate-500">{{ t('adminCerts.previewCompleted') }}</p>
              <p class="mt-1 text-xs font-semibold text-slate-900">
                {{ courseTitle() || t('adminCerts.previewCourse') }}
              </p>

              <p class="mt-3 text-[9px] text-slate-500">{{ today() }}</p>

              <div class="mt-5 flex flex-col items-center">
                @if (signatureUrl()) {
                  <img
                    [src]="signatureUrl()"
                    alt=""
                    class="h-10 w-auto max-w-[180px] object-contain"
                  />
                } @else {
                  <span class="h-8 w-28 border-b border-slate-300"></span>
                }
                <p class="mt-1 text-[11px] font-semibold text-slate-900">
                  {{ signatoryName() || t('adminCerts.previewSignatory') }}
                </p>
                <p class="text-[9px] text-slate-500">
                  {{ signatoryTitle() || t('adminCerts.previewSignatoryTitle') }}
                </p>
              </div>

              @if (footerNote()) {
                <p class="mt-3 text-[8px] text-slate-500">{{ footerNote() }}</p>
              }

              <p
                class="mt-3 border-t border-slate-200 pt-2 font-mono text-[8px] tracking-wide text-slate-400"
              >
                {{ previewSerial() }}
              </p>
            </article>
          </section>
        </aside>
      </div>

      <section class="mt-6 overflow-x-auto rounded-xl border border-line bg-surface">
        <div class="flex flex-wrap items-center justify-between gap-2 border-b border-line px-4 py-3">
          <div>
            <h2 class="text-sm font-semibold text-ink">{{ t('adminCerts.issuedTitle') }}</h2>
            <p class="mt-1 text-xs text-muted">{{ t('adminCerts.emailHint') }}</p>
          </div>
          <span class="text-xs font-medium text-muted">
            {{ t('adminCerts.emailFormat') }}: {{ t('adminCerts.emailFormatLink') }}
          </span>
        </div>
        <table class="w-full min-w-[760px] text-left text-sm">
          <thead class="border-b border-line bg-bg text-xs uppercase tracking-wide text-muted">
            <tr>
              <th class="px-4 py-3">{{ t('adminCerts.serial') }}</th>
              <th class="px-4 py-3">{{ t('adminCerts.holder') }}</th>
              <th class="px-4 py-3">{{ t('adminCerts.course') }}</th>
              <th class="px-4 py-3">{{ t('adminCerts.issuedAt') }}</th>
              <th class="px-4 py-3">{{ t('adminCerts.issuedBy') }}</th>
              <th class="px-4 py-3"></th>
            </tr>
          </thead>
          <tbody>
            @if (certificates() === null) {
              <tr><td class="px-4 py-6 text-muted" colspan="6">{{ t('adminCerts.loading') }}</td></tr>
            } @else if (certificates()!.length === 0) {
              <tr><td class="px-4 py-6 text-muted" colspan="6">{{ t('adminCerts.empty') }}</td></tr>
            }
            @for (row of certificates()!; track row.id) {
              <tr class="border-b border-line last:border-0">
                <td class="px-4 py-3 font-mono text-xs text-ink">{{ row.serial }}</td>
                <td class="px-4 py-3">
                  <div class="font-medium text-ink">{{ row.holderName }}</div>
                  <div class="text-xs text-muted">{{ row.holderEmail }}</div>
                </td>
                <td class="px-4 py-3 text-ink">{{ row.courseTitle }}</td>
                <td class="px-4 py-3 text-muted">{{ date(row.issuedAt) }}</td>
                <td class="px-4 py-3 text-muted">{{ row.issuedByName || '—' }}</td>
                <td class="px-4 py-3 text-right">
                  <div class="flex items-center justify-end gap-3">
                    <a
                      [routerLink]="['/verify', row.serial]"
                      target="_blank"
                      class="text-xs font-semibold text-primary hover:underline"
                    >{{ t('adminCerts.view') }}</a>
                    <button
                      type="button"
                      class="text-xs font-semibold text-primary hover:underline disabled:opacity-50"
                      [disabled]="emailingId() === row.id"
                      (click)="emailCertificate(row)"
                    >
                      {{ emailingId() === row.id ? t('adminCerts.sending') : t('adminCerts.email') }}
                    </button>
                  </div>
                </td>
              </tr>
            }
          </tbody>
        </table>
      </section>
    </section>
  `,
})
export class AdminCertificatesPage implements OnInit {
  private admin = inject(AdminService);
  private courseService = inject(CourseService);
  private langService = inject(LangService);
  private toast = inject(ToastService);

  protected readonly brand = BRAND;

  readonly settings = signal<CertificateSettings | null>(null);
  readonly certificates = signal<CertificateRow[] | null>(null);
  readonly courses = signal<CourseSummary[]>([]);

  readonly institutionLine = signal('');
  readonly certificateTitle = signal('');
  readonly signatoryName = signal('');
  readonly signatoryTitle = signal('');
  readonly footerNote = signal('');
  readonly signatureUrl = signal('');
  readonly logoUrl = signal('');
  readonly logoMode = signal<LogoMode>('BOTH');
  readonly email = signal('');
  readonly courseId = signal(0);
  readonly courseTitle = signal('');
  readonly emailingId = signal<number | null>(null);

  readonly showCompanyLogo = computed(
    () => !!this.logoUrl() && this.logoMode() !== 'APP_ONLY',
  );
  readonly showAppLogo = computed(
    () => this.logoMode() !== 'COMPANY_ONLY' || !this.logoUrl(),
  );

  readonly error = signal('');
  readonly savingSettings = signal(false);
  readonly issuing = signal(false);

  ngOnInit(): void {
    this.admin.certificateSettings().subscribe({
      next: (settings) => {
        this.settings.set(settings);
        this.institutionLine.set(settings.institutionLine);
        this.certificateTitle.set(settings.certificateTitle);
        this.signatoryName.set(settings.signatoryName);
        this.signatoryTitle.set(settings.signatoryTitle);
        this.footerNote.set(settings.footerNote ?? '');
        this.signatureUrl.set(settings.signatureUrl ?? '');
        this.logoUrl.set(settings.logoUrl ?? '');
        this.logoMode.set(this.logoModeValue(settings.logoMode));
      },
      error: (err) => this.error.set(this.langService.tApiError(err?.error?.message)),
    });

    this.admin.certificates().subscribe({
      next: (rows) => this.certificates.set(rows),
      error: (err) => {
        this.certificates.set([]);
        this.error.set(this.langService.tApiError(err?.error?.message));
      },
    });

    this.courseService.getAll().subscribe({
      next: (courses) => this.courses.set(courses),
      error: () => this.courses.set([]),
    });
  }

  t(key: string): string {
    return this.langService.t(key);
  }

  value(event: Event): string {
    return (event.target as HTMLInputElement | HTMLSelectElement).value;
  }

  onLogoModeChange(event: Event): void {
    this.logoMode.set(this.logoModeValue(this.value(event)));
  }

  onCourseChange(event: Event): void {
    const id = Number(this.value(event));
    this.courseId.set(id);
    const course = this.courses().find((row) => row.id === id);
    this.courseTitle.set(course?.title ?? '');
  }

  private logoModeValue(value: string | null | undefined): LogoMode {
    return value === 'APP_ONLY' || value === 'COMPANY_ONLY' || value === 'BOTH'
      ? value
      : 'BOTH';
  }

  date(value: string): string {
    return new Date(value).toLocaleDateString();
  }

  today(): string {
    return new Date().toLocaleDateString();
  }

  previewSerial(): string {
    return `SITP-${new Date().getFullYear()}-000000`;
  }

  canIssue(): boolean {
    return this.email().trim().length > 0 && this.courseId() > 0;
  }

  saveSettings(): void {
    this.error.set('');
    this.savingSettings.set(true);
    this.admin
      .saveCertificateSettings({
        institutionLine: this.institutionLine(),
        certificateTitle: this.certificateTitle(),
        signatoryName: this.signatoryName(),
        signatoryTitle: this.signatoryTitle(),
        footerNote: this.footerNote(),
        signatureUrl: this.signatureUrl(),
        logoUrl: this.logoUrl(),
        logoMode: this.logoMode(),
      })
      .subscribe({
        next: (settings) => {
          this.settings.set(settings);
          this.signatureUrl.set(settings.signatureUrl ?? '');
          this.logoUrl.set(settings.logoUrl ?? '');
          this.logoMode.set(this.logoModeValue(settings.logoMode));
          this.savingSettings.set(false);
          this.toast.success(this.t('adminCerts.savedToast'));
        },
        error: (err) => {
          this.savingSettings.set(false);
          this.error.set(this.langService.tApiError(err?.error?.message));
        },
      });
  }

  issue(): void {
    if (!this.canIssue()) {
      return;
    }
    this.error.set('');
    this.issuing.set(true);
    this.admin.issueCertificate(this.email(), this.courseId(), this.courseTitle()).subscribe({
      next: (row) => {
        this.certificates.update((rows) => [row, ...(rows ?? [])]);
        this.email.set('');
        this.courseId.set(0);
        this.courseTitle.set('');
        this.issuing.set(false);
        this.toast.success(this.t('adminCerts.issuedToast'));
      },
      error: (err) => {
        this.issuing.set(false);
        this.error.set(this.langService.tApiError(err?.error?.message));
      },
    });
  }

  emailCertificate(row: CertificateRow): void {
    this.error.set('');
    this.emailingId.set(row.id);
    this.admin.emailCertificate(row.id).subscribe({
      next: () => {
        this.emailingId.set(null);
        this.toast.success(this.t('adminCerts.emailSent'));
      },
      error: (err) => {
        this.emailingId.set(null);
        this.error.set(this.langService.tApiError(err?.error?.message));
      },
    });
  }
}
