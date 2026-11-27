import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { PublicTrainer, PublicTrainerService } from '../../trainers/public-trainer.service';
import { LangService } from '../../core/lang.service';
import { CourseCard } from '../../ui/course-card/course-card';
import { ErrorSlip } from '../../ui/error-slip/error-slip';

@Component({
  selector: 'app-trainer-public-page',
  imports: [RouterLink, CourseCard, ErrorSlip],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="mx-auto max-w-6xl px-8 py-8">
      @if (notFound()) {
        <div class="mx-auto mt-8 max-w-md rounded-xl border border-line bg-surface p-8 text-center shadow-card">
          <h1 class="text-lg font-semibold text-ink">{{ t('publicTrainer.notFound') }}</h1>
          <p class="mt-2 text-sm text-muted">{{ t('publicTrainer.notFoundHint') }}</p>
          <a routerLink="/courses" class="mt-6 inline-flex text-sm font-semibold text-primary hover:underline">
            {{ t('publicTrainer.cta') }}
          </a>
        </div>
      } @else if (error()) {
        <div class="mt-6"><app-error-slip [message]="t('error.unreachable')" /></div>
      } @else if (loading()) {
        <div class="h-40 animate-pulse rounded-xl bg-line"></div>
      } @else if (trainer(); as person) {
        <div class="flex flex-wrap items-center gap-6 rounded-2xl border border-line bg-surface p-6 shadow-card">
          @if (person.profilePictureUrl && !avatarFailed()) {
            <img
              [src]="person.profilePictureUrl"
              [alt]="fullName()"
              class="h-24 w-24 rounded-full object-cover"
              (error)="avatarFailed.set(true)"
            />
          } @else {
            <div class="flex h-24 w-24 items-center justify-center rounded-full bg-primary-soft text-2xl font-bold text-primary">
              {{ initials() }}
            </div>
          }
          <div class="min-w-0 flex-1">
            <p class="text-xs font-semibold uppercase tracking-wide text-muted">{{ t('publicTrainer.label') }}</p>
            <h1 class="mt-1 text-[28px] font-bold text-ink">{{ fullName() }}</h1>
            <p class="mt-2 max-w-2xl whitespace-pre-line text-sm text-muted">
              {{ person.bio || t('publicTrainer.noBio') }}
            </p>
          </div>
        </div>

        <h2 class="mt-10 text-xl font-semibold text-ink">{{ t('publicTrainer.courses') }}</h2>
        @if (person.courses.length === 0) {
          <p class="mt-3 text-sm text-muted">{{ t('publicTrainer.noCourses') }}</p>
        } @else {
          <div class="mt-4 grid grid-cols-1 items-start gap-6 md:grid-cols-2 lg:grid-cols-3">
            @for (course of person.courses; track course.id) {
              <app-course-card [course]="course" />
            }
          </div>
        }
      }
    </section>
  `,
})
export class TrainerPublicPage {
  private readonly route = inject(ActivatedRoute);
  private readonly trainerService = inject(PublicTrainerService);
  private readonly lang = inject(LangService);

  readonly trainer = signal<PublicTrainer | null>(null);
  readonly loading = signal(true);
  readonly error = signal(false);
  readonly notFound = signal(false);
  readonly avatarFailed = signal(false);

  readonly fullName = computed(() => {
    const person = this.trainer();
    return person ? `${person.firstName} ${person.lastName}`.trim() : '';
  });

  readonly initials = computed(() => {
    const person = this.trainer();
    if (!person) {
      return '';
    }
    return ((person.firstName?.[0] ?? '') + (person.lastName?.[0] ?? '')).toUpperCase();
  });

  constructor() {
    this.route.paramMap.pipe(takeUntilDestroyed()).subscribe((params) => {
      const id = Number(params.get('id'));
      this.loading.set(true);
      this.error.set(false);
      this.notFound.set(false);
      this.avatarFailed.set(false);
      if (!Number.isFinite(id)) {
        this.loading.set(false);
        this.notFound.set(true);
        return;
      }
      this.trainerService.profile(id).subscribe({
        next: (person) => {
          this.trainer.set(person);
          this.loading.set(false);
        },
        error: (err) => {
          this.loading.set(false);
          if (err?.status === 404) {
            this.notFound.set(true);
          } else {
            this.error.set(true);
          }
        },
      });
    });
  }

  t(key: string): string {
    return this.lang.t(key);
  }
}
