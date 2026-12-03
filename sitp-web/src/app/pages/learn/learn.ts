import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  OnDestroy,
  OnInit,
  computed,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { DomSanitizer, SafeResourceUrl } from '@angular/platform-browser';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { CourseService } from '../../courses/courses.service';
import { ChapterSummary, CourseDetail } from '../../courses/courses.models';
import { parseVideoEmbed } from '../../core/video-embed';
import { LangService } from '../../core/lang.service';
import { ToastService } from '../../core/toast.service';
import { NotesService } from '../../notes/notes.service';
import { ChapterNote } from '../../notes/notes.models';
import { ProgressService } from '../../progress/progress.service';
import { QuizService } from '../../quiz/quiz.service';
import {
  Quiz,
  QuizAttempt,
  QuizQuestion,
  QuizQuestionResult,
  QuizResult,
} from '../../quiz/quiz.models';
import { CrumbLabelService } from '../../core/crumb-label.service';
import { Button } from '../../ui/button/button';
import { ErrorSlip } from '../../ui/error-slip/error-slip';
import { InfinityLoader } from '../../ui/infinity-loader/infinity-loader';
import { AttachedCodeRunner } from '../../coding/attached-code-runner';
import { CodingService } from '../../coding/coding.service';
import { CodingDraft, CodingExercise, CodingSave } from '../../coding/coding.models';
import { ExamService } from '../../exam/exam.service';
import { ExamResult, ExamStart, ExamSummary } from '../../exam/exam.models';
import { ExamRoom } from '../../exam/exam-room';
import { AssessmentService } from '../../assessment/assessment.service';
import { CourseResult } from '../../assessment/assessment.models';

type CodingOpenKind = 'lesson' | 'quiz';

interface YouTubePlayerHandle {
  destroy(): void;
  getCurrentTime(): number;
  seekTo(seconds: number, allowSeekAhead: boolean): void;
}

interface YouTubeApi {
  Player: new (element: Element, options: unknown) => YouTubePlayerHandle;
}

declare global {
  interface Window {
    YT?: YouTubeApi;
    onYouTubeIframeAPIReady?: () => void;
  }
}

@Component({
  selector: 'app-learn-page',
  imports: [RouterLink, Button, ErrorSlip, InfinityLoader, AttachedCodeRunner, ExamRoom],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="mx-auto max-w-6xl px-4 py-8">
      @if (loading()) {
        <app-infinity-loader />
      } @else if (forbidden()) {
        <div class="mx-auto mt-8 max-w-md rounded-xl border border-line bg-surface p-8 text-center shadow-card">
          <h1 class="text-lg font-semibold text-ink">{{ t('learn.locked-title') }}</h1>
          <p class="mt-2 text-sm text-muted">{{ t('learn.locked-text') }}</p>
          <div class="mt-6">
            <a
              [routerLink]="['/courses', courseId()]"
              class="inline-flex items-center rounded-xl bg-primary px-5 py-3 text-sm font-semibold text-white hover:bg-primary-dark"
            >
              {{ t('learn.open-course') }}
            </a>
          </div>
        </div>
      } @else if (error()) {
        <div class="mx-auto mt-8 max-w-md rounded-xl border border-line bg-surface p-8 text-center shadow-card">
          <h1 class="text-lg font-semibold text-ink">{{ t('learn.error-title') }}</h1>
          <div class="mt-4">
            <app-error-slip [message]="t('error.unreachable')" />
          </div>
          <div class="mt-4">
            <app-button variant="secondary" (click)="retry()">{{ t('learn.retry') }}</app-button>
          </div>
        </div>
      } @else if (course(); as c) {
        @if (chapter(); as ch) {
          <a [routerLink]="['/courses', c.id]" class="text-sm font-medium text-muted hover:text-ink hover:underline">
            ← {{ t('learn.back-to-course') }}
          </a>

          <div class="mt-4 grid gap-6 lg:grid-cols-[minmax(0,1fr)_340px]">
            <div class="min-w-0">
              <div class="relative aspect-video overflow-hidden rounded-2xl bg-black shadow-card">
                @if (embed().kind === 'youtube') {
                  <div #ytHost class="h-full w-full"></div>
                } @else if (embed().kind === 'vimeo') {
                  <iframe
                    class="h-full w-full"
                    [src]="playerSrc()"
                    [title]="tText(ch.title)"
                    allow="autoplay; fullscreen; picture-in-picture"
                    allowfullscreen
                  ></iframe>
                } @else if (embed().kind === 'direct') {
                  <video
                    #videoEl
                    class="h-full w-full"
                    controls
                    playsinline
                    [src]="embed().src"
                    (timeupdate)="onTimeUpdate($event)"
                    (loadeddata)="onVideoLoaded()"
                    (ended)="onVideoEnded()"
                    (error)="videoFailed.set(true)"
                  ></video>
                } @else {
                  <div class="flex h-full flex-col items-center justify-center gap-3 p-6 text-center">
                    <svg viewBox="0 0 24 24" class="h-12 w-12 text-white/40" fill="currentColor" aria-hidden="true">
                      <path d="M8 5v14l11-7z" />
                    </svg>
                    <p class="max-w-md text-sm text-white/70">
                      {{ ch.videoUrl ? t('learn.unplayable') : t('learn.no-video') }}
                    </p>
                  </div>
                }

                @if (videoFailed()) {
                  <div class="absolute inset-0 flex flex-col items-center justify-center gap-3 bg-black/85 p-6 text-center">
                    <p class="text-base font-semibold text-white">{{ t('learn.video-error-title') }}</p>
                    <p class="max-w-md text-sm text-white/70">{{ t('learn.video-error-text') }}</p>
                    @if (embed().externalUrl) {
                      <a
                        [href]="embed().externalUrl"
                        target="_blank"
                        rel="noopener"
                        class="inline-flex items-center rounded-xl bg-white px-4 py-2 text-sm font-semibold text-ink hover:bg-white/90"
                      >
                        {{ t('learn.open-external') }}
                      </a>
                    }
                  </div>
                }
              </div>

              @if (embed().kind !== 'none' && !videoFailed()) {
                <p class="mt-2 text-xs text-muted">{{ t('learn.video-hint') }}</p>
              }

              <h1 class="mt-5 text-[28px] font-bold text-ink">{{ tText(ch.title) }}</h1>
              @if (ch.description) {
                <p class="mt-2 whitespace-pre-line text-sm text-muted">{{ tText(ch.description) }}</p>
              }

              @if (lessonCoding(); as tool) {
                <section class="mt-6 rounded-2xl border border-line bg-surface p-5 shadow-card">
                  <div class="flex flex-wrap items-start justify-between gap-3">
                    <div class="min-w-0">
                      <p class="text-[11px] font-semibold uppercase tracking-wide text-accent-dark">
                        {{ t('coding.lessonTitle') }}
                      </p>
                      <h2 class="mt-1 text-lg font-semibold text-ink">{{ tool.title }}</h2>
                      <p class="mt-2 text-sm text-muted">{{ tool.prompt }}</p>
                    </div>
                    <div class="flex shrink-0 flex-wrap items-center gap-2">
                      <span
                        class="rounded-full bg-primary-soft px-2.5 py-1 text-[11px] font-semibold text-primary"
                      >
                        {{ t('coding.language.' + tool.language) }}
                      </span>
                      @if (codingOpen() === 'lesson') {
                        <button
                          type="button"
                          class="rounded-full border border-line px-3 py-1.5 text-xs font-semibold text-muted hover:text-ink"
                          (click)="closeCoding()"
                        >{{ t('coding.close') }}</button>
                      } @else {
                        <app-button
                          type="button"
                          [compact]="true"
                          (click)="openCoding('lesson')"
                        >{{ t('coding.open') }}</app-button>
                      }
                    </div>
                  </div>

                  @if (codingOpen() === 'lesson') {
                    @if (codingDraftLoading()) {
                      <div class="mt-4 flex items-center gap-3 text-sm text-muted">
                        <app-infinity-loader size="sm" [label]="t('coding.loading')" />
                      </div>
                    } @else {
                      @if (codingError()) {
                        <div class="mt-3">
                          <app-error-slip [message]="codingError()" />
                        </div>
                      }
                      <div class="mt-4">
                        <app-attached-code-runner
                          [exercise]="tool"
                          [draft]="codingDraft()"
                          [saving]="savingCoding()"
                          (save)="saveCoding($event)"
                        />
                      </div>
                    }
                  } @else {
                    <p class="mt-3 text-xs text-muted">{{ t('coding.opensOnDemand') }}</p>
                  }
                </section>
              }

              @if (quizLoading()) {
                <div class="mt-8 flex items-center gap-3 rounded-2xl border border-line bg-surface p-5">
                  <app-infinity-loader size="sm" />
                  <span class="text-sm text-muted">{{ t('learn.quiz-loading') }}</span>
                </div>
              } @else if (quiz(); as q) {
                <section class="mt-8 rounded-2xl border border-line bg-surface p-5 shadow-card">
                  <div class="flex flex-wrap items-start justify-between gap-3">
                    <div class="min-w-0">
                      <h2 class="text-lg font-semibold text-ink">{{ q.title }}</h2>
                      <p class="mt-1 text-xs text-muted">
                        {{ t('learn.quiz-hint') }} · {{ t('learn.quiz-pass-mark') }} {{ q.passPercent }}%
                      </p>
                    </div>
                    @if (quizGraded(); as graded) {
                      <span
                        class="shrink-0 rounded-full px-2.5 py-1 text-[11px] font-semibold"
                        [class]="graded.passed ? 'bg-primary-soft text-primary' : 'bg-error-soft text-error'"
                      >
                        {{ t('learn.quiz-graded') }} {{ graded.scorePercent }}%
                      </span>
                    } @else if (quizPracticeBest(); as practice) {
                      <span class="shrink-0 rounded-full bg-bg px-2.5 py-1 text-[11px] font-semibold text-muted">
                        {{ t('learn.quiz-practice-best') }} {{ practice.scorePercent }}%
                      </span>
                    }
                  </div>

                  @if (quizResult(); as result) {
                    <div
                      class="mt-4 rounded-xl border px-4 py-3"
                      [class]="result.passed
                        ? 'border-primary/40 bg-primary-soft/50'
                        : 'border-error/30 bg-error-soft'"
                    >
                      <p class="text-sm font-semibold" [class]="result.passed ? 'text-primary' : 'text-error'">
                        {{ result.passed ? t('learn.quiz-passed') : t('learn.quiz-failed') }}
                      </p>
                      <p class="mt-1 text-xs text-muted">
                        {{ result.graded ? t('learn.quiz-graded') : t('learn.quiz-practice') }} ·
                        {{ result.correctCount }}/{{ result.questionCount }} ·
                        {{ result.scorePercent }}% / {{ result.passPercent }}%
                      </p>
                    </div>

                    <ol class="mt-4 space-y-3">
                      @for (question of q.questions; track question.id) {
                        @if (resultOf(result, question.id); as answer) {
                          <li
                            class="rounded-xl border p-4"
                            [class]="answer.correct ? 'border-primary/30 bg-surface' : 'border-error/30 bg-surface'"
                          >
                            <p class="text-sm font-medium text-ink">{{ question.prompt }}</p>
                            <ul class="mt-2 space-y-1.5 text-sm">
                              @for (option of question.options; track option.id) {
                                <li class="flex items-start gap-2" [class]="optionTone(answer, option.id)">
                                  <span class="mt-0.5 w-4 shrink-0 text-center text-xs font-bold">
                                    {{ optionMark(answer, option.id) }}
                                  </span>
                                  <span>{{ option.text }}</span>
                                </li>
                              }
                            </ul>
                          </li>
                        }
                      }
                    </ol>

                    <div class="mt-4 flex justify-end">
                      <app-button type="button" [compact]="true" variant="secondary" (click)="retryQuiz()">
                        {{ t('learn.quiz-retry') }}
                      </app-button>
                    </div>
                  } @else {
                    <ol class="mt-4 space-y-4">
                      @for (question of q.questions; track question.id) {
                        <li>
                          <p class="text-sm font-medium text-ink">
                            <span class="mr-1 text-muted">{{ question.position }}.</span>{{ question.prompt }}
                            <span class="ml-1 rounded-full bg-bg px-2 py-0.5 text-[10px] font-semibold uppercase tracking-wide text-muted">
                              {{ question.type === 'MULTIPLE_CHOICE' ? t('learn.quiz-multiple') : t('learn.quiz-single') }}
                            </span>
                          </p>
                          <div class="mt-2 space-y-1.5">
                            @for (option of question.options; track option.id) {
                              <label class="flex cursor-pointer items-start gap-2 rounded-lg border border-line bg-bg px-3 py-2 text-sm text-ink hover:border-primary">
                                <input
                                  [type]="question.type === 'MULTIPLE_CHOICE' ? 'checkbox' : 'radio'"
                                  [name]="'quiz-' + question.id"
                                  [checked]="isSelected(question.id, option.id)"
                                  (change)="toggleAnswer(question, option.id)"
                                  class="mt-0.5 accent-[var(--color-primary)]"
                                />
                                <span>{{ option.text }}</span>
                              </label>
                            }
                          </div>
                        </li>
                      }
                    </ol>

                    @if (quizError()) {
                      <div class="mt-3">
                        <app-error-slip [message]="quizError()" />
                      </div>
                    }

                    <div class="mt-4 flex flex-wrap items-center justify-between gap-3">
                      <p class="text-[11px] text-muted">
                        @if (currentQuizResult()?.grantedRetakeAvailable) {
                          {{ t('learn.quiz-grant-waiting') }}
                        } @else if (attempts().length > 0) {
                          {{ t('learn.quiz-attempts') }} {{ attempts().length }} ·
                          {{ t('learn.quiz-graded') }}
                          {{ quizGraded()?.scorePercent ?? 0 }}% ·
                          {{ t('learn.quiz-practice-best') }}
                          {{ quizPracticeBest()?.scorePercent ?? '-' }}%
                        } @else {
                          {{ t('learn.quiz-first-attempt') }}
                        }
                      </p>
                      <app-button
                        type="button"
                        [compact]="true"
                        [loading]="submittingQuiz()"
                        [loadingLabel]="t('learn.quiz-submitting')"
                        (click)="submitQuiz()"
                      >
                        {{ t('learn.quiz-submit') }}
                      </app-button>
                    </div>
                  }
                </section>
              } @else if (quizError()) {
                <p class="mt-8 rounded-xl border border-dashed border-line bg-surface px-4 py-3 text-xs text-muted">
                  {{ quizError() }}
                </p>
              }

              @if (quizCoding(); as tool) {
                <section class="mt-4 rounded-2xl border border-line bg-surface p-5 shadow-card">
                  <div class="flex flex-wrap items-start justify-between gap-3">
                    <div class="min-w-0">
                      <p class="text-[11px] font-semibold uppercase tracking-wide text-accent-dark">
                        {{ t('coding.quizTitle') }}
                      </p>
                      <h2 class="mt-1 text-lg font-semibold text-ink">{{ tool.title }}</h2>
                      <p class="mt-2 text-sm text-muted">{{ tool.prompt }}</p>
                    </div>
                    <div class="flex shrink-0 flex-wrap items-center gap-2">
                      <span
                        class="rounded-full bg-primary-soft px-2.5 py-1 text-[11px] font-semibold text-primary"
                      >
                        {{ t('coding.language.' + tool.language) }}
                      </span>
                      @if (codingOpen() === 'quiz') {
                        <button
                          type="button"
                          class="rounded-full border border-line px-3 py-1.5 text-xs font-semibold text-muted hover:text-ink"
                          (click)="closeCoding()"
                        >{{ t('coding.close') }}</button>
                      } @else {
                        <app-button
                          type="button"
                          [compact]="true"
                          (click)="openCoding('quiz')"
                        >{{ t('coding.open') }}</app-button>
                      }
                    </div>
                  </div>

                  @if (codingOpen() === 'quiz') {
                    @if (codingDraftLoading()) {
                      <div class="mt-4 flex items-center gap-3 text-sm text-muted">
                        <app-infinity-loader size="sm" [label]="t('coding.loading')" />
                      </div>
                    } @else {
                      @if (codingError()) {
                        <div class="mt-3">
                          <app-error-slip [message]="codingError()" />
                        </div>
                      }
                      <div class="mt-4">
                        <app-attached-code-runner
                          [exercise]="tool"
                          [draft]="codingDraft()"
                          [saving]="savingCoding()"
                          (save)="saveCoding($event)"
                        />
                      </div>
                    }
                  } @else {
                    <p class="mt-3 text-xs text-muted">{{ t('coding.opensOnDemand') }}</p>
                  }
                </section>
              }

              <h2 class="mt-8 text-lg font-semibold text-ink">{{ t('learn.episodes') }}</h2>
              <ol class="mt-3 space-y-2">
                @for (episode of c.chapters; track episode.id) {
                  <li>
                    <a
                      [routerLink]="['/learn', c.id, episode.id]"
                      class="flex items-center gap-3 rounded-xl border p-3 transition"
                      [class]="episode.id === ch.id
                        ? 'border-primary bg-primary-soft'
                        : 'border-line bg-surface hover:border-primary'"
                    >
                      <span class="w-7 shrink-0 text-center text-sm font-bold text-primary">{{ episode.position }}</span>
                      <span class="min-w-0 flex-1 truncate text-sm font-medium text-ink">{{ tText(episode.title) }}</span>
                      @if (episode.id === ch.id) {
                        <span class="shrink-0 text-[11px] font-semibold uppercase tracking-wide text-primary">
                          {{ t('learn.now-playing') }}
                        </span>
                      }
                    </a>
                  </li>
                }
              </ol>

              @if (examAttempt(); as attempt) {
                <div class="mt-8">
                  <app-exam-room
                    [attempt]="attempt"
                    (submitted)="onExamSubmitted($event)"
                    (closed)="closeExamRoom()"
                  />
                </div>
              } @else if (examLoading()) {
                <div class="mt-8 flex items-center gap-3 rounded-2xl border border-line bg-surface p-5">
                  <app-infinity-loader size="sm" />
                  <span class="text-sm text-muted">{{ t('learn.exam-loading') }}</span>
                </div>
              } @else if (exam(); as ex) {
                <section class="mt-8 rounded-2xl border border-line bg-surface p-5 shadow-card">
                  <div class="flex flex-wrap items-start justify-between gap-3">
                    <div class="min-w-0">
                      <p class="text-[11px] font-semibold uppercase tracking-wide text-accent-dark">
                        {{ t('learn.exam-title') }}
                      </p>
                      <h2 class="mt-1 text-lg font-semibold text-ink">{{ ex.title }}</h2>
                      <p class="mt-1 text-xs text-muted">
                        {{ ex.questionCount }} {{ t('learn.exam-questions') }} ·
                        {{ ex.passPercent }}% {{ t('learn.exam-pass') }} ·
                        {{ ex.timeLimitMinutes }} {{ t('learn.exam-minutes') }}
                      </p>
                    </div>
                    @if (ex.passed) {
                      <span class="shrink-0 rounded-full bg-primary-soft px-2.5 py-1 text-[11px] font-semibold text-primary">
                        {{ t('learn.exam-passed') }}
                      </span>
                    }
                  </div>

                  @if (!ex.bankReady) {
                    <p class="mt-3 rounded-lg border border-dashed border-line bg-bg px-3 py-2 text-xs text-muted">
                      {{ t('learn.exam-not-ready') }} ({{ ex.bankSize }}/{{ ex.questionCount }})
                    </p>
                  }

                  <p class="mt-3 text-xs text-muted">
                    @if (ex.passed) {
                      {{ t('learn.exam-passed-hint') }}
                    } @else if (ex.extraAttemptGranted) {
                      {{ t('learn.exam-extra-granted') }}
                    } @else if (ex.cooldownEndsAt) {
                      {{ t('learn.exam-cooldown') }} {{ examCooldownLabel(ex) }}
                    } @else if (ex.attemptsLeft > 0) {
                      {{ t('learn.exam-attempts-left') }} {{ ex.attemptsLeft }}
                    } @else {
                      {{ t('learn.exam-no-attempts') }}
                    }
                  </p>

                  @if (examError()) {
                    <div class="mt-3">
                      <app-error-slip [message]="examError()" />
                    </div>
                  }

                  <div class="mt-4 flex flex-wrap items-center justify-between gap-3 border-t border-line pt-4">
                    <p class="max-w-xl text-[11px] text-muted">{{ t('learn.exam-hint') }}</p>
                    <app-button
                      type="button"
                      [compact]="true"
                      [loading]="examStarting()"
                      [loadingLabel]="t('learn.exam-starting')"
                      [disabled]="!ex.bankReady || ex.passed
                        || (!ex.extraAttemptGranted && (ex.attemptsLeft <= 0 || !!ex.cooldownEndsAt))"
                      (click)="startExam()"
                    >{{ t('learn.exam-start') }}</app-button>
                  </div>
                </section>
              } @else if (examError()) {
                <p class="mt-8 rounded-xl border border-dashed border-line bg-surface px-4 py-3 text-xs text-muted">
                  {{ examError() }}
                </p>
              }

              @if (resultLoading()) {
                <div class="mt-6 flex items-center gap-3 text-sm text-muted">
                  <app-infinity-loader size="sm" />
                  {{ t('learn.result-loading') }}
                </div>
              } @else if (result(); as r) {
                <section class="mt-6 rounded-2xl border border-line bg-surface p-5 shadow-card">
                  <div class="flex flex-wrap items-start justify-between gap-3">
                    <div>
                      <p class="text-[11px] font-semibold uppercase tracking-wide text-accent-dark">
                        {{ t('learn.result-title') }}
                      </p>
                      <p class="mt-1 text-xs text-muted">
                        {{ t('learn.result-weights') }} {{ r.quizWeightPercent }}% /
                        {{ r.examWeightPercent }}% - {{ t('learn.result-threshold') }}
                        {{ r.certificateThresholdPercent }}%
                      </p>
                    </div>
                    <span
                      class="rounded-full px-2.5 py-1 text-[11px] font-semibold"
                      [class]="r.certificate
                        ? 'bg-primary-soft text-primary'
                        : r.eligible
                          ? 'bg-accent-soft text-accent-dark'
                          : 'bg-bg text-muted'"
                    >
                      @if (r.certificate) {
                        {{ t('learn.result-certificate') }}
                      } @else if (r.eligible) {
                        {{ t('learn.result-eligible') }}
                      } @else if (r.passed) {
                        {{ t('learn.result-passed') }}
                      } @else {
                        {{ t('learn.result-in-progress') }}
                      }
                    </span>
                  </div>

                  <div class="mt-4 grid gap-2 sm:grid-cols-3">
                    <div class="rounded-xl bg-bg px-3 py-2">
                      <p class="text-[11px] font-semibold uppercase tracking-wide text-muted">
                        {{ t('learn.result-quiz') }}
                      </p>
                      <p class="mt-1 text-lg font-bold text-ink">
                        {{ r.quizAveragePercent === null ? '-' : r.quizAveragePercent + '%' }}
                      </p>
                    </div>
                    <div class="rounded-xl bg-bg px-3 py-2">
                      <p class="text-[11px] font-semibold uppercase tracking-wide text-muted">
                        {{ t('learn.result-exam') }}
                      </p>
                      <p class="mt-1 text-lg font-bold text-ink">
                        {{ r.examBestPercent === null ? '-' : r.examBestPercent + '%' }}
                      </p>
                    </div>
                    <div class="rounded-xl bg-bg px-3 py-2">
                      <p class="text-[11px] font-semibold uppercase tracking-wide text-muted">
                        {{ t('learn.result-final') }}
                      </p>
                      <p class="mt-1 text-lg font-bold text-ink">
                        {{ r.finalGradePercent === null ? '-' : r.finalGradePercent + '%' }}
                      </p>
                    </div>
                  </div>

                  @if (r.certificate; as certificate) {
                    <p class="mt-3 text-xs text-muted">
                      {{ t('learn.result-serial') }} {{ certificate.serial }}
                      @if (certificate.issuedByOverride) {
                        - {{ t('learn.result-override') }}
                      }
                    </p>
                  }

                  @if (!r.eligible && r.eligibilityReasons.length > 0) {
                    <ul class="mt-3 space-y-1 text-xs text-muted">
                      @for (reason of r.eligibilityReasons; track reason) {
                        <li>- {{ reasonLabel(reason) }}</li>
                      }
                    </ul>
                  }
                </section>
              }
            </div>

            <aside class="rounded-2xl border border-line bg-surface p-4 shadow-card lg:sticky lg:top-4 lg:self-start">
              <button
                type="button"
                class="flex w-full items-center justify-between gap-3 text-left"
                [attr.aria-expanded]="notesOpen()"
                (click)="toggleNotes()"
              >
                <h2 class="text-lg font-semibold text-ink">{{ t('learn.notes') }}</h2>
                <span class="flex items-center gap-2">
                  <span class="rounded-full bg-bg px-2 py-0.5 text-xs font-semibold text-muted">{{ notes().length }}</span>
                  <span class="text-xs text-muted transition-transform" [class.rotate-180]="notesOpen()">▾</span>
                </span>
              </button>

              @if (notesOpen()) {
                <p class="mt-1 text-xs text-muted">{{ t('learn.notes-hint') }}</p>

                <textarea
                  rows="3"
                  maxlength="2000"
                  class="mt-3 w-full rounded-xl border border-line bg-bg px-3 py-2 text-sm text-ink focus:outline-none focus:ring-2 focus:ring-primary"
                  [placeholder]="t('learn.note-placeholder')"
                  [value]="noteText()"
                  (input)="onNoteInput($event)"
                ></textarea>
                @if (noteError()) {
                  <div class="mt-2">
                    <app-error-slip [message]="noteError()" />
                  </div>
                }
                @if (notesError()) {
                  <p class="mt-2 text-xs text-muted">{{ notesError() }}</p>
                }
                <div class="mt-2 flex items-center justify-between gap-3">
                  <span class="text-[11px] text-muted">{{ t('learn.note-timestamp-hint') }}</span>
                  <app-button
                    type="button"
                    [loading]="savingNote()"
                    [loadingLabel]="t('learn.note-saving')"
                    (click)="saveNote()"
                  >
                    {{ t('learn.note-save') }}
                  </app-button>
                </div>

                <div class="mt-5 space-y-3">
                  @if (notes().length === 0) {
                    <p class="text-sm text-muted">{{ t('learn.notes-empty') }}</p>
                  }
                  @for (note of notes(); track note.id) {
                    <div class="rounded-xl border border-line bg-bg p-3">
                      @if (editingId() === note.id) {
                        <textarea
                          rows="3"
                          maxlength="2000"
                          class="w-full rounded-xl border border-line bg-surface px-3 py-2 text-sm text-ink focus:outline-none focus:ring-2 focus:ring-primary"
                          [value]="editText()"
                          (input)="onEditInput($event)"
                        ></textarea>
                        <div class="mt-2 flex gap-2">
                          <app-button type="button" [loading]="savingNote()" (click)="saveEdit(note)">
                            {{ t('learn.note-save') }}
                          </app-button>
                          <app-button type="button" variant="secondary" (click)="cancelEdit()">
                            {{ t('learn.note-cancel') }}
                          </app-button>
                        </div>
                      } @else {
                        <div class="flex items-center justify-between gap-2">
                          <button
                            type="button"
                            class="rounded-full bg-primary-soft px-2 py-0.5 text-[11px] font-semibold text-primary hover:underline"
                            (click)="jumpTo(note.timestampSeconds)"
                          >
                            {{ timestamp(note.timestampSeconds) }}
                          </button>
                          <div class="flex gap-2 text-[11px] font-medium">
                            <button type="button" class="text-muted hover:text-ink" (click)="startEdit(note)">
                              {{ t('learn.note-edit') }}
                            </button>
                            <button type="button" class="text-muted hover:text-red-600" (click)="deleteNote(note)">
                              {{ t('learn.note-delete') }}
                            </button>
                          </div>
                        </div>
                        <p class="mt-1 whitespace-pre-line text-sm text-ink">{{ note.body }}</p>
                      }
                    </div>
                  }
                </div>
              }
            </aside>
          </div>
        } @else {
          <div class="mx-auto mt-8 max-w-md rounded-xl border border-line bg-surface p-8 text-center shadow-card">
            <h1 class="text-lg font-semibold text-ink">{{ t('learn.not-found-title') }}</h1>
            <p class="mt-2 text-sm text-muted">{{ t('learn.not-found-text') }}</p>
            <div class="mt-6">
              <a
                [routerLink]="['/courses', c.id]"
                class="inline-flex items-center rounded-xl bg-primary px-5 py-3 text-sm font-semibold text-white hover:bg-primary-dark"
              >
                {{ t('learn.back-to-course') }}
              </a>
            </div>
          </div>
        }
      } @else {
        <div class="mx-auto mt-8 max-w-md rounded-xl border border-line bg-surface p-8 text-center shadow-card">
          <h1 class="text-lg font-semibold text-ink">{{ t('learn.not-found-title') }}</h1>
          <p class="mt-2 text-sm text-muted">{{ t('learn.not-found-text') }}</p>
          <div class="mt-6">
            <a
              routerLink="/my-learning"
              class="inline-flex items-center rounded-xl bg-primary px-5 py-3 text-sm font-semibold text-white hover:bg-primary-dark"
            >
              {{ t('learn.cta') }}
            </a>
          </div>
        </div>
      }
    </section>
  `,
})
export class LearnPage implements OnInit, OnDestroy {
  private courseService = inject(CourseService);
  private notesService = inject(NotesService);
  private progressService = inject(ProgressService);
  private quizService = inject(QuizService);
  private codingService = inject(CodingService);
  private examService = inject(ExamService);
  private assessmentService = inject(AssessmentService);
  private langService = inject(LangService);
  private toast = inject(ToastService);
  private sanitizer = inject(DomSanitizer);
  private route = inject(ActivatedRoute);
  private crumbLabels = inject(CrumbLabelService);

  readonly ytHost = viewChild<ElementRef<HTMLDivElement>>('ytHost');
  readonly videoEl = viewChild<ElementRef<HTMLVideoElement>>('videoEl');

  readonly courseId = signal(0);
  readonly chapterId = signal(0);
  readonly course = signal<CourseDetail | null>(null);
  readonly chapter = computed<ChapterSummary | null>(() =>
    this.course()?.chapters.find((episode) => episode.id === this.chapterId()) ?? null,
  );
  readonly embed = computed(() => parseVideoEmbed(this.chapter()?.videoUrl));
  readonly playerSrc = computed<SafeResourceUrl | null>(() => {
    const embed = this.embed();
    return embed.kind === 'vimeo' && embed.src
      ? this.sanitizer.bypassSecurityTrustResourceUrl(embed.src)
      : null;
  });

  readonly loading = signal(true);
  readonly forbidden = signal(false);
  readonly notFound = signal(false);
  readonly error = signal(false);

  readonly videoFailed = signal(false);
  readonly playerLoaded = signal(false);
  readonly currentTime = signal(0);

  readonly notes = signal<ChapterNote[]>([]);
  readonly notesOpen = signal(false);
  readonly notesError = signal('');
  readonly noteText = signal('');
  readonly noteError = signal('');
  readonly savingNote = signal(false);
  readonly editingId = signal<number | null>(null);
  readonly editText = signal('');

  readonly quiz = signal<Quiz | null>(null);
  readonly quizLoading = signal(false);
  readonly quizError = signal('');
  readonly quizAnswers = signal<Record<number, number[]>>({});
  readonly quizResult = signal<QuizResult | null>(null);
  readonly attempts = signal<QuizAttempt[]>([]);
  readonly submittingQuiz = signal(false);
  readonly quizGraded = computed<QuizAttempt | null>(() => {
    const rows = this.attempts();
    return (
      rows.find((attempt) => attempt.graded && !attempt.superseded) ??
      rows.find((attempt) => attempt.graded) ??
      null
    );
  });
  readonly quizPracticeBest = computed<QuizAttempt | null>(() => {
    const rows = this.attempts().filter((attempt) => !attempt.graded);
    if (rows.length === 0) {
      return null;
    }
    return rows.reduce((best, attempt) =>
      attempt.scorePercent > best.scorePercent ? attempt : best,
    );
  });
  readonly currentQuizResult = computed(() => {
    const quiz = this.quiz();
    if (quiz === null) {
      return null;
    }
    return this.result()?.quizzes.find((row) => row.quizId === quiz.id) ?? null;
  });

  readonly lessonCoding = signal<CodingExercise | null>(null);
  readonly quizCoding = signal<CodingExercise | null>(null);
  readonly codingOpen = signal<CodingOpenKind | null>(null);
  readonly codingDraft = signal<CodingDraft | null>(null);
  readonly codingDraftLoading = signal(false);
  readonly codingError = signal('');
  readonly savingCoding = signal(false);

  readonly exam = signal<ExamSummary | null>(null);
  readonly examLoading = signal(false);
  readonly examError = signal('');
  readonly examStarting = signal(false);
  readonly examAttempt = signal<ExamStart | null>(null);
  readonly result = signal<CourseResult | null>(null);
  readonly resultLoading = signal(false);
  readonly resultError = signal('');

  private ytPlayer: YouTubePlayerHandle | null = null;
  private ytApiPromise: Promise<YouTubeApi> | null = null;
  private mountTimer: number | undefined;
  private progressTimer: number | undefined;
  private lastSavedSeconds = -1;
  private resumeSeconds = 0;
  private resumeApplied = false;
  private requestedCourseId = 0;

  ngOnInit(): void {
    this.route.paramMap.subscribe((params) => {
      const courseId = Number(params.get('courseId'));
      const chapterId = Number(params.get('chapterId'));
      if (!Number.isInteger(courseId) || !Number.isInteger(chapterId)) {
        this.loading.set(false);
        this.notFound.set(true);
        return;
      }

      this.requestedCourseId = courseId;
      this.courseId.set(courseId);
      this.chapterId.set(chapterId);

      if (this.course()?.id === courseId) {
        this.openChapter();
      } else {
        this.loadCourse(courseId);
      }
    });
  }

  ngOnDestroy(): void {
    this.saveProgress();
    this.stopProgressTimer();
    this.destroyYouTube();
    if (this.mountTimer !== undefined) {
      window.clearTimeout(this.mountTimer);
    }
  }

  t(key: string): string {
    return this.langService.t(key);
  }

  tText(en: string | null | undefined): string {
    return this.langService.tText(en ?? '');
  }

  retry(): void {
    this.loadCourse(this.requestedCourseId);
  }

  onTimeUpdate(event: Event): void {
    const video = event.target as HTMLVideoElement;
    this.currentTime.set(Number.isFinite(video.currentTime) ? video.currentTime : 0);
  }

  onVideoEnded(): void {
    this.saveProgress('COMPLETED');
  }

  onVideoLoaded(): void {
    this.playerLoaded.set(true);
    this.applyResume();
  }

  toggleNotes(): void {
    this.notesOpen.update((open) => !open);
  }

  isSelected(questionId: number, optionId: number): boolean {
    return (this.quizAnswers()[questionId] ?? []).includes(optionId);
  }

  toggleAnswer(question: QuizQuestion, optionId: number): void {
    const current = this.quizAnswers()[question.id] ?? [];
    const next = question.type === 'MULTIPLE_CHOICE'
      ? current.includes(optionId)
        ? current.filter((id) => id !== optionId)
        : [...current, optionId]
      : [optionId];
    this.quizAnswers.update((all) => ({ ...all, [question.id]: next }));
  }

  resultOf(result: QuizResult, questionId: number): QuizQuestionResult | null {
    return result.questions.find((question) => question.questionId === questionId) ?? null;
  }

  optionTone(answer: QuizQuestionResult, optionId: number): string {
    if (answer.correctOptionIds.includes(optionId)) {
      return 'font-semibold text-primary';
    }
    return answer.selectedOptionIds.includes(optionId) ? 'text-error' : 'text-muted';
  }

  optionMark(answer: QuizQuestionResult, optionId: number): string {
    if (answer.correctOptionIds.includes(optionId)) {
      return '✓';
    }
    return answer.selectedOptionIds.includes(optionId) ? '✕' : '';
  }

  submitQuiz(): void {
    const chapter = this.chapter();
    const quiz = this.quiz();
    if (!chapter || !quiz) {
      return;
    }
    const answers = quiz.questions.map((question) => ({
      questionId: question.id,
      optionIds: this.quizAnswers()[question.id] ?? [],
    }));

    this.quizError.set('');
    this.submittingQuiz.set(true);
    this.quizService.submit(chapter.id, answers).subscribe({
      next: (result) => {
        this.submittingQuiz.set(false);
        this.quizResult.set(result);
        this.loadAttempts(chapter.id);
        if (result.passed) {
          this.toast.success(this.t('learn.quiz-toast-passed'));
        }
      },
      error: (err) => {
        this.submittingQuiz.set(false);
        this.quizError.set(this.langService.tApiError(err?.error?.message));
      },
    });
  }

  retryQuiz(): void {
    this.quizResult.set(null);
    this.quizAnswers.set({});
    this.quizError.set('');
  }

  startExam(): void {
    const exam = this.exam();
    if (!exam || this.examStarting()) {
      return;
    }
    this.examError.set('');
    this.examStarting.set(true);
    this.examService.start(this.courseId()).subscribe({
      next: (attempt) => {
        this.examStarting.set(false);
        this.examAttempt.set(attempt);
      },
      error: (err) => {
        this.examStarting.set(false);
        this.examError.set(this.langService.tApiError(err?.error?.message));
      },
    });
  }

  onExamSubmitted(result: ExamResult): void {
    if (result.passed) {
      this.toast.success(this.t('learn.exam-toast-passed'));
    }
    this.loadExam();
    this.loadResult();
  }

  closeExamRoom(): void {
    this.examAttempt.set(null);
    this.loadExam();
    this.loadResult();
  }

  examCooldownLabel(exam: ExamSummary): string {
    if (!exam.cooldownEndsAt) {
      return '';
    }
    return new Date(exam.cooldownEndsAt).toLocaleString(
      this.langService.lang() === 'fr' ? 'fr-FR' : 'en-GB',
      { dateStyle: 'medium', timeStyle: 'short' },
    );
  }

  reasonLabel(reason: string): string {
    if (reason === 'CHAPTERS_INCOMPLETE') {
      return this.t('learn.result-reason-chapters');
    }
    if (reason === 'FINAL_EXAM_NOT_TAKEN') {
      return this.t('learn.result-reason-exam-taken');
    }
    if (reason === 'EXAM_NOT_PASSED') {
      return this.t('learn.result-reason-exam-pass');
    }
    if (reason === 'GRADE_BELOW_THRESHOLD') {
      return this.t('learn.result-reason-grade');
    }
    if (reason === 'NO_FINAL_GRADE') {
      return this.t('learn.result-reason-no-grade');
    }
    if (reason === 'NO_ASSESSMENTS') {
      return this.t('learn.result-reason-no-assessments');
    }
    return reason;
  }

  openCoding(kind: CodingOpenKind): void {
    const tool = kind === 'lesson' ? this.lessonCoding() : this.quizCoding();
    if (!tool) {
      return;
    }
    this.codingOpen.set(kind);
    this.codingDraft.set(null);
    this.codingError.set('');
    this.codingDraftLoading.set(true);
    this.codingService.draft(tool.id).subscribe({
      next: (draft) => {
        if (this.codingOpen() !== kind) {
          return;
        }
        this.codingDraft.set(draft);
        this.codingDraftLoading.set(false);
      },
      error: (err) => {
        if (this.codingOpen() !== kind) {
          return;
        }
        this.codingDraftLoading.set(false);
        if (err?.status !== 404) {
          this.codingError.set(this.t('coding.draftError'));
        }
      },
    });
  }

  closeCoding(): void {
    this.codingOpen.set(null);
    this.codingDraft.set(null);
    this.codingDraftLoading.set(false);
    this.codingError.set('');
    this.savingCoding.set(false);
  }

  saveCoding(event: CodingSave): void {
    const kind = this.codingOpen();
    if (!kind) {
      return;
    }
    const tool = kind === 'lesson' ? this.lessonCoding() : this.quizCoding();
    if (!tool) {
      return;
    }

    this.savingCoding.set(true);
    this.codingError.set('');
    this.codingService.saveDraft(tool.id, event.code, event.completed).subscribe({
      next: (draft) => {
        this.savingCoding.set(false);
        if (this.codingOpen() !== kind) {
          return;
        }
        this.codingDraft.set(draft);
        this.toast.success(this.t('coding.saved'));
      },
      error: (err) => {
        this.savingCoding.set(false);
        this.codingError.set(
          this.langService.tApiError(err?.error?.message) || this.t('coding.saveError'),
        );
      },
    });
  }

  onNoteInput(event: Event): void {
    this.noteText.set((event.target as HTMLTextAreaElement).value);
  }

  onEditInput(event: Event): void {
    this.editText.set((event.target as HTMLTextAreaElement).value);
  }

  saveNote(): void {
    const chapter = this.chapter();
    const body = this.noteText().trim();
    if (!chapter) {
      return;
    }
    if (!body) {
      this.noteError.set(this.t('learn.note-required'));
      return;
    }

    this.noteError.set('');
    this.savingNote.set(true);
    this.notesService.create(chapter.id, body, this.captureTimestamp()).subscribe({
      next: (note) => {
        this.notes.update((list) => [...list, note].sort((a, b) => this.sortNotes(a, b)));
        this.noteText.set('');
        this.savingNote.set(false);
        this.toast.success(this.t('learn.note-saved'));
      },
      error: (err) => {
        this.savingNote.set(false);
        this.noteError.set(this.langService.tApiError(err?.error?.message));
      },
    });
  }

  startEdit(note: ChapterNote): void {
    this.editingId.set(note.id);
    this.editText.set(note.body);
    this.noteError.set('');
  }

  cancelEdit(): void {
    this.editingId.set(null);
    this.editText.set('');
    this.noteError.set('');
  }

  saveEdit(note: ChapterNote): void {
    const body = this.editText().trim();
    if (!body) {
      this.noteError.set(this.t('learn.note-required'));
      return;
    }

    this.noteError.set('');
    this.savingNote.set(true);
    this.notesService.update(note.id, body, note.timestampSeconds).subscribe({
      next: (updated) => {
        this.notes.update((list) =>
          list.map((entry) => (entry.id === updated.id ? updated : entry)),
        );
        this.editingId.set(null);
        this.editText.set('');
        this.savingNote.set(false);
        this.toast.success(this.t('learn.note-saved'));
      },
      error: (err) => {
        this.savingNote.set(false);
        this.noteError.set(this.langService.tApiError(err?.error?.message));
      },
    });
  }

  deleteNote(note: ChapterNote): void {
    this.noteError.set('');
    this.notesService.delete(note.id).subscribe({
      next: () => {
        this.notes.update((list) => list.filter((entry) => entry.id !== note.id));
        if (this.editingId() === note.id) {
          this.cancelEdit();
        }
      },
      error: (err) => this.noteError.set(this.langService.tApiError(err?.error?.message)),
    });
  }

  jumpTo(seconds: number | null): void {
    if (seconds === null) {
      return;
    }
    if (this.embed().kind === 'youtube') {
      this.ytPlayer?.seekTo(seconds, true);
      return;
    }
    const video = this.videoEl()?.nativeElement;
    if (video) {
      video.currentTime = seconds;
      void video.play().catch(() => undefined);
    }
  }

  timestamp(seconds: number | null): string {
    if (seconds === null) {
      return this.t('learn.note-no-timestamp');
    }
    const total = Math.max(0, Math.floor(seconds));
    const hours = Math.floor(total / 3600);
    const minutes = Math.floor((total % 3600) / 60);
    const rest = total % 60;
    if (hours > 0) {
      return `${hours}:${String(minutes).padStart(2, '0')}:${String(rest).padStart(2, '0')}`;
    }
    return `${minutes}:${String(rest).padStart(2, '0')}`;
  }

  private loadCourse(courseId: number): void {
    this.loading.set(true);
    this.error.set(false);
    this.forbidden.set(false);
    this.notFound.set(false);
    this.course.set(null);
    this.exam.set(null);
    this.examAttempt.set(null);
    this.examError.set('');

    this.courseService.getById(courseId).subscribe({
      next: (course) => {
        if (this.requestedCourseId !== courseId) {
          return;
        }
        this.course.set(course);
        this.crumbLabels.set('/learn/' + courseId, course.title);
        this.loading.set(false);
        this.openChapter();
      },
      error: (err) => {
        if (this.requestedCourseId !== courseId) {
          return;
        }
        this.loading.set(false);
        if (err?.status === 403) {
          this.forbidden.set(true);
        } else if (err?.status === 404) {
          this.notFound.set(true);
        } else {
          this.error.set(true);
        }
      },
    });
  }

  private openChapter(): void {
    this.stopProgressTimer();
    this.destroyYouTube();
    this.lastSavedSeconds = -1;
    this.resumeSeconds = 0;
    this.resumeApplied = false;
    this.videoFailed.set(false);
    this.playerLoaded.set(false);
    this.currentTime.set(0);
    this.notes.set([]);
    this.notesOpen.set(false);
    this.notesError.set('');
    this.noteText.set('');
    this.noteError.set('');
    this.editingId.set(null);
    this.editText.set('');
    this.quiz.set(null);
    this.quizLoading.set(true);
    this.quizError.set('');
    this.quizAnswers.set({});
    this.quizResult.set(null);
    this.attempts.set([]);
    this.submittingQuiz.set(false);
    this.lessonCoding.set(null);
    this.quizCoding.set(null);
    this.codingOpen.set(null);
    this.codingDraft.set(null);
    this.codingDraftLoading.set(false);
    this.codingError.set('');
    this.savingCoding.set(false);

    const chapter = this.chapter();
    if (!chapter) {
      this.notFound.set(true);
      return;
    }
    this.notFound.set(false);
    this.crumbLabels.set('/learn/' + this.courseId() + '/' + chapter.id, chapter.title);
    this.loadNotes(chapter.id);
    this.loadQuiz(chapter.id);
    this.loadCoding(chapter.id);
    this.loadExam();
    this.loadResult();

    if (this.embed().kind === 'youtube') {
      this.mountTimer = window.setTimeout(() => this.mountYouTube(), 0);
    }

    this.loadResumePoint(chapter.id);
    this.progressTimer = window.setInterval(() => this.saveProgress(), 15000);
  }

  private loadResumePoint(chapterId: number): void {
    const kind = this.embed().kind;
    if (kind !== 'youtube' && kind !== 'direct') {
      return;
    }
    this.progressService.course(this.courseId()).subscribe({
      next: (summary) => {
        const row = summary.chapters.find((entry) => entry.chapterId === chapterId);
        if (!row || row.status !== 'IN_PROGRESS' || row.positionSeconds <= 0) {
          return;
        }
        this.resumeSeconds = row.positionSeconds;
        this.applyResume();
      },
      error: () => undefined,
    });
  }

  private applyResume(): void {
    if (this.resumeApplied || this.resumeSeconds <= 0) {
      return;
    }
    if (this.embed().kind === 'youtube') {
      if (!this.ytPlayer) {
        return;
      }
      this.ytPlayer.seekTo(this.resumeSeconds, true);
      this.resumeApplied = true;
      return;
    }
    if (this.embed().kind === 'direct') {
      const video = this.videoEl()?.nativeElement;
      if (!video || video.readyState < 1) {
        return;
      }
      video.currentTime = this.resumeSeconds;
      this.resumeApplied = true;
    }
  }

  private stopProgressTimer(): void {
    if (this.progressTimer !== undefined) {
      window.clearInterval(this.progressTimer);
      this.progressTimer = undefined;
    }
  }

  private saveProgress(status: 'IN_PROGRESS' | 'COMPLETED' = 'IN_PROGRESS'): void {
    const chapter = this.chapter();
    const kind = this.embed().kind;
    if (!chapter || (kind !== 'youtube' && kind !== 'direct')) {
      return;
    }

    const seconds = Math.max(0, Math.floor(this.captureTimestamp() ?? 0));
    if (status === 'IN_PROGRESS' && (seconds <= 0 || seconds === this.lastSavedSeconds)) {
      return;
    }

    this.lastSavedSeconds = seconds;
    this.progressService.save(chapter.id, status, seconds).subscribe({
      error: () => undefined,
    });
  }

  private loadNotes(chapterId: number): void {
    this.notesService.list(chapterId).subscribe({
      next: (notes) => this.notes.set(notes),
      error: () => this.notesError.set(this.t('learn.notes-unavailable')),
    });
  }

  private loadQuiz(chapterId: number): void {
    this.quizService.learnerQuiz(chapterId).subscribe({
      next: (quiz) => {
        if (this.chapterId() !== chapterId) {
          return;
        }
        this.quiz.set(quiz);
        this.quizLoading.set(false);
        this.loadAttempts(chapterId);
      },
      error: (err) => {
        if (this.chapterId() !== chapterId) {
          return;
        }
        this.quizLoading.set(false);
        this.quiz.set(null);
        if (err?.status !== 404) {
          this.quizError.set(this.t('learn.quiz-unavailable'));
        }
      },
    });
  }

  private loadAttempts(chapterId: number): void {
    this.quizService.myAttempts(chapterId).subscribe({
      next: (rows) => this.attempts.set(rows),
      error: () => undefined,
    });
  }

  private loadExam(): void {
    const courseId = this.courseId();
    if (!courseId) {
      return;
    }
    this.examLoading.set(true);
    this.examError.set('');
    this.examService.learnerExam(courseId).subscribe({
      next: (exam) => {
        if (this.courseId() !== courseId) {
          return;
        }
        this.exam.set(exam);
        this.examLoading.set(false);
      },
      error: (err) => {
        if (this.courseId() !== courseId) {
          return;
        }
        this.examLoading.set(false);
        this.exam.set(null);
        if (err?.status !== 404) {
          this.examError.set(this.t('learn.exam-unavailable'));
        }
      },
    });
  }

  private loadResult(): void {
    const courseId = this.courseId();
    if (!courseId) {
      return;
    }
    this.resultLoading.set(true);
    this.resultError.set('');
    this.assessmentService.myResult(courseId).subscribe({
      next: (result) => {
        if (this.courseId() !== courseId) {
          return;
        }
        this.result.set(result);
        this.resultLoading.set(false);
      },
      error: (err) => {
        if (this.courseId() !== courseId) {
          return;
        }
        this.resultLoading.set(false);
        this.result.set(null);
        if (err?.status !== 403 && err?.status !== 404) {
          this.resultError.set(this.t('learn.result-unavailable'));
        }
      },
    });
  }

  private loadCoding(chapterId: number): void {
    this.codingService.learnerChapter(chapterId).subscribe({
      next: (tool) => {
        if (this.chapterId() === chapterId) {
          this.lessonCoding.set(tool);
        }
      },
      error: () => undefined,
    });
    this.codingService.learnerQuiz(chapterId).subscribe({
      next: (tool) => {
        if (this.chapterId() === chapterId) {
          this.quizCoding.set(tool);
        }
      },
      error: () => undefined,
    });
  }

  private captureTimestamp(): number | null {
    if (this.embed().kind === 'youtube') {
      const seconds = this.ytPlayer?.getCurrentTime();
      return typeof seconds === 'number' && Number.isFinite(seconds)
        ? Math.max(0, Math.floor(seconds))
        : 0;
    }
    if (this.embed().kind === 'direct') {
      return Math.max(0, Math.floor(this.currentTime()));
    }
    return 0;
  }

  private sortNotes(a: ChapterNote, b: ChapterNote): number {
    return (a.timestampSeconds ?? 0) - (b.timestampSeconds ?? 0) || a.id - b.id;
  }

  private mountYouTube(): void {
    const embed = this.embed();
    const host = this.ytHost()?.nativeElement;
    if (embed.kind !== 'youtube' || !embed.youtubeId || !host) {
      return;
    }

    this.loadYouTubeApi()
      .then((api) => {
        if (!host.isConnected || this.embed().youtubeId !== embed.youtubeId) {
          return;
        }
        this.destroyYouTube();
        this.ytPlayer = new api.Player(host, {
          videoId: embed.youtubeId,
          playerVars: {
            rel: 0,
            modestbranding: 1,
            playsinline: 1,
          },
          events: {
            onReady: () => {
              this.playerLoaded.set(true);
              this.applyResume();
            },
            onError: () => this.videoFailed.set(true),
            onStateChange: (event: { data: number }) => {
              if (event.data === 0) {
                this.saveProgress('COMPLETED');
              }
            },
          },
        });
      })
      .catch(() => this.videoFailed.set(true));
  }

  private loadYouTubeApi(): Promise<YouTubeApi> {
    if (window.YT?.Player) {
      return Promise.resolve(window.YT);
    }
    if (this.ytApiPromise) {
      return this.ytApiPromise;
    }

    this.ytApiPromise = new Promise<YouTubeApi>((resolve, reject) => {
      const finish = () => {
        if (window.YT?.Player) {
          resolve(window.YT);
        } else {
          reject(new Error('YouTube API unavailable'));
        }
      };

      const previous = window.onYouTubeIframeAPIReady;
      window.onYouTubeIframeAPIReady = () => {
        previous?.();
        finish();
      };

      if (!document.getElementById('youtube-iframe-api')) {
        const script = document.createElement('script');
        script.id = 'youtube-iframe-api';
        script.src = 'https://www.youtube.com/iframe_api';
        script.async = true;
        script.onerror = () => reject(new Error('YouTube API failed to load'));
        document.head.appendChild(script);
      }

      window.setTimeout(finish, 10000);
    });

    return this.ytApiPromise;
  }

  private destroyYouTube(): void {
    if (this.mountTimer !== undefined) {
      window.clearTimeout(this.mountTimer);
      this.mountTimer = undefined;
    }
    if (this.ytPlayer) {
      try {
        this.ytPlayer.destroy();
      } catch {
        this.ytPlayer = null;
      }
      this.ytPlayer = null;
    }
  }
}
