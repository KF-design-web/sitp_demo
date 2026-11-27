import { ChangeDetectionStrategy, Component, computed, effect, inject, signal } from '@angular/core';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { TrainerService } from '../../trainer/trainer.service';
import { CourseFormValues, CourseStatus } from '../../trainer/trainer.models';
import { CategoryService } from '../../categories/category.service';
import { Category } from '../../courses/courses.models';
import { LangService } from '../../core/lang.service';
import { ToastService } from '../../core/toast.service';
import { Button } from '../../ui/button/button';
import { TextField } from '../../ui/text-field/text-field';
import { SelectField } from '../../ui/select-field/select-field';
import { ErrorSlip } from '../../ui/error-slip/error-slip';
import { PictureUpload } from '../../ui/picture-upload/picture-upload';
import { StatusBadge } from '../../ui/status-badge/status-badge';
import { InfinityLoader } from '../../ui/infinity-loader/infinity-loader';

@Component({
  selector: 'app-trainer-course-form-page',
  imports: [
    ReactiveFormsModule,
    RouterLink,
    Button,
    TextField,
    SelectField,
    ErrorSlip,
    PictureUpload,
    StatusBadge,
    InfinityLoader,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="mx-auto max-w-6xl">
      <header class="flex flex-wrap items-end justify-between gap-3">
        <div>
          <a routerLink="/trainer/courses" class="text-sm font-medium text-primary hover:underline">
            ← {{ t('trainer.backToCourses') }}
          </a>
          <h1 class="mt-1 text-xl font-bold text-ink">
            {{ editing() ? t('trainer.formEditTitle') : t('trainer.formNewTitle') }}
          </h1>
        </div>
      </header>

      @if (loading()) {
        <div class="flex justify-center py-16">
          <app-infinity-loader [label]="t('trainer.loading')" />
        </div>
      } @else {
        <div class="mt-6 grid gap-6 lg:grid-cols-[minmax(0,1fr)_320px]">
          <div class="space-y-6">
            <app-error-slip [message]="errorMessage()" />

            <section class="rounded-xl border border-line bg-surface p-5">
              <h2 class="text-sm font-semibold text-ink">{{ t('trainer.formDetails') }}</h2>
              <p class="mt-1 text-sm text-muted">{{ t('trainer.formDetailsHint') }}</p>

              <div class="mt-4 space-y-4">
                <app-text-field
                  [label]="t('trainer.title')"
                  [formControl]="form.controls.title"
                  [error]="titleError()"
                  [showError]="submitted()"
                />
                <div>
                  <label class="block text-sm font-medium text-ink" for="course-description">
                    {{ t('trainer.description') }}
                  </label>
                  <textarea
                    id="course-description"
                    rows="5"
                    [formControl]="form.controls.description"
                    class="mt-1 w-full rounded-lg border border-line bg-surface px-3 py-2 text-sm text-ink focus:border-primary focus:outline-none focus:ring-2 focus:ring-primary/20"
                  ></textarea>
                </div>
                <div class="grid gap-4 sm:grid-cols-2">
                  <app-text-field
                    [label]="t('trainer.labels')"
                    [hint]="t('trainer.labelsHint')"
                    [formControl]="form.controls.labels"
                  />
                  <app-text-field
                    [label]="t('trainer.price')"
                    [hint]="t('trainer.priceHint')"
                    type="text"
                    [formControl]="form.controls.price"
                  />
                </div>
                @if (editing()) {
                  <p class="text-xs text-muted">{{ t('trainer.audienceLocked') }}</p>
                } @else {
                  <app-select-field
                    [label]="t('trainer.audience')"
                    [options]="audienceOptions"
                    [formControl]="form.controls.targetAudience"
                  />
                }
                <app-select-field
                  [label]="t('trainer.category')"
                  [placeholder]="t('trainer.categoryPlaceholder')"
                  [options]="categoryOptions()"
                  [error]="categoryError()"
                  [formControl]="form.controls.categoryId"
                />
              </div>
            </section>

            <section class="rounded-xl border border-line bg-surface p-5">
              <h2 class="text-sm font-semibold text-ink">{{ t('trainer.formCover') }}</h2>
              <p class="mt-1 text-sm text-muted">{{ t('trainer.formCoverHint') }}</p>

              <div class="mt-4 grid gap-4 sm:grid-cols-[220px_minmax(0,1fr)]">
                <div class="overflow-hidden rounded-lg border border-line bg-paper">
                  @if (coverVisible()) {
                    <img
                      [src]="coverPreview()"
                      alt=""
                      class="aspect-video w-full object-cover"
                      (error)="coverFailed.set(true)"
                    />
                  } @else {
                    <div class="flex aspect-video items-center justify-center text-xs text-muted">
                      {{ t('trainer.formNoCover') }}
                    </div>
                  }
                </div>
                <div class="space-y-3">
                  <app-picture-upload
                    [currentUrl]="coverPreview()"
                    (uploaded)="setCover($event)"
                    (removed)="clearCover()"
                  />
                  <p class="text-[11px] text-muted">{{ t('trainer.coverStorageHint') }}</p>
                  <app-text-field
                    [label]="t('trainer.thumbnail')"
                    [hint]="t('trainer.thumbnailHint')"
                    [formControl]="form.controls.thumbnailUrl"
                  />
                </div>
              </div>
            </section>

          </div>

          <aside class="space-y-4">
            <section class="rounded-xl border border-line bg-surface p-5">
              <div class="flex items-center justify-between gap-2">
                <h2 class="text-sm font-semibold text-ink">{{ t('trainer.formPublish') }}</h2>
                <app-status-badge [status]="status()" />
              </div>
              <p class="mt-3 text-sm text-muted">{{ statusHint() }}</p>

              @if (status() === 'REJECTED' && reviewNote()) {
                <div class="mt-3 rounded-lg border border-error/30 bg-error/5 p-3 text-sm text-error">
                  {{ reviewNote() }}
                </div>
              }

              <div class="mt-4 space-y-2">
                <app-button type="button" [compact]="true" [loading]="saving()" (click)="save()">
                  {{ editing() ? t('trainer.formSave') : t('trainer.formCreate') }}
                </app-button>
                @if (editing() && status() === 'REJECTED') {
                  <button
                    type="button"
                    class="inline-flex rounded-full border border-line px-3 py-1.5 text-xs font-semibold text-ink hover:border-primary hover:text-primary disabled:opacity-50"
                    [disabled]="resubmitting()"
                    (click)="resubmit()"
                  >{{ t('trainer.resubmit') }}</button>
                }
                <a
                  routerLink="/trainer/courses"
                  class="block rounded-full px-3 py-1.5 text-xs font-semibold text-muted hover:text-ink"
                >{{ t('trainer.formCancel') }}</a>
              </div>
            </section>

            <section class="rounded-xl border border-line bg-surface p-5">
              <h2 class="text-sm font-semibold text-ink">{{ t('trainer.formRulesTitle') }}</h2>
              <ul class="mt-2 list-disc space-y-1 pl-4 text-xs text-muted">
                <li>{{ t('trainer.formRule1') }}</li>
                <li>{{ t('trainer.formRule2') }}</li>
                <li>{{ t('trainer.formRule3') }}</li>
              </ul>
            </section>
          </aside>
        </div>
      }
    </section>
  `,
})
export class TrainerCourseFormPage {
  private trainer = inject(TrainerService);
  private router = inject(Router);
  private route = inject(ActivatedRoute);
  private toast = inject(ToastService);
  private lang = inject(LangService);
  private fb = inject(NonNullableFormBuilder);
  private categoryService = inject(CategoryService);

  private readonly params = toSignal(this.route.paramMap, {
    initialValue: this.route.snapshot.paramMap,
  });
  readonly courseId = computed(() => this.parseId(this.params().get('id')));
  readonly editing = computed(() => this.courseId() !== null);
  readonly loading = signal(false);
  readonly saving = signal(false);
  readonly resubmitting = signal(false);
  readonly submitted = signal(false);
  readonly errorMessage = signal('');
  readonly status = signal<CourseStatus>('PENDING');
  readonly reviewNote = signal<string | null>(null);
  readonly coverFailed = signal(false);

  readonly audienceOptions = [
    { value: 'OUTSIDER', label: this.t('courses.audience-OUTSIDER') },
    { value: 'INTERN', label: this.t('courses.audience-INTERN') },
  ];

  readonly form = this.fb.group({
    title: ['', [Validators.required, Validators.maxLength(200)]],
    description: [''],
    labels: [''],
    thumbnailUrl: [''],
    targetAudience: ['OUTSIDER' as 'INTERN' | 'OUTSIDER', [Validators.required]],
    price: [''],
    categoryId: ['', [Validators.required]],
  });

  readonly categories = signal<Category[]>([]);
  readonly categoryOptions = computed(() =>
    this.categories().map((category) => ({
      value: String(category.id),
      label: this.lang.lang() === 'fr' && category.nameFr ? category.nameFr : category.name,
    }))
  );

  private readonly formValues = toSignal(this.form.valueChanges, {
    initialValue: this.form.getRawValue(),
  });

  readonly coverPreview = computed(() => (this.formValues().thumbnailUrl ?? '').trim());
  readonly coverVisible = computed(() => this.coverPreview().length > 0 && !this.coverFailed());

  readonly titleError = computed(() => {
    this.submitted();
    this.formValues();
    const control = this.form.controls.title;
    return control.invalid && (this.submitted() || control.touched)
      ? this.t('error.required')
      : '';
  });

  readonly categoryError = computed(() => {
    this.submitted();
    this.formValues();
    const control = this.form.controls.categoryId;
    return control.invalid && (this.submitted() || control.touched)
      ? this.t('error.required')
      : '';
  });

  constructor() {
    this.categoryService.list().subscribe({
      next: (list) => this.categories.set(list),
      error: () => this.categories.set([]),
    });

    effect(() => {
      this.coverPreview();
      this.coverFailed.set(false);
    });

    this.route.paramMap.pipe(takeUntilDestroyed()).subscribe((params) => {
      const id = this.parseId(params.get('id'));
      if (id === null) {
        return;
      }
      this.loading.set(true);
      this.errorMessage.set('');
      this.trainer.courseDetail(id).subscribe({
        next: (course) => {
          this.status.set(course.status ?? 'PENDING');
          this.reviewNote.set(course.reviewNote ?? null);
          this.form.patchValue({
            title: course.title,
            description: course.description ?? '',
            labels: course.labels ?? '',
            thumbnailUrl: course.thumbnailUrl ?? '',
            targetAudience: course.targetAudience,
            price: course.price === null || course.price === undefined ? '' : String(course.price),
            categoryId: course.category ? String(course.category.id) : '',
          });
          this.loading.set(false);
        },
        error: () => {
          this.loading.set(false);
          this.errorMessage.set(this.t('error.fallback'));
        },
      });
    });
  }

  t(key: string): string {
    return this.lang.t(key);
  }

  statusHint(): string {
    switch (this.status()) {
      case 'APPROVED':
        return this.t('trainer.formApprovedHint');
      case 'REJECTED':
        return this.t('trainer.formRejectedHint');
      default:
        return this.t('trainer.formPendingHint');
    }
  }

  setCover(url: string): void {
    this.form.controls.thumbnailUrl.setValue(url);
  }

  clearCover(): void {
    this.coverFailed.set(false);
    this.form.controls.thumbnailUrl.setValue('');
  }

  save(): void {
    this.errorMessage.set('');
    this.submitted.set(true);
    this.form.markAllAsTouched();
    if (this.form.invalid) {
      return;
    }

    const values = this.form.getRawValue();
    const body: CourseFormValues = {
      title: values.title.trim(),
      description: values.description.trim(),
      labels: values.labels.trim(),
      thumbnailUrl: values.thumbnailUrl.trim(),
      price: values.price.trim(),
      categoryId: values.categoryId,
    };
    if (!this.editing()) {
      body.targetAudience = values.targetAudience;
    }

    this.saving.set(true);
    const id = this.courseId();
    const request =
      id === null
        ? this.trainer.createCourse(this.toBody(body, !this.editing()))
        : this.trainer.updateCourse(id, this.toBody(body, false));

    request.subscribe({
      next: (course) => {
        this.saving.set(false);
        this.status.set(course.status ?? 'PENDING');
        this.toast.success(this.t('toast.courseSaved'));
        void this.router.navigate(['/trainer/courses']);
      },
      error: () => {
        this.saving.set(false);
        this.errorMessage.set(this.t('error.fallback'));
      },
    });
  }

  resubmit(): void {
    const id = this.courseId();
    if (id === null) {
      return;
    }
    this.resubmitting.set(true);
    this.trainer.submitForReview(id).subscribe({
      next: (course) => {
        this.resubmitting.set(false);
        this.status.set(course.status ?? 'PENDING');
        this.reviewNote.set(null);
        this.toast.success(this.t('toast.courseSubmitted'));
      },
      error: () => {
        this.resubmitting.set(false);
        this.errorMessage.set(this.t('error.fallback'));
      },
    });
  }

  private toBody(values: CourseFormValues, withAudience: boolean) {
    const body: {
      title: string;
      description: string;
      labels: string;
      thumbnailUrl: string;
      price?: string;
      targetAudience?: string;
      categoryId?: string;
    } = {
      title: values.title,
      description: values.description,
      labels: values.labels,
      thumbnailUrl: values.thumbnailUrl,
    };
    if (values.price) {
      body.price = values.price;
    }
    if (values.categoryId) {
      body.categoryId = values.categoryId;
    }
    if (withAudience) {
      body.targetAudience = values.targetAudience;
    }
    return body;
  }

  private parseId(raw: string | null): number | null {
    if (!raw) {
      return null;
    }
    const value = Number(raw);
    return Number.isFinite(value) ? value : null;
  }
}
