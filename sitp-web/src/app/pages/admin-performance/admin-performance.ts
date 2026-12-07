import { ChangeDetectionStrategy, Component, OnInit, computed, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { AdminService } from '../../admin/admin.service';
import { AdminPerformance } from '../../admin/admin.models';
import { LangService } from '../../core/lang.service';
import { Button } from '../../ui/button/button';
import { ErrorSlip } from '../../ui/error-slip/error-slip';
import { AdminResults, ResultCourseOption } from '../../assessment/admin-results';
import { AssessmentSettingsCard } from '../../assessment/assessment-settings';

@Component({
  selector: 'app-admin-performance-page',
  imports: [RouterLink, Button, ErrorSlip, AdminResults, AssessmentSettingsCard],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="mx-auto max-w-6xl">
      <header class="flex flex-wrap items-end justify-between gap-3">
        <div>
          <a routerLink="/admin" class="text-sm font-medium text-primary hover:underline">
            {{ t('adminPerf.back') }}
          </a>
          <h1 class="mt-1 text-xl font-bold text-ink">{{ t('adminPerf.title') }}</h1>
          <p class="mt-1 text-sm text-muted">{{ t('adminPerf.text') }}</p>
        </div>
        <div class="flex flex-wrap items-center gap-3">
          <button
            type="button"
            (click)="toggleFilters()"
            [attr.aria-expanded]="filtersOpen()"
            class="inline-flex items-center gap-2 rounded-full border border-line bg-surface px-4 py-2 text-sm font-medium text-ink hover:bg-bg focus:outline-none focus:ring-2 focus:ring-primary"
          >
            <svg viewBox="0 0 20 20" fill="none" stroke="currentColor" stroke-width="1.6" class="h-4 w-4" aria-hidden="true">
              <path stroke-linecap="round" stroke-linejoin="round" d="M3 5h14l-5.5 6.5V16l-3-1.5v-3L3 5Z" />
            </svg>
            {{ t('adminPerf.filterButton') }}
            @if (activeFilters() > 0) {
              <span class="rounded-full bg-primary px-1.5 py-0.5 text-[10px] font-semibold leading-none text-white">
                {{ activeFilters() }}
              </span>
            }
          </button>
          @if (performance(); as data) {
            <span class="text-xs text-muted">
              {{ t('adminPerf.generated') }} {{ dateTime(data.generatedAt) }}
            </span>
          }
          <app-button type="button" variant="secondary" compact [loading]="loading()" (click)="load()">
            {{ t('adminPerf.refresh') }}
          </app-button>
        </div>
      </header>

      @if (filtersOpen()) {
        <div class="mt-4 rounded-xl border border-line bg-surface p-3 shadow-card">
          <div class="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
            <label class="block">
              <span class="block text-xs font-medium text-ink">{{ t('adminPerf.search') }}</span>
              <input
                type="text"
                class="mt-1 w-full rounded-lg border border-line bg-bg px-3 py-2 text-sm text-ink focus:outline-none focus:ring-2 focus:ring-primary"
                [value]="search()"
                (input)="search.set(value($event))"
                [placeholder]="t('adminPerf.searchPlaceholder')"
              />
            </label>
            <label class="block">
              <span class="block text-xs font-medium text-ink">{{ t('adminPerf.accountType') }}</span>
              <select
                class="mt-1 w-full rounded-lg border border-line bg-bg px-3 py-2 text-sm text-ink focus:outline-none focus:ring-2 focus:ring-primary"
                [value]="accountType()"
                (change)="accountType.set(value($event))"
              >
                <option value="">{{ t('adminPerf.allAccountTypes') }}</option>
                <option value="INTERN">{{ t('accountType.INTERN') }}</option>
                <option value="OUTSIDER">{{ t('accountType.OUTSIDER') }}</option>
              </select>
            </label>
            <label class="block">
              <span class="block text-xs font-medium text-ink">{{ t('adminPerf.certificateStatus') }}</span>
              <select
                class="mt-1 w-full rounded-lg border border-line bg-bg px-3 py-2 text-sm text-ink focus:outline-none focus:ring-2 focus:ring-primary"
                [value]="certificateStatus()"
                (change)="certificateStatus.set(value($event))"
              >
                <option value="">{{ t('adminPerf.allCertificateStatuses') }}</option>
                <option value="ISSUED">{{ t('adminPerf.certificateStatusIssued') }}</option>
                <option value="ELIGIBLE">{{ t('adminPerf.certificateStatusEligible') }}</option>
                <option value="CHAPTERS_COMPLETE_TESTS_PENDING">{{ t('adminPerf.certificateStatusTestsPending') }}</option>
                <option value="IN_PROGRESS">{{ t('adminPerf.certificateStatusInProgress') }}</option>
              </select>
            </label>
            <label class="block">
              <span class="block text-xs font-medium text-ink">{{ t('adminPerf.trainerRating') }}</span>
              <select
                class="mt-1 w-full rounded-lg border border-line bg-bg px-3 py-2 text-sm text-ink focus:outline-none focus:ring-2 focus:ring-primary"
                [value]="trainerRating()"
                (change)="trainerRating.set(value($event))"
              >
                <option value="">{{ t('adminPerf.allRatings') }}</option>
                <option value="RATED">{{ t('adminPerf.rated') }}</option>
                <option value="UNRATED">{{ t('adminPerf.unrated') }}</option>
              </select>
            </label>
          </div>
          <div class="mt-3 flex justify-end">
            <button
              type="button"
              (click)="clearFilters()"
              class="rounded-full border border-line px-4 py-2 text-sm font-medium text-ink hover:bg-bg focus:outline-none focus:ring-2 focus:ring-primary"
            >{{ t('adminPerf.clearFilters') }}</button>
          </div>
        </div>
      }

      <div class="mt-6">
        <app-error-slip [message]="error()" />
      </div>

      @if (loading() && performance() === null) {
        <p class="mt-8 text-sm text-muted">{{ t('adminPerf.loading') }}</p>
      } @else if (performance(); as data) {
        <div class="mt-6 grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
          <div class="rounded-xl border border-line bg-surface p-4">
            <p class="text-xs font-medium text-muted">{{ t('adminPerf.trackedStudents') }}</p>
            <p class="mt-1 text-2xl font-bold text-ink">{{ filteredStudents().length }}</p>
          </div>
          <div class="rounded-xl border border-line bg-surface p-4">
            <p class="text-xs font-medium text-muted">{{ t('adminPerf.averageProgress') }}</p>
            <p class="mt-1 text-2xl font-bold text-ink">{{ filteredAverageProgress() }}%</p>
          </div>
          <div class="rounded-xl border border-line bg-surface p-4">
            <p class="text-xs font-medium text-muted">{{ t('adminPerf.trainers') }}</p>
            <p class="mt-1 text-2xl font-bold text-ink">{{ filteredTrainers().length }}</p>
          </div>
          <div class="rounded-xl border border-line bg-surface p-4">
            <p class="text-xs font-medium text-muted">{{ t('adminPerf.ratedTrainers') }}</p>
            <p class="mt-1 text-2xl font-bold text-ink">{{ filteredRatedTrainers() }}</p>
          </div>
        </div>

        <div class="mt-6">
          <app-assessment-settings />
        </div>

        <section class="mt-6 overflow-x-auto rounded-xl border border-line bg-surface">
          <div class="flex flex-wrap items-center justify-between gap-2 border-b border-line px-4 py-3">
            <div>
              <h2 class="text-sm font-semibold text-ink">{{ t('adminPerf.studentsTitle') }}</h2>
              <p class="mt-1 text-xs text-muted">{{ t('adminPerf.studentsText') }}</p>
            </div>
            <span class="text-xs text-muted">
              {{ filteredStudents().length }} / {{ data.students.length }}
            </span>
          </div>
          <p class="border-b border-line px-4 py-2 text-xs text-muted">{{ t('adminPerf.testsNote') }}</p>
          <table class="w-full min-w-[860px] text-left text-sm">
            <thead class="border-b border-line bg-bg text-xs uppercase tracking-wide text-muted">
              <tr>
                <th class="px-4 py-3">{{ t('adminPerf.student') }}</th>
                <th class="px-4 py-3">{{ t('adminPerf.account') }}</th>
                <th class="px-4 py-3">{{ t('adminPerf.courses') }}</th>
                <th class="px-4 py-3">{{ t('adminPerf.chapters') }}</th>
                <th class="px-4 py-3">{{ t('adminPerf.progress') }}</th>
                <th class="px-4 py-3">{{ t('adminPerf.grade') }}</th>
                <th class="px-4 py-3">{{ t('adminPerf.eligibility') }}</th>
                <th class="px-4 py-3">{{ t('adminPerf.certificate') }}</th>
                <th class="px-4 py-3">{{ t('adminPerf.lastActivity') }}</th>
                <th class="px-4 py-3"></th>
              </tr>
            </thead>
            <tbody>
              @if (filteredStudents().length === 0) {
                <tr>
                  <td class="px-4 py-6 text-muted" colspan="10">{{ t('adminPerf.noStudentMatches') }}</td>
                </tr>
              }
              @for (student of filteredStudents(); track student.id) {
                <tr class="border-b border-line last:border-0">
                  <td class="px-4 py-3">
                    <div class="font-medium text-ink">{{ student.name }}</div>
                    <div class="text-xs text-muted">{{ student.email }}</div>
                  </td>
                  <td class="px-4 py-3 text-muted">
                    {{ t('accountType.' + student.accountType) }}
                  </td>
                  <td class="px-4 py-3 text-ink">{{ student.courses }}</td>
                  <td class="px-4 py-3 text-ink">
                    {{ student.completedChapters }} / {{ student.totalChapters }}
                  </td>
                  <td class="px-4 py-3">
                    <div class="flex items-center gap-2">
                      <div class="h-1.5 w-24 overflow-hidden rounded-full bg-bg">
                        <div
                          class="h-full rounded-full bg-primary"
                          [style.width.%]="student.progressPercent"
                        ></div>
                      </div>
                      <span class="text-xs font-semibold text-ink">{{ student.progressPercent }}%</span>
                    </div>
                  </td>
                  <td class="px-4 py-3 text-ink">
                    {{ student.grade === null ? '-' : student.grade + '%' }}
                  </td>
                  <td class="px-4 py-3">
                    <span
                      class="rounded-full px-2 py-0.5 text-xs font-semibold"
                      [class]="student.eligibility ? 'bg-green-100 text-green-700' : 'bg-amber-100 text-amber-700'"
                    >{{ student.eligibility ? t('adminPerf.eligible') : eligibilityLabel(student.eligibilityReason) }}</span>
                  </td>
                  <td class="px-4 py-3">
                    <span
                      class="rounded-full px-2 py-0.5 text-xs font-semibold"
                      [class]="certificateStatusClass(student.certificateStatus)"
                    >{{ certificateStatusLabel(student.certificateStatus) }}</span>
                  </td>
                  <td class="px-4 py-3 text-muted">
                    {{ student.lastActivityAt ? dateTime(student.lastActivityAt) : t('adminPerf.never') }}
                  </td>
                  <td class="px-4 py-3 text-right">
                    <button
                      type="button"
                      class="rounded-lg border border-line px-2.5 py-1 text-xs font-semibold text-muted hover:text-ink"
                      (click)="selectStudent(student.id)"
                    >{{ t('adminPerf.results') }}</button>
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </section>

        <div class="mt-6">
          <app-admin-results
            [learnerId]="selectedLearner()"
            [initialCourseId]="pendingCourse()"
            [courses]="courseOptions()"
          />
        </div>

        <section class="mt-6 overflow-x-auto rounded-xl border border-line bg-surface">
          <div class="flex flex-wrap items-center justify-between gap-2 border-b border-line px-4 py-3">
            <div>
              <h2 class="text-sm font-semibold text-ink">{{ t('adminPerf.trainersTitle') }}</h2>
              <p class="mt-1 text-xs text-muted">{{ t('adminPerf.trainersText') }}</p>
            </div>
            <span class="text-xs text-muted">
              {{ filteredTrainers().length }} / {{ data.trainers.length }}
            </span>
          </div>
          <table class="w-full min-w-[640px] text-left text-sm">
            <thead class="border-b border-line bg-bg text-xs uppercase tracking-wide text-muted">
              <tr>
                <th class="px-4 py-3">{{ t('adminPerf.trainer') }}</th>
                <th class="px-4 py-3">{{ t('adminPerf.courses') }}</th>
                <th class="px-4 py-3">{{ t('adminPerf.learners') }}</th>
                <th class="px-4 py-3">{{ t('adminPerf.rating') }}</th>
              </tr>
            </thead>
            <tbody>
              @if (filteredTrainers().length === 0) {
                <tr>
                  <td class="px-4 py-6 text-muted" colspan="4">{{ t('adminPerf.noTrainerMatches') }}</td>
                </tr>
              }
              @for (trainer of filteredTrainers(); track trainer.id) {
                <tr class="border-b border-line last:border-0">
                  <td class="px-4 py-3">
                    <div class="font-medium text-ink">{{ trainer.name }}</div>
                    <div class="text-xs text-muted">{{ trainer.email }}</div>
                  </td>
                  <td class="px-4 py-3 text-ink">
                    {{ trainer.approvedCourses }} / {{ trainer.courses }}
                  </td>
                  <td class="px-4 py-3 text-ink">{{ trainer.learners }}</td>
                  <td class="px-4 py-3">
                    @if (trainer.ratingCount > 0) {
                      <div class="flex items-center gap-1">
                        @for (star of stars; track star) {
                          <span
                            class="text-base leading-none"
                            [class]="star <= trainer.averageRating ? 'text-amber-400' : 'text-line'"
                            aria-hidden="true"
                          >★</span>
                        }
                        <span class="ml-1 text-sm font-semibold text-ink">
                          {{ trainer.averageRating.toFixed(1) }}
                        </span>
                        <span class="text-xs text-muted">
                          ({{ trainer.ratingCount }} {{ t('adminPerf.ratingCount') }})
                        </span>
                      </div>
                    } @else {
                      <span class="text-xs text-muted">{{ t('adminPerf.noRatings') }}</span>
                    }
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </section>
      }
    </section>
  `,
})
export class AdminPerformancePage implements OnInit {
  private admin = inject(AdminService);
  private langService = inject(LangService);
  private route = inject(ActivatedRoute);

  readonly performance = signal<AdminPerformance | null>(null);
  readonly loading = signal(false);
  readonly error = signal('');
  readonly filtersOpen = signal(false);
  readonly search = signal('');
  readonly accountType = signal('');
  readonly certificateStatus = signal('');
  readonly trainerRating = signal('');
  readonly selectedLearner = signal<number | null>(null);
  readonly pendingCourse = signal<number | null>(null);

  protected readonly stars = [1, 2, 3, 4, 5];

  readonly courseOptions = computed<ResultCourseOption[]>(() => {
    const seen = new Map<number, string>();
    for (const student of this.performance()?.students ?? []) {
      for (const result of student.results) {
        if (!seen.has(result.courseId)) {
          seen.set(result.courseId, result.courseTitle);
        }
      }
    }
    return Array.from(seen.entries())
      .map(([id, title]) => ({ id, title }))
      .sort((a, b) => a.title.localeCompare(b.title));
  });

  readonly filteredStudents = computed(() => {
    const term = this.search().trim().toLowerCase();
    const account = this.accountType();
    const status = this.certificateStatus();
    return (this.performance()?.students ?? []).filter((student) => {
      if (term && !`${student.name} ${student.email}`.toLowerCase().includes(term)) {
        return false;
      }
      if (account && student.accountType !== account) {
        return false;
      }
      return !status || student.certificateStatus === status;
    });
  });

  readonly filteredTrainers = computed(() => {
    const term = this.search().trim().toLowerCase();
    const rating = this.trainerRating();
    return (this.performance()?.trainers ?? []).filter((trainer) => {
      if (term && !`${trainer.name} ${trainer.email}`.toLowerCase().includes(term)) {
        return false;
      }
      if (rating === 'RATED') {
        return trainer.ratingCount > 0;
      }
      if (rating === 'UNRATED') {
        return trainer.ratingCount === 0;
      }
      return true;
    });
  });

  readonly activeFilters = computed(() => {
    let count = 0;
    if (this.search().trim()) {
      count++;
    }
    if (this.accountType()) {
      count++;
    }
    if (this.certificateStatus()) {
      count++;
    }
    if (this.trainerRating()) {
      count++;
    }
    return count;
  });

  readonly filteredAverageProgress = computed(() => {
    const students = this.filteredStudents();
    if (students.length === 0) {
      return 0;
    }
    return Math.round(
      students.reduce((sum, student) => sum + student.progressPercent, 0) / students.length,
    );
  });

  readonly filteredRatedTrainers = computed(
    () => this.filteredTrainers().filter((trainer) => trainer.ratingCount > 0).length,
  );

  ngOnInit(): void {
    const params = this.route.snapshot.queryParamMap;
    const learner = Number(params.get('learner'));
    const course = Number(params.get('course'));
    if (Number.isFinite(learner) && learner > 0) {
      this.selectedLearner.set(learner);
    }
    if (Number.isFinite(course) && course > 0) {
      this.pendingCourse.set(course);
    }
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.error.set('');
    this.admin.performance().subscribe({
      next: (data) => {
        this.performance.set(data);
        this.loading.set(false);
      },
      error: (err) => {
        this.loading.set(false);
        this.error.set(this.langService.tApiError(err?.error?.message));
      },
    });
  }

  t(key: string): string {
    return this.langService.t(key);
  }

  value(event: Event): string {
    return (event.target as HTMLInputElement | HTMLSelectElement).value;
  }

  toggleFilters(): void {
    this.filtersOpen.update((open) => !open);
  }

  clearFilters(): void {
    this.search.set('');
    this.accountType.set('');
    this.certificateStatus.set('');
    this.trainerRating.set('');
  }

  selectStudent(id: number): void {
    this.pendingCourse.set(null);
    this.selectedLearner.set(this.selectedLearner() === id ? null : id);
  }

  eligibilityLabel(reason: string): string {
    if (!reason) {
      return '';
    }
    return reason
      .split(',')
      .map((part) => this.eligibilityReasonLabel(part.trim()))
      .filter((part) => part.length > 0)
      .join(' · ');
  }

  private eligibilityReasonLabel(reason: string): string {
    switch (reason) {
      case 'CHAPTERS_INCOMPLETE':
        return this.t('adminPerf.reasonChapters');
      case 'FINAL_EXAM_NOT_TAKEN':
        return this.t('adminPerf.reasonExamTaken');
      case 'EXAM_NOT_PASSED':
        return this.t('adminPerf.reasonExamPass');
      case 'GRADE_BELOW_THRESHOLD':
        return this.t('adminPerf.reasonGrade');
      case 'NO_FINAL_GRADE':
        return this.t('adminPerf.reasonNoGrade');
      case 'NO_ASSESSMENTS':
        return this.t('adminPerf.reasonNoAssessments');
      case 'NO_COURSES':
        return this.t('adminPerf.reasonNoCourses');
      case 'MULTIPLE_COURSES':
        return this.t('adminPerf.reasonMultiple');
      default:
        return reason;
    }
  }

  certificateStatusLabel(status: string): string {
    switch (status) {
      case 'ISSUED':
        return this.t('adminPerf.certificateStatusIssued');
      case 'ELIGIBLE':
        return this.t('adminPerf.certificateStatusEligible');
      case 'CHAPTERS_COMPLETE_TESTS_PENDING':
        return this.t('adminPerf.certificateStatusTestsPending');
      default:
        return this.t('adminPerf.certificateStatusInProgress');
    }
  }

  certificateStatusClass(status: string): string {
    switch (status) {
      case 'ISSUED':
        return 'bg-green-100 text-green-700';
      case 'ELIGIBLE':
        return 'bg-primary-soft text-primary';
      case 'CHAPTERS_COMPLETE_TESTS_PENDING':
        return 'bg-amber-100 text-amber-700';
      default:
        return 'bg-bg text-muted';
    }
  }

  dateTime(value: string): string {
    return new Date(value).toLocaleString();
  }
}
