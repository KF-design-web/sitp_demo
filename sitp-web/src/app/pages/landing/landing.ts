import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import {
  LucideAngularModule,
  Award,
  Compass,
  GraduationCap,
  Quote,
  Search,
  ShieldCheck,
  Ship,
} from 'lucide-angular';
import { LangService } from '../../core/lang.service';
import { CategoryService } from '../../categories/category.service';
import { CourseService } from '../../courses/courses.service';
import { Category, CourseSummary, PublicStats } from '../../courses/courses.models';
import { CountUp } from '../../ui/count-up/count-up';
import { CourseCard } from '../../ui/course-card/course-card';
import { RevealDirective } from '../../ui/reveal/reveal.directive';

@Component({
  selector: 'app-landing-page',
  imports: [RouterLink, LucideAngularModule, CountUp, CourseCard, RevealDirective],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="mx-auto max-w-7xl px-8 pb-10 pt-12 md:px-4">
      <div class="relative overflow-hidden rounded-2xl border border-white/10 bg-night shadow-card">
        <img
          src="landing/hero-port.webp"
          [alt]="t('landing.heroImageAlt')"
          width="1600"
          height="900"
          loading="eager"
          fetchpriority="high"
          class="hero-settle absolute inset-0 h-full w-full object-cover object-center"
        />
        <div
          class="absolute inset-0 bg-gradient-to-r from-night/95 via-night/85 to-night/25"
          aria-hidden="true"
        ></div>
        <div
          class="absolute inset-0 bg-gradient-to-t from-night/85 via-night/20 to-night/15"
          aria-hidden="true"
        ></div>

        <div
          class="relative grid min-h-[600px] items-center gap-10 p-8 md:grid-cols-[1.15fr_0.85fr] md:p-12"
        >
          <div>
            <p class="text-xs font-semibold uppercase tracking-wide text-accent-soft">
              {{ t('landing.eyebrow') }}
            </p>
            <h1 class="mt-3 max-w-2xl text-4xl font-bold leading-tight text-white md:text-5xl">
              {{ t('landing.heroTitle') }}
            </h1>
            <p class="mt-4 max-w-xl text-base text-white/80">{{ t('landing.heroText') }}</p>

            <form
              class="mt-6 flex max-w-xl gap-2"
              (submit)="onSearch(search.value); $event.preventDefault()"
            >
              <label class="sr-only" for="landing-search">{{
                t('shell.searchPlaceholder')
              }}</label>
              <div class="relative min-w-0 flex-1">
                <span
                  class="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-muted"
                  aria-hidden="true"
                >
                  <lucide-icon [img]="Search" [size]="18" />
                </span>
                <input
                  #search
                  id="landing-search"
                  type="search"
                  class="w-full rounded-lg border border-white/20 bg-white/95 py-2.5 pl-10 pr-3 text-sm text-ink placeholder:text-muted focus:border-accent focus:outline-none focus:ring-2 focus:ring-accent/40"
                  [placeholder]="t('shell.searchPlaceholder')"
                />
              </div>
              <button
                type="submit"
                class="rounded-lg border border-white/20 bg-white/10 px-4 py-2.5 text-sm font-semibold text-white backdrop-blur transition-colors hover:bg-white/20 focus:outline-none focus:ring-2 focus:ring-white/70"
              >
                {{ t('landing.search') }}
              </button>
            </form>

            <div class="mt-5 flex flex-wrap items-center gap-3">
              <a
                routerLink="/courses"
                class="inline-flex items-center justify-center rounded-lg bg-white px-5 py-2.5 text-sm font-semibold text-night shadow-button transition-colors hover:bg-accent-soft focus:outline-none focus:ring-2 focus:ring-white"
              >
                {{ t('landing.browse') }} →
              </a>
              <a
                routerLink="/teach"
                class="inline-flex items-center justify-center rounded-lg border border-white/25 bg-white/10 px-4 py-2.5 text-sm font-semibold text-white backdrop-blur transition-colors hover:border-white/50 hover:bg-white/15 focus:outline-none focus:ring-2 focus:ring-white/70"
              >
                {{ t('landing.teach') }}
              </a>
            </div>

            @if (stats(); as s) {
              <dl class="mt-8 flex flex-wrap gap-8">
                @if (s.publishedCourses > 0) {
                  <div>
                    <dd class="text-2xl font-bold text-white">
                      <app-count-up [value]="s.publishedCourses" />
                    </dd>
                    <dt class="text-xs font-medium text-white/60">
                      {{ t('landing.statsCourses') }}
                    </dt>
                  </div>
                }
                @if (s.instructors > 0) {
                  <div>
                    <dd class="text-2xl font-bold text-white">
                      <app-count-up [value]="s.instructors" />
                    </dd>
                    <dt class="text-xs font-medium text-white/60">
                      {{ t('landing.statsInstructors') }}
                    </dt>
                  </div>
                }
              </dl>
            }

            <div class="mt-6 flex flex-wrap gap-2 md:hidden">
              <span
                class="inline-flex items-center gap-2 rounded-full border border-white/15 bg-white/10 px-3 py-1.5 text-[11px] font-semibold text-white backdrop-blur"
              >
                <lucide-icon [img]="Ship" [size]="14" class="text-accent-soft" />
                {{ t('landing.heroChip') }}
              </span>
              <span
                class="inline-flex items-center gap-2 rounded-full border border-white/15 bg-white/10 px-3 py-1.5 text-[11px] font-semibold text-white backdrop-blur"
              >
                <lucide-icon [img]="ShieldCheck" [size]="14" class="text-accent-soft" />
                {{ t('landing.heroVerified') }}
              </span>
            </div>
          </div>

          <div class="relative hidden min-h-[420px] md:block" appReveal>
            <div
              class="absolute right-0 top-0 inline-flex items-center gap-2 rounded-full border border-white/15 bg-white/10 px-3 py-1.5 text-[11px] font-semibold text-white shadow-card backdrop-blur"
            >
              <lucide-icon [img]="Ship" [size]="14" class="text-accent-soft" />
              <span>{{ t('landing.heroChip') }}</span>
            </div>

            <div
              class="float-soft absolute bottom-0 right-6 w-28 overflow-hidden rounded-xl border-4 border-white/20 shadow-2xl lg:w-32"
            >
              <img
                src="landing/badge.webp"
                [alt]="t('landing.badgeAlt')"
                width="700"
                height="1050"
                loading="lazy"
                decoding="async"
                class="aspect-[2/3] w-full object-cover"
              />
            </div>

            <div
              class="absolute bottom-10 left-0 inline-flex items-center gap-2 rounded-xl border border-white/15 bg-white/10 px-3 py-2 text-white shadow-xl backdrop-blur"
            >
              <lucide-icon [img]="ShieldCheck" [size]="18" class="text-accent-soft" />
              <span class="text-[11px] font-semibold">{{ t('landing.heroVerified') }}</span>
            </div>
          </div>
        </div>
      </div>
    </section>

    <section class="mx-auto max-w-7xl px-8 md:px-4">
      <div
        class="flex flex-wrap items-center justify-center gap-x-4 gap-y-2 rounded-xl border border-line bg-surface px-6 py-4 text-xs text-muted"
        appReveal
      >
        <span class="font-semibold uppercase tracking-wide">{{ t('landing.sponsorPrefix') }}</span>
        <img src="logo/sitp-logo.webp" [alt]="t('landing.sponsorAlt')" class="h-7 w-auto" />
        <span class="hidden h-3 w-px bg-line sm:inline-block" aria-hidden="true"></span>
        <span>{{ t('landing.sponsorText') }}</span>
      </div>
    </section>

    <section class="mx-auto max-w-7xl px-8 pt-10 md:px-4">
      <div class="flex flex-wrap items-end justify-between gap-3" appReveal>
        <div>
          <h2 class="text-xl font-bold text-ink">{{ t('landing.whyTitle') }}</h2>
          <p class="mt-1 text-sm text-muted">{{ t('landing.whyText') }}</p>
        </div>
      </div>

      <div class="mt-4 grid gap-3 sm:grid-cols-3">
        <div class="rounded-xl bg-primary-soft p-5" appReveal>
          <lucide-icon [img]="GraduationCap" [size]="24" class="text-primary" />
          <p class="mt-3 text-sm font-semibold text-ink">{{ t('landing.card1Title') }}</p>
          <p class="mt-1 text-xs text-ink/80">{{ t('landing.card1Text') }}</p>
        </div>
        <div class="reveal-delay-1 rounded-xl bg-accent-soft p-5" appReveal>
          <lucide-icon [img]="Compass" [size]="24" class="text-accent-dark" />
          <p class="mt-3 text-sm font-semibold text-ink">{{ t('landing.card2Title') }}</p>
          <p class="mt-1 text-xs text-ink/80">{{ t('landing.card2Text') }}</p>
        </div>
        <div class="reveal-delay-2 rounded-xl border border-line bg-surface p-5" appReveal>
          <lucide-icon [img]="Award" [size]="24" class="text-primary" />
          <p class="mt-3 text-sm font-semibold text-ink">{{ t('landing.card3Title') }}</p>
          <p class="mt-1 text-xs text-muted">{{ t('landing.card3Text') }}</p>
        </div>
      </div>
    </section>

    <section class="mx-auto max-w-7xl px-8 pt-12 md:px-4">
      <div class="relative overflow-hidden rounded-2xl shadow-card" appReveal>
        <img
          src="landing/field-work.webp"
          [alt]="t('landing.fieldImageAlt')"
          width="1400"
          height="931"
          loading="lazy"
          decoding="async"
          class="h-[340px] w-full object-cover md:h-[440px]"
        />
        <div
          class="absolute inset-0 bg-gradient-to-t from-black/85 via-black/45 to-transparent"
          aria-hidden="true"
        ></div>
        <div class="absolute inset-x-0 bottom-0 p-7 md:p-12">
          <p class="text-xs font-semibold uppercase tracking-wide text-accent-soft">
            {{ t('landing.fieldEyebrow') }}
          </p>
          <h2 class="mt-2 max-w-2xl text-2xl font-bold text-white md:text-3xl">
            {{ t('landing.fieldTitle') }}
          </h2>
          <p class="mt-3 max-w-2xl text-sm text-white/85">{{ t('landing.fieldText') }}</p>
          <a
            routerLink="/courses"
            class="mt-5 inline-flex items-center gap-2 rounded-full bg-surface px-5 py-2.5 text-sm font-semibold text-primary shadow-button transition hover:-translate-y-px hover:shadow-button-hover focus:outline-none focus:ring-2 focus:ring-white"
          >
            {{ t('landing.fieldCta') }} <span aria-hidden="true">→</span>
          </a>
        </div>
      </div>
    </section>

    <section class="mx-auto max-w-7xl px-8 pt-12 md:px-4">
      <div class="grid items-center gap-8 md:grid-cols-2">
        <div class="relative overflow-hidden rounded-2xl shadow-card" appReveal>
          <img
            src="landing/certificate.webp"
            [alt]="t('landing.certImageAlt')"
            width="1000"
            height="1500"
            loading="lazy"
            decoding="async"
            class="aspect-[3/4] w-full object-cover md:aspect-[4/5]"
          />
          <div
            class="absolute inset-0 bg-gradient-to-t from-black/80 via-black/15 to-transparent"
            aria-hidden="true"
          ></div>
          <div class="absolute bottom-0 left-0 p-6">
            <span
              class="inline-flex items-center gap-2 rounded-full bg-white/15 px-3 py-1 text-xs font-semibold text-white backdrop-blur"
            >
              <lucide-icon [img]="ShieldCheck" [size]="14" />
              {{ t('landing.certBadge') }}
            </span>
          </div>
        </div>

        <div appReveal class="reveal-delay-1">
          <p class="text-xs font-semibold uppercase tracking-wide text-accent-dark">
            {{ t('landing.certEyebrow') }}
          </p>
          <h2 class="mt-2 text-2xl font-bold text-ink md:text-3xl">
            {{ t('landing.certTitle') }}
          </h2>
          <p class="mt-3 text-sm text-muted">{{ t('landing.certText') }}</p>

          <form
            class="mt-5 flex max-w-sm gap-2"
            (submit)="verify(serial.value); $event.preventDefault()"
          >
            <label class="sr-only" for="landing-serial">{{ t('landing.certPlaceholder') }}</label>
            <input
              #serial
              id="landing-serial"
              type="text"
              [placeholder]="t('landing.certPlaceholder')"
              class="w-full min-w-0 rounded-lg border border-line bg-bg px-3 py-2.5 text-sm text-ink placeholder:text-muted focus:border-primary focus:outline-none focus:ring-2 focus:ring-primary/30"
            />
            <button
              type="submit"
              class="shrink-0 rounded-lg bg-primary px-4 py-2.5 text-sm font-semibold text-white shadow-button transition hover:bg-primary-dark focus:outline-none focus:ring-2 focus:ring-primary"
            >
              {{ t('landing.certVerify') }}
            </button>
          </form>
        </div>
      </div>
    </section>

    <section class="mx-auto max-w-7xl px-8 pt-12 md:px-4">
      <div class="relative overflow-hidden rounded-2xl shadow-card" appReveal>
        <img
          src="landing/community-selfie.webp"
          [alt]="t('landing.communityImageAlt')"
          width="1400"
          height="1050"
          loading="lazy"
          decoding="async"
          class="h-[380px] w-full object-cover md:h-[460px]"
        />
        <div
          class="absolute inset-0 bg-gradient-to-r from-white via-white/90 to-white/10 md:via-white/80 md:to-transparent"
          aria-hidden="true"
        ></div>
        <div class="absolute inset-y-0 left-0 flex max-w-xl flex-col justify-center p-7 md:p-12">
          <p class="text-xs font-semibold uppercase tracking-wide text-accent-dark">
            {{ t('landing.communityEyebrow') }}
          </p>
          <h2 class="mt-2 text-2xl font-bold text-ink md:text-3xl">
            {{ t('landing.communityTitle') }}
          </h2>
          <p class="mt-3 text-sm text-ink/75">{{ t('landing.communityText') }}</p>
        </div>
      </div>
    </section>

    <section class="mx-auto max-w-7xl px-8 pt-12 md:px-4">
      <div class="relative overflow-hidden rounded-2xl shadow-card" appReveal>
        <img
          src="landing/port-band.webp"
          [alt]="t('landing.bandImageAlt')"
          width="1600"
          height="900"
          loading="lazy"
          decoding="async"
          class="h-[300px] w-full object-cover md:h-[400px]"
        />
        <div
          class="absolute inset-0 bg-gradient-to-t from-black/85 via-black/40 to-transparent"
          aria-hidden="true"
        ></div>
        <div class="absolute inset-x-0 bottom-0 p-7 md:p-12">
          <p class="text-xs font-semibold uppercase tracking-wide text-accent-soft">
            {{ t('landing.bandEyebrow') }}
          </p>
          <h2 class="mt-2 max-w-3xl text-2xl font-bold text-white md:text-3xl">
            {{ t('landing.bandTitle') }}
          </h2>
        </div>
      </div>
    </section>

    @if (featured().length > 0) {
      <section class="mx-auto max-w-7xl px-8 pt-12 md:px-4">
        <div class="flex flex-wrap items-end justify-between gap-3" appReveal>
          <div>
            <h2 class="text-xl font-bold text-ink">{{ t('landing.featuredTitle') }}</h2>
            <p class="mt-1 text-sm text-muted">{{ t('landing.featuredText') }}</p>
          </div>
          <a
            routerLink="/courses"
            class="text-sm font-semibold text-primary hover:text-primary-dark"
          >
            {{ t('landing.featuredAll') }} →
          </a>
        </div>

        <div class="mt-5 grid grid-cols-1 items-start gap-6 md:grid-cols-2 lg:grid-cols-3">
          @for (course of featured(); track course.id) {
            <app-course-card [course]="course" appReveal />
          }
        </div>
      </section>
    }

    <section class="mx-auto max-w-7xl px-8 pt-12 md:px-4">
      <div class="relative overflow-hidden rounded-2xl shadow-card" appReveal>
        <img
          src="landing/trainer-cta.webp"
          [alt]="t('landing.trainerImageAlt')"
          width="1400"
          height="933"
          loading="lazy"
          decoding="async"
          class="h-[320px] w-full object-cover md:h-[400px]"
        />
        <div
          class="absolute inset-0 bg-gradient-to-r from-black/85 via-black/55 to-black/5"
          aria-hidden="true"
        ></div>
        <div class="absolute inset-y-0 left-0 flex max-w-xl flex-col justify-center p-7 md:p-12">
          <p class="text-xs font-semibold uppercase tracking-wide text-accent-soft">
            {{ t('landing.trainerEyebrow') }}
          </p>
          <h2 class="mt-2 text-2xl font-bold text-white md:text-3xl">
            {{ t('landing.trainerTitle') }}
          </h2>
          <p class="mt-3 text-sm text-white/85">{{ t('landing.trainerText') }}</p>
          <a
            routerLink="/teach"
            class="mt-5 inline-flex w-fit items-center gap-2 rounded-full bg-accent px-5 py-2.5 text-sm font-semibold text-white shadow-button transition hover:-translate-y-px hover:bg-accent-dark focus:outline-none focus:ring-2 focus:ring-white"
          >
            {{ t('landing.trainerCta') }} <span aria-hidden="true">→</span>
          </a>
        </div>
      </div>
    </section>

    <section class="mx-auto max-w-7xl px-8 pt-12 md:px-4">
      <div
        class="grid overflow-hidden rounded-2xl border border-line bg-surface shadow-card md:grid-cols-[minmax(0,340px)_1fr]"
        appReveal
      >
        <div class="relative min-h-[420px] md:min-h-[460px]">
          <img
            src="landing/developer.webp"
            [alt]="t('landing.testimonialImageAlt')"
            width="450"
            height="600"
            loading="lazy"
            decoding="async"
            class="absolute inset-0 h-full w-full object-cover object-[center_25%]"
          />
          <div
            class="absolute inset-0 bg-gradient-to-t from-black/85 via-black/25 to-transparent"
            aria-hidden="true"
          ></div>
          <div class="absolute inset-x-0 bottom-0 p-6">
            <span
              class="inline-flex rounded-full border border-white/15 bg-white/15 px-3 py-1 text-[11px] font-semibold text-white backdrop-blur"
            >
              {{ t('landing.testimonialTag') }}
            </span>
            <p class="mt-3 text-lg font-semibold text-white">
              {{ t('landing.testimonialName') }}
            </p>
            <p class="text-xs text-white/75">{{ t('landing.testimonialRole') }}</p>
            <p class="mt-1 text-[10px] uppercase tracking-wide text-white/50">
              {{ t('landing.testimonialPhotoNote') }}
            </p>
          </div>
        </div>

        <div class="relative flex flex-col justify-center p-7 md:p-12">
          <lucide-icon [img]="Quote" [size]="36" class="text-accent" />
          <blockquote class="mt-4 max-w-2xl text-lg font-medium leading-relaxed text-ink md:text-xl">
            “{{ t('landing.testimonialQuote') }}”
          </blockquote>
          <div class="mt-6 flex flex-wrap items-center gap-4">
            <a
              routerLink="/courses"
              class="inline-flex items-center gap-2 rounded-lg bg-primary px-5 py-2.5 text-sm font-semibold text-white shadow-button transition-colors hover:bg-primary-dark focus:outline-none focus:ring-2 focus:ring-primary focus:ring-offset-2"
            >
              {{ t('landing.testimonialCta') }} <span aria-hidden="true">→</span>
            </a>
            <a
              routerLink="/verify/SITP-2026-000002"
              class="inline-flex items-center gap-2 text-sm font-semibold text-primary hover:text-primary-dark"
            >
              <lucide-icon [img]="ShieldCheck" [size]="16" />
              {{ t('landing.testimonialVerify') }}
            </a>
          </div>
        </div>
      </div>
    </section>

    <section class="mx-auto max-w-7xl px-8 pb-0 pt-12 md:px-4">
      <div class="flex flex-wrap items-end justify-between gap-3" appReveal>
        <div>
          <h2 class="text-xl font-bold text-ink">{{ t('landing.categoriesTitle') }}</h2>
          <p class="mt-1 text-sm text-muted">{{ t('landing.categoriesText') }}</p>
        </div>
        <a
          routerLink="/categories"
          class="text-sm font-semibold text-primary hover:text-primary-dark"
        >
          {{ t('landing.allCategories') }} →
        </a>
      </div>
      <div class="mt-4 flex flex-wrap gap-2">
        @for (category of categories(); track category.slug) {
          <a
            [routerLink]="['/categories', category.slug]"
            class="rounded-full border border-line bg-surface px-4 py-2 text-sm font-medium text-ink transition-colors hover:border-primary hover:text-primary focus:outline-none focus:ring-2 focus:ring-primary"
          >
            {{ categoryLabel(category) }}
            <span class="ml-1 text-xs text-muted">{{ category.courseCount }}</span>
          </a>
        }
      </div>
      <p class="mt-8 rounded-lg border border-dashed border-line bg-surface p-4 text-xs text-muted">
        {{ t('landing.note') }}
      </p>
    </section>

    <section class="mx-auto max-w-7xl px-8 pb-14 pt-12 md:px-4">
      <div class="rounded-2xl border border-line bg-surface p-6 shadow-card md:p-8" appReveal>
        <div class="flex flex-wrap items-end justify-between gap-4">
          <div class="max-w-2xl">
            <p
              class="inline-flex items-center gap-2 text-xs font-semibold uppercase tracking-wide text-accent-dark"
            >
              <lucide-icon [img]="Ship" [size]="16" />
              {{ t('landing.sponsorsEyebrow') }}
            </p>
            <h2 class="mt-2 text-xl font-bold text-ink md:text-2xl">
              {{ t('landing.sponsorsTitle') }}
            </h2>
            <p class="mt-1 text-sm text-muted">{{ t('landing.sponsorsText') }}</p>
          </div>
          <span
            class="rounded-full border border-dashed border-line bg-bg px-3 py-1 text-[11px] font-semibold text-muted"
          >
            {{ t('landing.sponsorsDemo') }}
          </span>
        </div>

        <div class="sponsor-marquee mt-6 overflow-hidden">
          <div class="sponsor-track">
            <div class="sponsor-set">
              @for (sponsor of sponsors; track sponsor.name) {
                <article
                  class="w-[272px] shrink-0 rounded-xl border border-line bg-bg p-4 sm:w-[300px]"
                >
                  <div class="flex items-center gap-3">
                    <span
                      class="grid h-10 w-10 shrink-0 place-items-center rounded-lg bg-primary-soft text-xs font-bold text-primary"
                    >
                      {{ sponsor.initials }}
                    </span>
                    <div class="min-w-0">
                      <p class="truncate text-sm font-semibold text-ink">{{ sponsor.name }}</p>
                      <p class="text-[11px] text-muted">{{ sponsor.focus }}</p>
                    </div>
                  </div>
                  <div class="mt-3 border-t border-line pt-3 text-[11px] leading-relaxed">
                    <p class="font-medium text-ink">{{ sponsor.contact }}</p>
                    <p class="truncate text-primary">{{ sponsor.email }}</p>
                  </div>
                </article>
              }
            </div>
            <div class="sponsor-set sponsor-set--duplicate" aria-hidden="true">
              @for (sponsor of sponsors; track sponsor.name) {
                <article
                  class="w-[272px] shrink-0 rounded-xl border border-line bg-bg p-4 sm:w-[300px]"
                >
                  <div class="flex items-center gap-3">
                    <span
                      class="grid h-10 w-10 shrink-0 place-items-center rounded-lg bg-primary-soft text-xs font-bold text-primary"
                    >
                      {{ sponsor.initials }}
                    </span>
                    <div class="min-w-0">
                      <p class="truncate text-sm font-semibold text-ink">{{ sponsor.name }}</p>
                      <p class="text-[11px] text-muted">{{ sponsor.focus }}</p>
                    </div>
                  </div>
                  <div class="mt-3 border-t border-line pt-3 text-[11px] leading-relaxed">
                    <p class="font-medium text-ink">{{ sponsor.contact }}</p>
                    <p class="truncate text-primary">{{ sponsor.email }}</p>
                  </div>
                </article>
              }
            </div>
          </div>
        </div>

        <div
          class="mt-5 flex flex-wrap items-center justify-between gap-3 border-t border-line pt-4 text-xs text-muted"
        >
          <p class="flex flex-wrap items-center gap-x-2 gap-y-1">
            <span>{{ t('landing.sponsorsContact') }}</span>
            <a
              href="mailto:partners@sitp.example"
              class="font-semibold text-primary hover:text-primary-dark"
              >partners@sitp.example</a
            >
            <span aria-hidden="true">·</span>
            <a
              href="mailto:training@sitp.example"
              class="font-semibold text-primary hover:text-primary-dark"
              >training@sitp.example</a
            >
          </p>
          <a routerLink="/teach" class="font-semibold text-primary hover:text-primary-dark">
            {{ t('landing.sponsorsCta') }} →
          </a>
        </div>
      </div>
    </section>
  `,
})
export class LandingPage {
  private readonly router = inject(Router);
  private readonly lang = inject(LangService);
  private readonly categoryService = inject(CategoryService);
  private readonly courseService = inject(CourseService);

  protected readonly categories = signal<Category[]>([]);
  protected readonly stats = signal<PublicStats | null>(null);
  protected readonly courses = signal<CourseSummary[]>([]);
  protected readonly featured = computed(() => this.courses().slice(0, 3));

  protected readonly sponsors = [
    {
      initials: 'DF',
      name: 'Douala Freightline',
      focus: 'Ocean & inland freight',
      contact: 'A. Njoya, partnerships',
      email: 'a.njoya@freightline.example',
    },
    {
      initials: 'AC',
      name: 'Atlantic Cargo Bridge',
      focus: 'Port agency & clearing',
      contact: 'M. Eto’o, operations',
      email: 'm.etoo@acbridge.example',
    },
    {
      initials: 'KP',
      name: 'Kribi Port Services',
      focus: 'Terminal handling',
      contact: 'S. Mbarga, terminal desk',
      email: 's.mbarga@kribiport.example',
    },
    {
      initials: 'SL',
      name: 'Sahel Logistics Group',
      focus: 'Corridor trucking',
      contact: 'L. Abakar, corridor desk',
      email: 'l.abakar@sahellog.example',
    },
    {
      initials: 'WM',
      name: 'Wouri Maritime Academy',
      focus: 'Maritime training',
      contact: 'C. Tchoumi, training',
      email: 'c.tchoumi@wouri.example',
    },
    {
      initials: 'BC',
      name: 'Bonabéri Container Terminal',
      focus: 'Container yard',
      contact: 'P. Nguemo, yard office',
      email: 'p.nguemo@bct.example',
    },
  ];

  constructor() {
    this.categoryService.list().subscribe({
      next: (list) => this.categories.set(list),
      error: () => this.categories.set([]),
    });
    this.categoryService.stats().subscribe({
      next: (value) => this.stats.set(value),
      error: () => this.stats.set(null),
    });
    this.courseService.getAll().subscribe({
      next: (list) => this.courses.set(list ?? []),
      error: () => this.courses.set([]),
    });
  }

  protected t(key: string): string {
    return this.lang.t(key);
  }

  protected categoryLabel(category: Category): string {
    return this.lang.lang() === 'fr' && category.nameFr ? category.nameFr : category.name;
  }

  protected onSearch(value: string): void {
    const query = value.trim();
    if (query.length === 0) {
      void this.router.navigate(['/courses']);
      return;
    }
    void this.router.navigate(['/search'], { queryParams: { q: query } });
  }

  protected verify(serial: string): void {
    const value = serial.trim();
    if (value.length === 0) {
      return;
    }
    void this.router.navigate(['/verify', value]);
  }

  protected readonly Award = Award;
  protected readonly Compass = Compass;
  protected readonly GraduationCap = GraduationCap;
  protected readonly Quote = Quote;
  protected readonly Search = Search;
  protected readonly ShieldCheck = ShieldCheck;
  protected readonly Ship = Ship;
}
