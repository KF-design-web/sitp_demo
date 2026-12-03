import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  ElementRef,
  computed,
  effect,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import { DomSanitizer, SafeResourceUrl } from '@angular/platform-browser';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { TrainerService } from '../../trainer/trainer.service';
import {
  EpisodeFormValues,
  TrainerChapter,
  TrainerCourseDetail,
} from '../../trainer/trainer.models';
import { LangService } from '../../core/lang.service';
import { ToastService } from '../../core/toast.service';
import { MediaService } from '../../core/media.service';
import { QuizService } from '../../quiz/quiz.service';
import {
  QuestionType,
  QuizDraft,
  QuizOptionDraft,
  QuizQuestionDraft,
} from '../../quiz/quiz.models';
import { CodingService } from '../../coding/coding.service';
import { CodingExerciseDraft, CodingLanguage } from '../../coding/coding.models';
import { ExamService } from '../../exam/exam.service';
import {
  ExamDraft,
  ExamDraftOption,
  ExamDraftQuestion,
  ExamQuestionType,
} from '../../exam/exam.models';
import { youtubeThumbnailUrl, youtubeVideoId } from '../../core/video-thumbnail';
import { Button } from '../../ui/button/button';
import { TextField } from '../../ui/text-field/text-field';
import { ErrorSlip } from '../../ui/error-slip/error-slip';
import { InfinityLoader } from '../../ui/infinity-loader/infinity-loader';
import { ConfirmModal } from '../../ui/confirm-modal/confirm-modal';
import { PictureUpload } from '../../ui/picture-upload/picture-upload';
import { VideoUpload } from '../../ui/video-upload/video-upload';
import { StatusBadge } from '../../ui/status-badge/status-badge';
import { TrainerResults } from '../../assessment/trainer-results';

interface VideoPreview {
  kind: 'iframe' | 'video' | 'none';
  src: SafeResourceUrl | null;
}

interface QuizMeta {
  attemptCount: number | null;
  passCount: number | null;
}

interface ExamMeta {
  attemptCount: number | null;
  passCount: number | null;
  bankSize: number;
  drawCount: number;
  version: number;
}

interface CodingTarget {
  episode: TrainerChapter;
  quiz: boolean;
}

const CODING_STARTERS: Record<CodingLanguage, string> = {
  HTML_CSS: `<main class="card">
  <h1>Hello from SITP</h1>
  <p>Edit the HTML and add a style block for the CSS.</p>
</main>`,
  JAVASCRIPT: `const app = document.getElementById('app');
if (app) {
  app.textContent = 'Hello from SITP';
}`,
  PYTHON: `print("Hello from SITP")`,
  JAVA: `public class Main {
  public static void main(String[] args) {
    System.out.println("Hello from SITP");
  }
}`,
};

function defaultCodingStarter(language: CodingLanguage): string {
  return CODING_STARTERS[language];
}

function emptyCodingDraft(): CodingExerciseDraft {
  return {
    title: 'Coding practice',
    prompt: '',
    language: 'JAVASCRIPT',
    starterCode: defaultCodingStarter('JAVASCRIPT'),
    expectedOutput: '',
    solutionCode: '',
  };
}

function emptyQuizDraft(): QuizDraft {
  return {
    title: 'Chapter quiz',
    passPercent: 70,
    questions: [
      {
        prompt: '',
        type: 'SINGLE_CHOICE',
        options: [
          { text: '', correct: true },
          { text: '', correct: false },
        ],
      },
    ],
  };
}

function emptyExamDraft(): ExamDraft {
  return {
    title: 'Final exam',
    questionCount: 30,
    passPercent: 70,
    timeLimitMinutes: 60,
    maxAttempts: 2,
    cooldownDays: 7,
    randomise: true,
    questions: [
      {
        prompt: '',
        type: 'SINGLE_CHOICE',
        options: [
          { text: '', correct: true },
          { text: '', correct: false },
        ],
      },
    ],
  };
}

@Component({
  selector: 'app-trainer-course-page',
  imports: [
    ReactiveFormsModule,
    RouterLink,
    Button,
    TextField,
    ErrorSlip,
    InfinityLoader,
    ConfirmModal,
    PictureUpload,
    VideoUpload,
    StatusBadge,
    TrainerResults,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  styles: [
    `
      .player-shell:fullscreen {
        display: flex;
        align-items: center;
        justify-content: center;
        background: #000;
      }
      .player-shell:fullscreen .player-frame {
        width: 100%;
        height: 100%;
        aspect-ratio: auto;
      }
    `,
  ],
  template: `
    <section class="mx-auto max-w-6xl">
      <header>
        <a routerLink="/trainer/courses" class="text-xs font-medium text-primary hover:underline">
          ← {{ t('trainer.backToCourses') }}
        </a>

        @if (course(); as c) {
          <div class="mt-2 flex flex-wrap items-start justify-between gap-3">
            <div class="min-w-0">
              <div class="flex flex-wrap items-center gap-2">
                <h1 class="text-xl font-bold text-ink">{{ c.title }}</h1>
                <app-status-badge [status]="c.status" />
              </div>
              <p class="mt-1 text-sm text-muted">
                {{ t('courses.audience-' + c.targetAudience) }} · {{ price(c) }}
              </p>
            </div>
            <div class="flex gap-2">
              <a
                [routerLink]="['/trainer/courses', c.id, 'edit']"
                class="inline-flex rounded-full border border-line px-3 py-1.5 text-xs font-semibold text-ink hover:border-primary hover:text-primary"
              >{{ t('trainer.editCourse') }}</a>
              <a
                routerLink="/trainer/courses/new"
                class="inline-flex rounded-full bg-primary px-3 py-1.5 text-xs font-semibold text-white hover:bg-primary-dark"
              >+ {{ t('trainer.newCourse') }}</a>
            </div>
          </div>
        }
      </header>

      <div class="mt-4">
        <app-error-slip [message]="errorMessage()" />
      </div>

      @if (loading()) {
        <div class="flex justify-center py-16">
          <app-infinity-loader [label]="t('trainer.loading')" />
        </div>
      } @else if (course(); as c) {
        @if (c.status === 'REJECTED' && c.reviewNote) {
          <div class="mt-4 flex flex-wrap items-center justify-between gap-3 rounded-xl border border-error/30 bg-error/5 px-4 py-3 text-sm text-error">
            <span>{{ c.reviewNote }}</span>
            <button
              type="button"
              class="rounded-full border border-error/40 px-3 py-1 text-[11px] font-semibold hover:bg-error/10"
              [disabled]="resubmitting()"
              (click)="resubmit()"
            >{{ t('trainer.resubmit') }}</button>
          </div>
        }

        <section class="mt-5 grid gap-5 rounded-xl border border-line bg-surface p-4 sm:grid-cols-[220px_minmax(0,1fr)]">
          <div class="overflow-hidden rounded-lg border border-line bg-paper">
            @if (c.thumbnailUrl && !courseCoverFailed()) {
              <img
                [src]="c.thumbnailUrl"
                alt=""
                class="aspect-video w-full object-cover"
                (error)="courseCoverFailed.set(true)"
              />
            } @else {
              <div class="flex aspect-video items-center justify-center text-xs text-muted">
                {{ t('trainer.formNoCover') }}
              </div>
            }
          </div>
          <div class="min-w-0 text-sm">
            <p class="text-muted">{{ c.description || t('trainer.noDescription') }}</p>
            @if (c.labels) {
              <div class="mt-2 flex flex-wrap gap-1.5">
                @for (label of labelsOf(c); track label) {
                  <span class="rounded-full border border-line bg-paper px-2 py-0.5 text-[11px] text-muted">{{ label }}</span>
                }
              </div>
            }
          </div>
        </section>

        <section class="mt-8">
          <div class="flex flex-wrap items-end justify-between gap-3">
            <div>
              <h2 class="text-sm font-semibold uppercase tracking-wide text-muted">{{ t('trainer.library') }}</h2>
              <p class="mt-1 text-xs text-muted">{{ t('trainer.libraryHint') }}</p>
            </div>
            <div class="flex flex-wrap items-center gap-2">
              <button
                type="button"
                class="inline-flex items-center rounded-full border border-line bg-surface px-3.5 py-1.5 text-xs font-semibold text-ink hover:border-primary hover:text-primary"
                (click)="openExam()"
              >{{ t('trainer.exam') }}</button>
              <button
                type="button"
                class="inline-flex items-center rounded-full bg-primary px-3.5 py-1.5 text-xs font-semibold text-white hover:bg-primary-dark"
                (click)="startAdd()"
              >+ {{ t('trainer.addEpisode') }}</button>
            </div>
          </div>

          @if (playing(); as episode) {
            <section #player class="mt-4 scroll-mt-24 rounded-xl border border-line bg-surface p-4">
              <div class="flex flex-wrap items-center justify-between gap-2">
                <div class="min-w-0">
                  <h3 class="truncate text-sm font-semibold text-ink">{{ episode.title }}</h3>
                  <p class="mt-0.5 text-[11px] text-muted">{{ t('trainer.playingInApp') }}</p>
                </div>
                <div class="flex items-center gap-2">
                  @if (playerEmbed().kind !== 'none') {
                    <button
                      type="button"
                      class="rounded-full border border-line px-2.5 py-1 text-[11px] font-semibold text-ink hover:border-primary hover:text-primary"
                      (click)="toggleFullscreen()"
                    >⛶ {{ isFullscreen() ? t('trainer.exitFullscreen') : t('trainer.fullscreen') }}</button>
                  }
                  <button
                    type="button"
                    class="rounded-full border border-line px-2.5 py-1 text-[11px] font-semibold text-muted hover:text-ink"
                    (click)="closePlayer()"
                  >✕ {{ t('trainer.closePlayer') }}</button>
                </div>
              </div>

              @if (playerEmbed().kind === 'none') {
                <p class="mt-3 rounded-lg border border-dashed border-line bg-paper px-4 py-8 text-center text-sm text-muted">
                  {{ t('trainer.videoPreviewEmpty') }}
                </p>
              } @else {
                <div
                  #playerShell
                  class="player-shell relative mx-auto mt-3 w-full max-w-[820px] overflow-hidden rounded-lg border border-line bg-black"
                >
                  <div class="player-frame relative aspect-video w-full">
                    @if (isFullscreen()) {
                      <button
                        type="button"
                        class="absolute right-3 top-3 z-20 rounded-full bg-black/70 px-3 py-1 text-[11px] font-semibold text-white hover:bg-black"
                        (click)="toggleFullscreen()"
                      >✕ {{ t('trainer.exitFullscreen') }}</button>
                    }
                    @if (playerLoading()) {
                      <div class="absolute inset-0 z-10 flex flex-col items-center justify-center gap-2 bg-surface/95">
                        <app-infinity-loader size="sm" [label]="t('trainer.previewLoading')" />
                      </div>
                    }
                    @if (playerEmbed().kind === 'iframe') {
                      <iframe
                        class="absolute inset-0 h-full w-full"
                        [src]="playerEmbed().src"
                        title="episode player"
                        allow="autoplay; encrypted-media; picture-in-picture; fullscreen"
                        allowfullscreen
                        (load)="playerReady()"
                        (error)="playerReady()"
                      ></iframe>
                    } @else {
                      <video
                        class="absolute inset-0 h-full w-full"
                        [src]="playerEmbed().src"
                        controls
                        (loadeddata)="playerReady()"
                        (error)="playerReady()"
                      ></video>
                    }
                  </div>
                </div>
              }
            </section>
          }

          @if (c.chapters.length === 0) {
            <p class="mt-3 rounded-xl border border-dashed border-line bg-surface px-4 py-8 text-sm text-muted">
              {{ t('trainer.noEpisodesText') }}
            </p>
          } @else {
            <div class="mt-3 overflow-x-auto rounded-xl border border-line bg-surface">
              <table class="w-full min-w-[820px] text-left text-sm">
                <thead class="bg-paper text-[10px] uppercase tracking-wide text-muted">
                  <tr>
                    <th class="px-4 py-3 font-semibold">#</th>
                    <th class="px-4 py-3 font-semibold">{{ t('trainer.col-cover') }}</th>
                    <th class="px-4 py-3 font-semibold">{{ t('trainer.col-episode') }}</th>
                    <th class="px-4 py-3 font-semibold">{{ t('trainer.col-video') }}</th>
                    <th class="px-4 py-3 text-right font-semibold">{{ t('trainer.col-actions') }}</th>
                  </tr>
                </thead>
                <tbody class="divide-y divide-line">
                  @for (episode of c.chapters; track episode.id) {
                    <tr class="align-middle hover:bg-paper/60">
                      <td class="px-4 py-3 font-mono text-xs text-muted">{{ episode.position }}</td>
                      <td class="px-4 py-3">
                        @if (episodeCover(episode) && !failedCovers().has(episode.id)) {
                          <img
                            [src]="episodeCover(episode)"
                            alt=""
                            class="h-10 w-16 rounded-md border border-line object-cover"
                            (error)="failCover(episode.id)"
                          />
                        } @else {
                          <div class="flex h-10 w-16 items-center justify-center rounded-md border border-dashed border-line bg-paper text-[10px] text-muted">—</div>
                        }
                      </td>
                      <td class="max-w-[380px] px-4 py-3">
                        <span class="font-medium text-ink">{{ episode.title }}</span>
                        @if (episode.labels) {
                          <span class="mt-0.5 block truncate text-xs text-muted">{{ episode.labels }}</span>
                        }
                      </td>
                      <td class="px-4 py-3">
                        @if (episode.videoUrl && videoKind(episode.videoUrl) !== 'none') {
                          <button
                            type="button"
                            class="inline-flex rounded-full border border-line px-2.5 py-1 text-[11px] font-semibold text-ink hover:border-primary hover:text-primary"
                            (click)="openPlayer(episode)"
                          >▶ {{ t('trainer.play') }}</button>
                        } @else {
                          <span class="text-xs text-muted">{{ t('trainer.videoNone') }}</span>
                        }
                      </td>
                      <td class="px-4 py-3">
                        <div class="flex flex-wrap items-center justify-end gap-2">
                          <button
                            type="button"
                            class="rounded-full border border-line px-2.5 py-1 text-[11px] font-semibold text-ink hover:border-primary hover:text-primary"
                            (click)="openCoding(episode, false)"
                          >{{ t('trainer.coding') }}</button>
                          <button
                            type="button"
                            class="rounded-full border border-line px-2.5 py-1 text-[11px] font-semibold text-ink hover:border-primary hover:text-primary"
                            (click)="openQuiz(episode)"
                          >{{ t('trainer.quiz') }}</button>
                          <button
                            type="button"
                            class="rounded-full border border-line px-2.5 py-1 text-[11px] font-semibold text-ink hover:border-primary hover:text-primary"
                            (click)="startEdit(episode)"
                          >{{ t('trainer.editEpisode') }}</button>
                          <button
                            type="button"
                            class="rounded-full border border-error/40 px-2.5 py-1 text-[11px] font-semibold text-error hover:bg-error/10"
                            (click)="deleteAsk.set(episode)"
                          >{{ t('trainer.deleteEpisode') }}</button>
                        </div>
                      </td>
                    </tr>
                  }
                </tbody>
              </table>
            </div>
          }

          @if (editorOpen()) {
            <section #editor class="mt-5 scroll-mt-24 rounded-xl border border-line bg-surface p-5">
              <div class="flex items-start justify-between gap-3">
                <div>
                  <h3 class="text-sm font-semibold text-ink">
                    {{ editingEpisode() ? t('trainer.editEpisodeTitle') : t('trainer.addEpisodeTitle') }}
                  </h3>
                  <p class="mt-1 text-xs text-muted">{{ t('trainer.episodeEditorHint') }}</p>
                </div>
                <button
                  type="button"
                  class="text-sm text-muted hover:text-ink"
                  (click)="closeEditor()"
                >✕</button>
              </div>

              <div class="mt-4 grid gap-5 lg:grid-cols-[minmax(0,1fr)_360px]">
                <div class="space-y-4">
                  <app-text-field
                    [label]="t('trainer.title')"
                    [formControl]="form.controls.title"
                    [error]="titleError()"
                    [showError]="submitted()"
                  />
                  <div>
                    <label class="block text-sm font-medium text-ink" for="episode-description">
                      {{ t('trainer.description') }}
                    </label>
                    <textarea
                      id="episode-description"
                      rows="3"
                      [formControl]="form.controls.description"
                      class="mt-1 w-full rounded-lg border border-line bg-surface px-3 py-2 text-sm text-ink focus:border-primary focus:outline-none focus:ring-2 focus:ring-primary/20"
                    ></textarea>
                  </div>
                  <div class="grid gap-4 sm:grid-cols-2">
                    <app-text-field [label]="t('trainer.labels')" [formControl]="form.controls.labels" />
                    @if (editingEpisode()) {
                      <app-text-field
                        [label]="t('trainer.position')"
                        [hint]="t('trainer.positionHint')"
                        [formControl]="form.controls.position"
                      />
                    }
                  </div>
                </div>

                <div class="space-y-4">
                  <div>
                    <span class="block text-sm font-medium text-ink">{{ t('trainer.cover') }}</span>
                    <div class="mt-1 overflow-hidden rounded-lg border border-line bg-paper">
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
                    <div class="mt-2 space-y-2">
                      <app-picture-upload
                        [currentUrl]="coverPreview()"
                        [removable]="customCover().length > 0"
                        (uploaded)="setCover($event)"
                        (removed)="clearCover()"
                      />
                      <app-text-field
                        [label]="t('trainer.thumbnail')"
                        [hint]="t('trainer.thumbnailHint')"
                        [formControl]="form.controls.thumbnailUrl"
                      />
                    </div>
                  </div>

                  <app-text-field
                    [label]="t('trainer.videoUrl')"
                    [hint]="t('trainer.videoUrlHint')"
                    [formControl]="form.controls.videoUrl"
                  />
                  <app-video-upload (uploaded)="setVideoUrl($event)" />

                  <div>
                    <span class="block text-sm font-medium text-ink">{{ t('trainer.videoPreview') }}</span>
                    <div class="relative mt-1 overflow-hidden rounded-lg border border-line bg-paper">
                      @if (videoPreview().kind === 'iframe') {
                        @if (previewLoading()) {
                          <div class="absolute inset-0 z-10 flex flex-col items-center justify-center gap-2 bg-surface/90">
                            <app-infinity-loader size="sm" [label]="t('trainer.previewLoading')" />
                          </div>
                        }
                        <iframe
                          class="aspect-video w-full"
                          [src]="videoPreview().src"
                          title="video preview"
                          allow="autoplay; encrypted-media; picture-in-picture; fullscreen"
                          allowfullscreen
                          (load)="previewReady()"
                          (error)="previewReady()"
                        ></iframe>
                      } @else if (videoPreview().kind === 'video') {
                        @if (previewLoading()) {
                          <div class="absolute inset-0 z-10 flex flex-col items-center justify-center gap-2 bg-surface/90">
                            <app-infinity-loader size="sm" [label]="t('trainer.previewLoading')" />
                          </div>
                        }
                        <video
                          #previewVideo
                          class="aspect-video w-full"
                          [src]="videoPreview().src"
                          controls
                          (loadeddata)="previewReady()"
                          (error)="previewReady()"
                        ></video>
                      } @else {
                        <div class="flex aspect-video items-center justify-center px-3 text-center text-xs text-muted">
                          {{ t('trainer.videoPreviewEmpty') }}
                        </div>
                      }
                    </div>
                    @if (videoPreview().kind === 'video') {
                      <button
                        type="button"
                        class="mt-2 inline-flex rounded-full border border-line px-2.5 py-1 text-[11px] font-semibold text-ink hover:border-primary hover:text-primary"
                        (click)="captureCover()"
                      >🖼 {{ t('trainer.useCurrentFrame') }}</button>
                    }
                  </div>
                </div>
              </div>

              <div class="mt-5 flex items-center justify-end gap-3 border-t border-line pt-4">
                <button
                  type="button"
                  class="rounded-full px-3 py-1.5 text-xs font-semibold text-muted hover:text-ink"
                  (click)="closeEditor()"
                >{{ t('trainer.formCancel') }}</button>
                <app-button type="button" [compact]="true" [loading]="savingEpisode()" (click)="saveEpisode()">
                  {{ t('trainer.saveEpisode') }}
                </app-button>
              </div>
            </section>
          }

          @if (quizChapter(); as quizEpisode) {
            <section #quizEditor class="mt-5 scroll-mt-24 rounded-xl border border-line bg-surface p-5">
              <div class="flex items-start justify-between gap-3">
                <div class="min-w-0">
                  <h3 class="truncate text-sm font-semibold text-ink">
                    {{ t('trainer.quizFor') }} {{ quizEpisode.title }}
                  </h3>
                  <p class="mt-1 text-xs text-muted">{{ t('trainer.quizReopens') }}</p>
                </div>
                <div class="flex items-center gap-3">
                  <button
                    type="button"
                    class="rounded-full border border-line px-2.5 py-1 text-[11px] font-semibold text-ink hover:border-primary hover:text-primary"
                    (click)="openCoding(quizEpisode, true)"
                  >{{ t('trainer.coding') }}</button>
                  <button
                    type="button"
                    class="text-sm text-muted hover:text-ink"
                    (click)="closeQuiz()"
                  >✕</button>
                </div>
              </div>

              @if (quizLoading()) {
                <div class="mt-4 flex items-center gap-3 text-sm text-muted">
                  <app-infinity-loader size="sm" [label]="t('trainer.loading')" />
                </div>
              } @else {
                <div class="mt-4 grid gap-4 sm:grid-cols-[minmax(0,1fr)_180px]">
                  <label class="block">
                    <span class="text-sm font-medium text-ink">{{ t('trainer.quizTitle') }}</span>
                    <input
                      type="text"
                      maxlength="200"
                      [value]="quizDraft().title"
                      (input)="onQuizTitle($event)"
                      class="mt-1 w-full rounded-lg border border-line bg-surface px-3 py-2 text-sm text-ink focus:border-primary focus:outline-none focus:ring-2 focus:ring-primary/20"
                    />
                  </label>
                  <label class="block">
                    <span class="text-sm font-medium text-ink">{{ t('trainer.quizPassMark') }}</span>
                    <input
                      type="number"
                      min="1"
                      max="100"
                      [value]="quizDraft().passPercent"
                      (input)="onQuizPassMark($event)"
                      class="mt-1 w-full rounded-lg border border-line bg-surface px-3 py-2 text-sm text-ink focus:border-primary focus:outline-none focus:ring-2 focus:ring-primary/20"
                    />
                  </label>
                </div>

                @if (quizMeta(); as meta) {
                  <p class="mt-2 text-[11px] text-muted">
                    {{ t('trainer.quizAttempts') }} {{ meta.attemptCount ?? 0 }} ·
                    {{ t('trainer.quizPassed') }} {{ meta.passCount ?? 0 }}
                  </p>
                } @else if (!quizExists()) {
                  <p class="mt-2 rounded-lg border border-dashed border-line bg-bg px-3 py-2 text-xs text-muted">
                    {{ t('trainer.quizEmpty') }}
                  </p>
                }

                <ol class="mt-4 space-y-3">
                  @for (question of quizDraft().questions; track $index; let qi = $index) {
                    <li class="rounded-xl border border-line bg-bg p-3">
                      <div class="flex flex-wrap items-center justify-between gap-2">
                        <span class="text-[11px] font-semibold uppercase tracking-wide text-muted">
                          {{ t('trainer.quizQuestion') }} {{ qi + 1 }}
                        </span>
                        <div class="flex items-center gap-2">
                          <select
                            [value]="question.type"
                            (change)="onQuestionType(qi, $event)"
                            class="rounded-lg border border-line bg-surface px-2 py-1 text-xs text-ink focus:border-primary focus:outline-none focus:ring-2 focus:ring-primary/20"
                          >
                            <option value="SINGLE_CHOICE">{{ t('trainer.quizSingle') }}</option>
                            <option value="MULTIPLE_CHOICE">{{ t('trainer.quizMultiple') }}</option>
                          </select>
                          <button
                            type="button"
                            class="rounded-full border border-error/40 px-2 py-0.5 text-[11px] font-semibold text-error hover:bg-error/10"
                            (click)="removeQuestion(qi)"
                          >{{ t('trainer.quizRemove') }}</button>
                        </div>
                      </div>

                      <textarea
                        rows="2"
                        maxlength="1000"
                        [value]="question.prompt"
                        [placeholder]="t('trainer.quizPrompt')"
                        (input)="onQuestionPrompt(qi, $event)"
                        class="mt-2 w-full rounded-lg border border-line bg-surface px-3 py-2 text-sm text-ink focus:border-primary focus:outline-none focus:ring-2 focus:ring-primary/20"
                      ></textarea>

                      <div class="mt-2 space-y-1.5">
                        @for (option of question.options; track $index; let oi = $index) {
                          <div class="flex items-center gap-2">
                            <input
                              [type]="question.type === 'MULTIPLE_CHOICE' ? 'checkbox' : 'radio'"
                              [name]="'draft-quiz-' + qi"
                              [checked]="option.correct"
                              [attr.aria-label]="t('trainer.quizCorrect')"
                              (change)="onOptionCorrect(qi, oi, $event)"
                              class="shrink-0 accent-[var(--color-primary)]"
                            />
                            <input
                              type="text"
                              maxlength="500"
                              [value]="option.text"
                              [placeholder]="t('trainer.quizOptionText')"
                              (input)="onOptionText(qi, oi, $event)"
                              class="w-full rounded-lg border border-line bg-surface px-3 py-1.5 text-sm text-ink focus:border-primary focus:outline-none focus:ring-2 focus:ring-primary/20"
                            />
                            <button
                              type="button"
                              class="shrink-0 text-xs text-muted hover:text-error disabled:opacity-40"
                              [disabled]="question.options.length <= 2"
                              (click)="removeOption(qi, oi)"
                            >✕</button>
                          </div>
                        }
                      </div>

                      <button
                        type="button"
                        class="mt-2 rounded-full border border-line px-2.5 py-1 text-[11px] font-semibold text-ink hover:border-primary hover:text-primary disabled:opacity-40"
                        [disabled]="question.options.length >= 6"
                        (click)="addOption(qi)"
                      >+ {{ t('trainer.quizAddOption') }}</button>
                    </li>
                  }
                </ol>

                @if (quizError()) {
                  <div class="mt-3">
                    <app-error-slip [message]="quizError()" />
                  </div>
                }

                <div class="mt-4 flex flex-wrap items-center justify-between gap-3 border-t border-line pt-4">
                  <button
                    type="button"
                    class="rounded-full border border-line px-3 py-1.5 text-xs font-semibold text-ink hover:border-primary hover:text-primary"
                    (click)="addQuestion()"
                  >+ {{ t('trainer.quizAddQuestion') }}</button>
                  <div class="flex flex-wrap items-center gap-3">
                    @if (quizExists()) {
                      <button
                        type="button"
                        class="rounded-full border border-error/40 px-3 py-1.5 text-xs font-semibold text-error hover:bg-error/10"
                        (click)="quizDeleteAsk.set(true)"
                      >{{ t('trainer.quizDelete') }}</button>
                    }
                    <button
                      type="button"
                      class="rounded-full px-3 py-1.5 text-xs font-semibold text-muted hover:text-ink"
                      (click)="closeQuiz()"
                    >{{ t('trainer.formCancel') }}</button>
                    <app-button
                      type="button"
                      [compact]="true"
                      [loading]="quizSaving()"
                      [loadingLabel]="t('trainer.quizSaving')"
                      (click)="saveQuiz()"
                    >{{ t('trainer.quizSave') }}</app-button>
                  </div>
                </div>
              }
            </section>
          }

          @if (codingTarget(); as target) {
            <section #codingEditor class="mt-5 scroll-mt-24 rounded-xl border border-line bg-surface p-5">
              <div class="flex items-start justify-between gap-3">
                <div class="min-w-0">
                  <h3 class="truncate text-sm font-semibold text-ink">
                    {{ t('trainer.codingFor') }} {{ target.episode.title }}
                  </h3>
                  <p class="mt-1 text-xs text-muted">
                    {{ target.quiz ? t('trainer.codingQuizHint') : t('trainer.codingEpisodeHint') }}
                  </p>
                </div>
                <button
                  type="button"
                  class="text-sm text-muted hover:text-ink"
                  (click)="closeCoding()"
                >✕</button>
              </div>

              @if (codingLoading()) {
                <div class="mt-4 flex items-center gap-3 text-sm text-muted">
                  <app-infinity-loader size="sm" [label]="t('trainer.loading')" />
                </div>
              } @else {
                <div class="mt-4 grid gap-5 lg:grid-cols-[minmax(0,0.9fr)_minmax(0,1.1fr)]">
                  <div class="space-y-4">
                    <label class="block">
                      <span class="text-sm font-medium text-ink">{{ t('trainer.codingTitle') }}</span>
                      <input
                        type="text"
                        maxlength="200"
                        [value]="codingDraft().title"
                        (input)="onCodingTitle($event)"
                        class="mt-1 w-full rounded-lg border border-line bg-surface px-3 py-2 text-sm text-ink focus:border-primary focus:outline-none focus:ring-2 focus:ring-primary/20"
                      />
                    </label>

                    <label class="block">
                      <span class="text-sm font-medium text-ink">{{ t('trainer.codingLanguage') }}</span>
                      <select
                        [value]="codingDraft().language"
                        (change)="onCodingLanguage($event)"
                        class="mt-1 w-full rounded-lg border border-line bg-surface px-3 py-2 text-sm text-ink focus:border-primary focus:outline-none focus:ring-2 focus:ring-primary/20"
                      >
                        @for (language of codingLanguages; track language) {
                          <option [value]="language">{{ t('coding.language.' + language) }}</option>
                        }
                      </select>
                    </label>

                    <label class="block">
                      <span class="text-sm font-medium text-ink">{{ t('trainer.codingPrompt') }}</span>
                      <textarea
                        rows="4"
                        maxlength="2000"
                        [value]="codingDraft().prompt"
                        (input)="onCodingPrompt($event)"
                        class="mt-1 w-full rounded-lg border border-line bg-surface px-3 py-2 text-sm text-ink focus:border-primary focus:outline-none focus:ring-2 focus:ring-primary/20"
                      ></textarea>
                    </label>
                  </div>

                  <div class="space-y-4">
                    <label class="block">
                      <span class="text-sm font-medium text-ink">{{ t('trainer.codingStarter') }}</span>
                      <textarea
                        rows="8"
                        maxlength="20000"
                        spellcheck="false"
                        wrap="off"
                        [value]="codingDraft().starterCode"
                        (input)="onCodingStarter($event)"
                        class="mt-1 w-full resize-y rounded-lg border border-line bg-bg px-3 py-2 font-mono text-xs leading-5 text-ink focus:border-primary focus:outline-none focus:ring-2 focus:ring-primary/20"
                      ></textarea>
                    </label>

                    <label class="block">
                      <span class="text-sm font-medium text-ink">{{ t('trainer.codingExpected') }}</span>
                      <span class="mt-1 block text-[11px] text-muted">
                        {{ codingNeedsExpected() ? t('trainer.codingExpectedRequired') : t('trainer.codingExpectedOptional') }}
                      </span>
                      <textarea
                        rows="3"
                        maxlength="20000"
                        spellcheck="false"
                        [value]="codingDraft().expectedOutput"
                        (input)="onCodingExpected($event)"
                        class="mt-1 w-full resize-y rounded-lg border border-line bg-bg px-3 py-2 font-mono text-xs leading-5 text-ink focus:border-primary focus:outline-none focus:ring-2 focus:ring-primary/20"
                      ></textarea>
                    </label>

                    <label class="block">
                      <span class="text-sm font-medium text-ink">{{ t('trainer.codingSolution') }}</span>
                      <span class="mt-1 block text-[11px] text-muted">{{ t('trainer.codingSolutionHint') }}</span>
                      <textarea
                        rows="4"
                        maxlength="20000"
                        spellcheck="false"
                        wrap="off"
                        [value]="codingDraft().solutionCode"
                        (input)="onCodingSolution($event)"
                        class="mt-1 w-full resize-y rounded-lg border border-line bg-bg px-3 py-2 font-mono text-xs leading-5 text-ink focus:border-primary focus:outline-none focus:ring-2 focus:ring-primary/20"
                      ></textarea>
                    </label>
                  </div>
                </div>

                @if (!codingExists()) {
                  <p class="mt-3 rounded-lg border border-dashed border-line bg-bg px-3 py-2 text-xs text-muted">
                    {{ t('trainer.codingEmpty') }}
                  </p>
                }

                @if (codingError()) {
                  <div class="mt-3">
                    <app-error-slip [message]="codingError()" />
                  </div>
                }

                <div class="mt-4 flex flex-wrap items-center justify-between gap-3 border-t border-line pt-4">
                  <p class="text-[11px] text-muted">{{ t('trainer.codingReopens') }}</p>
                  <div class="flex flex-wrap items-center gap-3">
                    @if (codingExists()) {
                      <button
                        type="button"
                        class="rounded-full border border-error/40 px-3 py-1.5 text-xs font-semibold text-error hover:bg-error/10"
                        (click)="codingDeleteAsk.set(true)"
                      >{{ t('trainer.codingDelete') }}</button>
                    }
                    <button
                      type="button"
                      class="rounded-full px-3 py-1.5 text-xs font-semibold text-muted hover:text-ink"
                      (click)="closeCoding()"
                    >{{ t('trainer.formCancel') }}</button>
                    <app-button
                      type="button"
                      [compact]="true"
                      [loading]="codingSaving()"
                      [loadingLabel]="t('trainer.codingSaving')"
                      (click)="saveCoding()"
                    >{{ t('trainer.codingSave') }}</app-button>
                  </div>
                </div>
              }
            </section>
          }

          @if (examOpen()) {
            <section #examEditor class="mt-5 scroll-mt-24 rounded-xl border border-line bg-surface p-5">
              <div class="flex items-start justify-between gap-3">
                <div class="min-w-0">
                  <h3 class="truncate text-sm font-semibold text-ink">{{ t('trainer.examTitleHeading') }}</h3>
                  <p class="mt-1 text-xs text-muted">{{ t('trainer.examReopens') }}</p>
                </div>
                <button
                  type="button"
                  class="text-sm text-muted hover:text-ink"
                  (click)="closeExam()"
                >✕</button>
              </div>

              @if (examLoading()) {
                <div class="mt-4 flex items-center gap-3 text-sm text-muted">
                  <app-infinity-loader size="sm" [label]="t('trainer.loading')" />
                </div>
              } @else {
                <div class="mt-4 grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
                  <label class="block sm:col-span-2 lg:col-span-3">
                    <span class="text-sm font-medium text-ink">{{ t('trainer.examTitle') }}</span>
                    <input
                      type="text"
                      maxlength="200"
                      [value]="examDraft().title"
                      (input)="onExamTitle($event)"
                      class="mt-1 w-full rounded-lg border border-line bg-surface px-3 py-2 text-sm text-ink focus:border-primary focus:outline-none focus:ring-2 focus:ring-primary/20"
                    />
                  </label>
                  <label class="block">
                    <span class="text-sm font-medium text-ink">{{ t('trainer.examQuestionCount') }}</span>
                    <input
                      type="number"
                      min="1"
                      max="200"
                      [value]="examDraft().questionCount"
                      (input)="onExamQuestionCount($event)"
                      class="mt-1 w-full rounded-lg border border-line bg-surface px-3 py-2 text-sm text-ink focus:border-primary focus:outline-none focus:ring-2 focus:ring-primary/20"
                    />
                  </label>
                  <label class="block">
                    <span class="text-sm font-medium text-ink">{{ t('trainer.examPassMark') }}</span>
                    <input
                      type="number"
                      min="1"
                      max="100"
                      [value]="examDraft().passPercent"
                      (input)="onExamPassMark($event)"
                      class="mt-1 w-full rounded-lg border border-line bg-surface px-3 py-2 text-sm text-ink focus:border-primary focus:outline-none focus:ring-2 focus:ring-primary/20"
                    />
                  </label>
                  <label class="block">
                    <span class="text-sm font-medium text-ink">{{ t('trainer.examMinutes') }}</span>
                    <input
                      type="number"
                      min="1"
                      max="600"
                      [value]="examDraft().timeLimitMinutes"
                      (input)="onExamTimeLimit($event)"
                      class="mt-1 w-full rounded-lg border border-line bg-surface px-3 py-2 text-sm text-ink focus:border-primary focus:outline-none focus:ring-2 focus:ring-primary/20"
                    />
                  </label>
                  <label class="block">
                    <span class="text-sm font-medium text-ink">{{ t('trainer.examMaxAttempts') }}</span>
                    <input
                      type="number"
                      min="1"
                      max="10"
                      [value]="examDraft().maxAttempts"
                      (input)="onExamMaxAttempts($event)"
                      class="mt-1 w-full rounded-lg border border-line bg-surface px-3 py-2 text-sm text-ink focus:border-primary focus:outline-none focus:ring-2 focus:ring-primary/20"
                    />
                  </label>
                  <label class="block">
                    <span class="text-sm font-medium text-ink">{{ t('trainer.examCooldown') }}</span>
                    <input
                      type="number"
                      min="0"
                      max="365"
                      [value]="examDraft().cooldownDays"
                      (input)="onExamCooldown($event)"
                      class="mt-1 w-full rounded-lg border border-line bg-surface px-3 py-2 text-sm text-ink focus:border-primary focus:outline-none focus:ring-2 focus:ring-primary/20"
                    />
                  </label>
                  <label class="flex items-center gap-2 pt-6 text-sm text-ink">
                    <input
                      type="checkbox"
                      [checked]="examDraft().randomise"
                      (change)="onExamRandomise($event)"
                      class="accent-[var(--color-primary)]"
                    />
                    <span>{{ t('trainer.examRandomise') }}</span>
                  </label>
                </div>

                @if (examMeta(); as meta) {
                  <p class="mt-3 text-[11px] text-muted">
                    {{ t('trainer.examAttempts') }} {{ meta.attemptCount ?? 0 }} ·
                    {{ t('trainer.examPassed') }} {{ meta.passCount ?? 0 }} ·
                    {{ t('trainer.examBank') }} {{ meta.bankSize }}/{{ meta.drawCount }} ·
                    {{ t('trainer.examVersion') }} {{ meta.version }}
                  </p>
                  @if (meta.bankSize < meta.drawCount) {
                    <p class="mt-2 rounded-lg border border-dashed border-line bg-bg px-3 py-2 text-xs text-muted">
                      {{ examBankWarning(meta) }}
                    </p>
                  }
                } @else if (!examExists()) {
                  <p class="mt-3 rounded-lg border border-dashed border-line bg-bg px-3 py-2 text-xs text-muted">
                    {{ t('trainer.examEmpty') }}
                  </p>
                }

                <ol class="mt-4 space-y-3">
                  @for (question of examDraft().questions; track $index; let qi = $index) {
                    <li class="rounded-xl border border-line bg-bg p-3">
                      <div class="flex flex-wrap items-center justify-between gap-2">
                        <span class="text-[11px] font-semibold uppercase tracking-wide text-muted">
                          {{ t('trainer.quizQuestion') }} {{ qi + 1 }}
                        </span>
                        <div class="flex items-center gap-2">
                          <select
                            [value]="question.type"
                            (change)="onExamQuestionType(qi, $event)"
                            class="rounded-lg border border-line bg-surface px-2 py-1 text-xs text-ink focus:border-primary focus:outline-none focus:ring-2 focus:ring-primary/20"
                          >
                            <option value="SINGLE_CHOICE">{{ t('trainer.quizSingle') }}</option>
                            <option value="MULTIPLE_CHOICE">{{ t('trainer.quizMultiple') }}</option>
                          </select>
                          <button
                            type="button"
                            class="rounded-full border border-error/40 px-2 py-0.5 text-[11px] font-semibold text-error hover:bg-error/10"
                            (click)="removeExamQuestion(qi)"
                          >{{ t('trainer.quizRemove') }}</button>
                        </div>
                      </div>

                      <textarea
                        rows="2"
                        maxlength="1000"
                        [value]="question.prompt"
                        [placeholder]="t('trainer.quizPrompt')"
                        (input)="onExamQuestionPrompt(qi, $event)"
                        class="mt-2 w-full rounded-lg border border-line bg-surface px-3 py-2 text-sm text-ink focus:border-primary focus:outline-none focus:ring-2 focus:ring-primary/20"
                      ></textarea>

                      <div class="mt-2 space-y-1.5">
                        @for (option of question.options; track $index; let oi = $index) {
                          <div class="flex items-center gap-2">
                            <input
                              [type]="question.type === 'MULTIPLE_CHOICE' ? 'checkbox' : 'radio'"
                              [name]="'draft-exam-' + qi"
                              [checked]="option.correct"
                              [attr.aria-label]="t('trainer.quizCorrect')"
                              (change)="onExamOptionCorrect(qi, oi, $event)"
                              class="shrink-0 accent-[var(--color-primary)]"
                            />
                            <input
                              type="text"
                              maxlength="500"
                              [value]="option.text"
                              [placeholder]="t('trainer.quizOptionText')"
                              (input)="onExamOptionText(qi, oi, $event)"
                              class="w-full rounded-lg border border-line bg-surface px-3 py-1.5 text-sm text-ink focus:border-primary focus:outline-none focus:ring-2 focus:ring-primary/20"
                            />
                            <button
                              type="button"
                              class="shrink-0 text-xs text-muted hover:text-error disabled:opacity-40"
                              [disabled]="question.options.length <= 2"
                              (click)="removeExamOption(qi, oi)"
                            >✕</button>
                          </div>
                        }
                      </div>

                      <button
                        type="button"
                        class="mt-2 rounded-full border border-line px-2.5 py-1 text-[11px] font-semibold text-ink hover:border-primary hover:text-primary disabled:opacity-40"
                        [disabled]="question.options.length >= 6"
                        (click)="addExamOption(qi)"
                      >+ {{ t('trainer.quizAddOption') }}</button>
                    </li>
                  }
                </ol>

                @if (examError()) {
                  <div class="mt-3">
                    <app-error-slip [message]="examError()" />
                  </div>
                }

                <div class="mt-4 flex flex-wrap items-center justify-between gap-3 border-t border-line pt-4">
                  <button
                    type="button"
                    class="rounded-full border border-line px-3 py-1.5 text-xs font-semibold text-ink hover:border-primary hover:text-primary"
                    (click)="addExamQuestion()"
                  >+ {{ t('trainer.quizAddQuestion') }}</button>
                  <div class="flex flex-wrap items-center gap-3">
                    @if (examExists()) {
                      <button
                        type="button"
                        class="rounded-full border border-error/40 px-3 py-1.5 text-xs font-semibold text-error hover:bg-error/10"
                        (click)="examDeleteAsk.set(true)"
                      >{{ t('trainer.examDelete') }}</button>
                    }
                    <button
                      type="button"
                      class="rounded-full px-3 py-1.5 text-xs font-semibold text-muted hover:text-ink"
                      (click)="closeExam()"
                    >{{ t('trainer.formCancel') }}</button>
                    <app-button
                      type="button"
                      [compact]="true"
                      [loading]="examSaving()"
                      [loadingLabel]="t('trainer.examSaving')"
                      (click)="saveExam()"
                    >{{ t('trainer.examSave') }}</app-button>
                  </div>
                </div>
              }
            </section>
          }
        </section>
      }

      <section class="mt-6">
        <app-trainer-results [courseId]="courseId()" />
      </section>
    </section>

    @if (deleteAsk()) {
      <app-confirm-modal
        [title]="t('trainer.deleteEpisodeTitle')"
        [text]="t('trainer.deleteEpisodeText')"
        [confirmLabel]="t('trainer.deleteEpisode')"
        [cancelLabel]="t('logout-confirm.cancel')"
        (confirm)="confirmDelete()"
        (cancel)="deleteAsk.set(null)"
      />
    }

    @if (quizDeleteAsk()) {
      <app-confirm-modal
        [title]="t('trainer.quizDeleteTitle')"
        [text]="t('trainer.quizDeleteText')"
        [confirmLabel]="t('trainer.quizDelete')"
        [cancelLabel]="t('logout-confirm.cancel')"
        (confirm)="confirmDeleteQuiz()"
        (cancel)="quizDeleteAsk.set(false)"
      />
    }

    @if (codingDeleteAsk()) {
      <app-confirm-modal
        [title]="t('trainer.codingDeleteTitle')"
        [text]="t('trainer.codingDeleteText')"
        [confirmLabel]="t('trainer.codingDelete')"
        [cancelLabel]="t('logout-confirm.cancel')"
        (confirm)="confirmDeleteCoding()"
        (cancel)="codingDeleteAsk.set(false)"
      />
    }

    @if (examDeleteAsk()) {
      <app-confirm-modal
        [title]="t('trainer.examDeleteTitle')"
        [text]="t('trainer.examDeleteText')"
        [confirmLabel]="t('trainer.examDelete')"
        [cancelLabel]="t('logout-confirm.cancel')"
        (confirm)="confirmDeleteExam()"
        (cancel)="examDeleteAsk.set(false)"
      />
    }
  `,
})
export class TrainerCoursePage {
  private trainer = inject(TrainerService);
  private router = inject(Router);
  private route = inject(ActivatedRoute);
  private toast = inject(ToastService);
  private lang = inject(LangService);
  private media = inject(MediaService);
  private quizService = inject(QuizService);
  private codingService = inject(CodingService);
  private examService = inject(ExamService);
  private fb = inject(NonNullableFormBuilder);
  private sanitizer = inject(DomSanitizer);

  private readonly params = toSignal(this.route.paramMap, {
    initialValue: this.route.snapshot.paramMap,
  });
  readonly courseId = computed(() => Number(this.params().get('id')));
  readonly loading = signal(true);
  readonly course = signal<TrainerCourseDetail | null>(null);
  readonly errorMessage = signal('');
  readonly editorOpen = signal(false);
  readonly editingEpisode = signal<TrainerChapter | null>(null);
  readonly playing = signal<TrainerChapter | null>(null);
  readonly savingEpisode = signal(false);
  readonly submitted = signal(false);
  readonly resubmitting = signal(false);
  readonly deleteAsk = signal<TrainerChapter | null>(null);
  readonly coverFailed = signal(false);
  readonly courseCoverFailed = signal(false);
  readonly previewLoading = signal(false);
  readonly playerLoading = signal(false);
  readonly isFullscreen = signal(false);
  readonly failedCovers = signal<ReadonlySet<number>>(new Set());

  readonly quizChapter = signal<TrainerChapter | null>(null);
  readonly quizLoading = signal(false);
  readonly quizSaving = signal(false);
  readonly quizError = signal('');
  readonly quizExists = signal(false);
  readonly quizMeta = signal<QuizMeta | null>(null);
  readonly quizDraft = signal<QuizDraft>(emptyQuizDraft());
  readonly quizDeleteAsk = signal(false);

  readonly codingTarget = signal<CodingTarget | null>(null);
  readonly codingLoading = signal(false);
  readonly codingSaving = signal(false);
  readonly codingError = signal('');
  readonly codingExists = signal(false);
  readonly codingDraft = signal<CodingExerciseDraft>(emptyCodingDraft());
  readonly codingDeleteAsk = signal(false);
  readonly codingLanguages: CodingLanguage[] = ['HTML_CSS', 'JAVASCRIPT', 'PYTHON', 'JAVA'];
  readonly examOpen = signal(false);
  readonly examLoading = signal(false);
  readonly examSaving = signal(false);
  readonly examError = signal('');
  readonly examExists = signal(false);
  readonly examMeta = signal<ExamMeta | null>(null);
  readonly examDraft = signal<ExamDraft>(emptyExamDraft());
  readonly examDeleteAsk = signal(false);
  readonly codingNeedsExpected = computed(() => {
    const language = this.codingDraft().language;
    return language === 'PYTHON' || language === 'JAVA';
  });

  private readonly editorRef = viewChild<ElementRef<HTMLElement>>('editor');
  private readonly quizEditorRef = viewChild<ElementRef<HTMLElement>>('quizEditor');
  private readonly codingEditorRef = viewChild<ElementRef<HTMLElement>>('codingEditor');
  private readonly examEditorRef = viewChild<ElementRef<HTMLElement>>('examEditor');
  private readonly playerRef = viewChild<ElementRef<HTMLElement>>('player');
  private readonly playerShell = viewChild<ElementRef<HTMLElement>>('playerShell');
  private readonly previewVideo = viewChild<ElementRef<HTMLVideoElement>>('previewVideo');
  private playerTimer: ReturnType<typeof setTimeout> | undefined;
  private previewTimer: ReturnType<typeof setTimeout> | undefined;
  private autoCover = '';
  private loadedId: number | null = null;

  readonly form = this.fb.group({
    title: ['', [Validators.required, Validators.maxLength(200)]],
    description: [''],
    labels: [''],
    videoUrl: [''],
    thumbnailUrl: [''],
    position: [''],
  });

  private readonly formValues = toSignal(this.form.valueChanges, {
    initialValue: this.form.getRawValue(),
  });

  readonly coverPreview = computed(() => (this.formValues().thumbnailUrl ?? '').trim());
  readonly coverVisible = computed(() => this.coverPreview().length > 0 && !this.coverFailed());
  readonly autoCoverUrl = computed(() =>
    youtubeThumbnailUrl((this.formValues().videoUrl ?? '').trim())
  );
  readonly customCover = computed(() =>
    this.coverPreview() === this.autoCoverUrl() ? '' : this.coverPreview()
  );
  readonly videoPreview = computed<VideoPreview>(() =>
    this.embed((this.formValues().videoUrl ?? '').trim())
  );
  readonly playerEmbed = computed<VideoPreview>(() => {
    const episode = this.playing();
    return episode ? this.embed((episode.videoUrl ?? '').trim()) : { kind: 'none', src: '' };
  });
  readonly titleError = computed(() => {
    this.submitted();
    this.formValues();
    const control = this.form.controls.title;
    return control.invalid && (this.submitted() || control.touched)
      ? this.t('error.required')
      : '';
  });

  constructor() {
    effect(() => {
      const preview = this.videoPreview();
      clearTimeout(this.previewTimer);
      if (preview.kind === 'none') {
        this.previewLoading.set(false);
        return;
      }
      this.previewLoading.set(true);
      this.previewTimer = setTimeout(() => this.previewLoading.set(false), 4000);
    });
    effect(() => {
      this.coverPreview();
      this.coverFailed.set(false);
    });
    effect(() => {
      const next = youtubeThumbnailUrl((this.formValues().videoUrl ?? '').trim());
      const current = this.form.controls.thumbnailUrl.value.trim();
      if (current === '' || current === this.autoCover) {
        if (current !== next) {
          this.form.controls.thumbnailUrl.setValue(next);
        }
      }
      this.autoCover = next;
    });

    const onFullscreenChange = () => this.isFullscreen.set(!!document.fullscreenElement);
    document.addEventListener('fullscreenchange', onFullscreenChange);
    inject(DestroyRef).onDestroy(() => {
      document.removeEventListener('fullscreenchange', onFullscreenChange);
      clearTimeout(this.playerTimer);
      clearTimeout(this.previewTimer);
    });

    this.route.paramMap.pipe(takeUntilDestroyed()).subscribe(() => this.loadAll());
  }

  t(key: string): string {
    return this.lang.t(key);
  }

  price(course: TrainerCourseDetail): string {
    return course.price === null || course.price === undefined
      ? '—'
      : `${course.price.toLocaleString('fr-FR')} XAF`;
  }

  labelsOf(course: TrainerChapter | TrainerCourseDetail): string[] {
    return (course.labels ?? '')
      .split(',')
      .map((label) => label.trim())
      .filter((label) => label.length > 0);
  }

  videoKind(url: string): VideoPreview['kind'] {
    return this.embed(url).kind;
  }

  episodeCover(episode: TrainerChapter): string {
    return (episode.thumbnailUrl ?? '').trim() || youtubeThumbnailUrl(episode.videoUrl);
  }

  failCover(episodeId: number): void {
    this.failedCovers.update((set) => new Set(set).add(episodeId));
  }

  loadAll(): void {
    const id = this.courseId();
    if (id !== this.loadedId) {
      this.loadedId = id;
      this.course.set(null);
      this.loading.set(true);
      this.errorMessage.set('');
      this.courseCoverFailed.set(false);
      this.failedCovers.set(new Set());
      this.previewLoading.set(false);
      this.playerLoading.set(false);
      this.closePlayer();
      this.closeEditor();
      this.closeQuiz();
      this.closeCoding();
      this.closeExam();
    }
    this.trainer.courseDetail(id).subscribe({
      next: (course) => {
        this.course.set(course);
        this.courseCoverFailed.set(false);
        this.failedCovers.set(new Set());
        this.loading.set(false);
      },
      error: (err: { status?: number }) => {
        this.loading.set(false);
        if (err?.status === 403 || err?.status === 404) {
          void this.router.navigateByUrl('/trainer/courses');
          return;
        }
        this.errorMessage.set(this.t('error.fallback'));
      },
    });
  }

  startAdd(): void {
    this.submitted.set(false);
    this.editingEpisode.set(null);
    this.form.reset({
      title: '',
      description: '',
      labels: '',
      videoUrl: '',
      thumbnailUrl: '',
      position: '',
    });
    this.editorOpen.set(true);
    this.scrollTo(this.editorRef);
  }

  startEdit(episode: TrainerChapter): void {
    this.submitted.set(false);
    this.editingEpisode.set(episode);
    this.form.reset({
      title: episode.title,
      description: episode.description ?? '',
      labels: episode.labels ?? '',
      videoUrl: episode.videoUrl ?? '',
      thumbnailUrl: episode.thumbnailUrl ?? '',
      position: String(episode.position),
    });
    this.editorOpen.set(true);
    this.scrollTo(this.editorRef);
  }

  closeEditor(): void {
    this.submitted.set(false);
    this.editorOpen.set(false);
    this.editingEpisode.set(null);
  }

  openPlayer(episode: TrainerChapter): void {
    if (this.playing()?.id === episode.id) {
      this.scrollTo(this.playerRef);
      return;
    }
    clearTimeout(this.playerTimer);
    this.playing.set(episode);
    this.playerLoading.set(true);
    this.playerTimer = setTimeout(() => this.playerLoading.set(false), 6000);
    this.scrollTo(this.playerRef);
  }

  playerReady(): void {
    clearTimeout(this.playerTimer);
    this.playerLoading.set(false);
  }

  previewReady(): void {
    clearTimeout(this.previewTimer);
    this.previewLoading.set(false);
  }

  closePlayer(): void {
    clearTimeout(this.playerTimer);
    if (document.fullscreenElement) {
      void document.exitFullscreen();
    }
    this.playing.set(null);
  }

  toggleFullscreen(): void {
    const shell = this.playerShell()?.nativeElement;
    if (!shell) {
      return;
    }
    if (document.fullscreenElement) {
      void document.exitFullscreen();
      return;
    }
    void shell.requestFullscreen();
  }

  setCover(url: string): void {
    this.form.controls.thumbnailUrl.setValue(url);
  }

  clearCover(): void {
    this.coverFailed.set(false);
    this.form.controls.thumbnailUrl.setValue('');
  }

  setVideoUrl(url: string): void {
    this.form.controls.videoUrl.setValue(url);
    this.toast.success(this.t('toast.videoUploaded'));
  }

  captureCover(): void {
    const video = this.previewVideo()?.nativeElement;
    if (!video || !video.videoWidth) {
      this.errorMessage.set(this.t('trainer.frameNotReady'));
      return;
    }
    try {
      const canvas = document.createElement('canvas');
      const scale = Math.min(1, 1280 / video.videoWidth);
      canvas.width = Math.max(1, Math.round(video.videoWidth * scale));
      canvas.height = Math.max(1, Math.round(video.videoHeight * scale));
      canvas.getContext('2d')?.drawImage(video, 0, 0, canvas.width, canvas.height);
      canvas.toBlob(
        (blob) => {
          if (!blob) {
            this.errorMessage.set(this.t('trainer.frameNotReady'));
            return;
          }
          const file = new File([blob], 'cover.jpg', { type: 'image/jpeg' });
          this.media.uploadPicture(file).subscribe({
            next: (response) => {
              this.form.controls.thumbnailUrl.setValue(response.url);
              this.toast.success(this.t('toast.pictureUploaded'));
            },
            error: () => this.errorMessage.set(this.t('media.uploadError')),
          });
        },
        'image/jpeg',
        0.85
      );
    } catch {
      this.errorMessage.set(this.t('trainer.frameBlocked'));
    }
  }

  saveEpisode(): void {
    this.errorMessage.set('');
    this.submitted.set(true);
    this.form.markAllAsTouched();
    if (this.form.invalid) {
      return;
    }

    const values = this.form.getRawValue();
    const body: EpisodeFormValues = {
      title: values.title.trim(),
      description: values.description.trim(),
      labels: values.labels.trim(),
      videoUrl: values.videoUrl.trim(),
      thumbnailUrl: values.thumbnailUrl.trim() || youtubeThumbnailUrl(values.videoUrl),
      position: values.position.trim(),
    };

    const editing = this.editingEpisode();
    this.savingEpisode.set(true);
    const request = editing
      ? this.trainer.updateEpisode(editing.id, body)
      : this.trainer.addEpisode(this.courseId(), body);

    request.subscribe({
      next: () => {
        this.savingEpisode.set(false);
        this.closeEditor();
        if (editing && this.playing()?.id === editing.id) {
          this.closePlayer();
        }
        this.toast.success(this.t('toast.episodeSaved'));
        this.loadAll();
      },
      error: (err) => {
        this.savingEpisode.set(false);
        this.errorMessage.set(this.lang.tApiError(err?.error?.message));
      },
    });
  }

  confirmDelete(): void {
    const episode = this.deleteAsk();
    if (!episode) {
      return;
    }
    this.deleteAsk.set(null);
    if (this.playing()?.id === episode.id) {
      this.closePlayer();
    }
    if (this.quizChapter()?.id === episode.id) {
      this.closeQuiz();
    }
    if (this.codingTarget()?.episode.id === episode.id) {
      this.closeCoding();
    }
    this.trainer.deleteEpisode(episode.id).subscribe({
      next: () => {
        this.toast.success(this.t('toast.episodeDeleted'));
        this.loadAll();
      },
      error: () => this.errorMessage.set(this.t('error.fallback')),
    });
  }

  openQuiz(episode: TrainerChapter): void {
    this.quizChapter.set(episode);
    this.quizError.set('');
    this.quizDeleteAsk.set(false);
    this.quizLoading.set(true);
    this.quizExists.set(false);
    this.quizMeta.set(null);
    this.quizDraft.set(emptyQuizDraft());
    this.scrollTo(this.quizEditorRef);
    this.loadQuizDraft(episode);
  }

  closeQuiz(): void {
    this.quizChapter.set(null);
    this.quizError.set('');
    this.quizDeleteAsk.set(false);
    this.quizLoading.set(false);
  }

  onQuizTitle(event: Event): void {
    this.patchDraft({ title: (event.target as HTMLInputElement).value });
  }

  onQuizPassMark(event: Event): void {
    const value = Number((event.target as HTMLInputElement).value);
    this.patchDraft({ passPercent: Number.isFinite(value) ? value : 0 });
  }

  onQuestionPrompt(index: number, event: Event): void {
    this.patchQuestion(index, { prompt: (event.target as HTMLTextAreaElement).value });
  }

  onQuestionType(index: number, event: Event): void {
    const question = this.quizDraft().questions[index];
    if (!question) {
      return;
    }
    const type = (event.target as HTMLSelectElement).value as QuestionType;
    if (type !== 'SINGLE_CHOICE') {
      this.patchQuestion(index, { type });
      return;
    }
    const kept = question.options.findIndex((option) => option.correct);
    const single = kept === -1 ? 0 : kept;
    this.patchQuestion(index, {
      type,
      options: question.options.map((option, position) => ({
        ...option,
        correct: position === single,
      })),
    });
  }

  onOptionText(questionIndex: number, optionIndex: number, event: Event): void {
    this.patchOption(questionIndex, optionIndex, {
      text: (event.target as HTMLInputElement).value,
    });
  }

  onOptionCorrect(questionIndex: number, optionIndex: number, event: Event): void {
    const checked = (event.target as HTMLInputElement).checked;
    const question = this.quizDraft().questions[questionIndex];
    if (!question) {
      return;
    }
    if (question.type !== 'SINGLE_CHOICE') {
      this.patchOption(questionIndex, optionIndex, { correct: checked });
      return;
    }
    this.patchQuestion(questionIndex, {
      options: question.options.map((option, position) => ({
        ...option,
        correct: position === optionIndex ? checked : false,
      })),
    });
  }

  addQuestion(): void {
    this.patchDraft({
      questions: [
        ...this.quizDraft().questions,
        {
          prompt: '',
          type: 'SINGLE_CHOICE',
          options: [
            { text: '', correct: true },
            { text: '', correct: false },
          ],
        },
      ],
    });
  }

  removeQuestion(index: number): void {
    this.patchDraft({
      questions: this.quizDraft().questions.filter((_, position) => position !== index),
    });
  }

  addOption(questionIndex: number): void {
    const question = this.quizDraft().questions[questionIndex];
    if (!question || question.options.length >= 6) {
      return;
    }
    this.patchQuestion(questionIndex, {
      options: [...question.options, { text: '', correct: false }],
    });
  }

  removeOption(questionIndex: number, optionIndex: number): void {
    const question = this.quizDraft().questions[questionIndex];
    if (!question || question.options.length <= 2) {
      return;
    }
    this.patchQuestion(questionIndex, {
      options: question.options.filter((_, position) => position !== optionIndex),
    });
  }

  saveQuiz(): void {
    const chapter = this.quizChapter();
    if (!chapter) {
      return;
    }
    const draft = this.quizDraft();
    const problem = this.validateQuiz(draft);
    if (problem) {
      this.quizError.set(problem);
      return;
    }

    this.quizError.set('');
    this.quizSaving.set(true);
    this.quizService.save(chapter.id, {
      ...draft,
      title: draft.title.trim() || 'Chapter quiz',
    }).subscribe({
      next: () => {
        this.quizSaving.set(false);
        this.quizExists.set(true);
        this.toast.success(this.t('trainer.quizSaved'));
        this.loadQuizDraft(chapter);
        this.loadAll();
      },
      error: (err) => {
        this.quizSaving.set(false);
        this.quizError.set(this.lang.tApiError(err?.error?.message));
      },
    });
  }

  confirmDeleteQuiz(): void {
    const chapter = this.quizChapter();
    if (!chapter) {
      return;
    }
    if (this.codingTarget()?.quiz && this.codingTarget()?.episode.id === chapter.id) {
      this.closeCoding();
    }
    this.quizDeleteAsk.set(false);
    this.quizService.remove(chapter.id).subscribe({
      next: () => {
        this.toast.success(this.t('trainer.quizDeleted'));
        this.closeQuiz();
        this.loadAll();
      },
      error: (err) => this.quizError.set(this.lang.tApiError(err?.error?.message)),
    });
  }

  examBankWarning(meta: ExamMeta): string {
    return this.t('trainer.examNeedBank')
      .replace('{count}', String(meta.bankSize))
      .replace('{draw}', String(meta.drawCount));
  }

  openExam(): void {
    this.examOpen.set(true);
    this.examError.set('');
    this.examDeleteAsk.set(false);
    this.examLoading.set(true);
    this.examExists.set(false);
    this.examMeta.set(null);
    this.examDraft.set(emptyExamDraft());
    this.scrollTo(this.examEditorRef);
    this.loadExamDraft();
  }

  closeExam(): void {
    this.examOpen.set(false);
    this.examError.set('');
    this.examDeleteAsk.set(false);
    this.examLoading.set(false);
  }

  onExamTitle(event: Event): void {
    this.patchExamDraft({ title: (event.target as HTMLInputElement).value });
  }

  onExamQuestionCount(event: Event): void {
    const value = Number((event.target as HTMLInputElement).value);
    this.patchExamDraft({ questionCount: Number.isFinite(value) ? value : 0 });
  }

  onExamPassMark(event: Event): void {
    const value = Number((event.target as HTMLInputElement).value);
    this.patchExamDraft({ passPercent: Number.isFinite(value) ? value : 0 });
  }

  onExamTimeLimit(event: Event): void {
    const value = Number((event.target as HTMLInputElement).value);
    this.patchExamDraft({ timeLimitMinutes: Number.isFinite(value) ? value : 0 });
  }

  onExamMaxAttempts(event: Event): void {
    const value = Number((event.target as HTMLInputElement).value);
    this.patchExamDraft({ maxAttempts: Number.isFinite(value) ? value : 0 });
  }

  onExamCooldown(event: Event): void {
    const value = Number((event.target as HTMLInputElement).value);
    this.patchExamDraft({ cooldownDays: Number.isFinite(value) ? value : 0 });
  }

  onExamRandomise(event: Event): void {
    this.patchExamDraft({ randomise: (event.target as HTMLInputElement).checked });
  }

  onExamQuestionPrompt(index: number, event: Event): void {
    this.patchExamQuestion(index, { prompt: (event.target as HTMLTextAreaElement).value });
  }

  onExamQuestionType(index: number, event: Event): void {
    const question = this.examDraft().questions[index];
    if (!question) {
      return;
    }
    const type = (event.target as HTMLSelectElement).value as ExamQuestionType;
    if (type !== 'SINGLE_CHOICE') {
      this.patchExamQuestion(index, { type });
      return;
    }
    const kept = question.options.findIndex((option) => option.correct);
    const single = kept === -1 ? 0 : kept;
    this.patchExamQuestion(index, {
      type,
      options: question.options.map((option, position) => ({
        ...option,
        correct: position === single,
      })),
    });
  }

  onExamOptionText(questionIndex: number, optionIndex: number, event: Event): void {
    this.patchExamOption(questionIndex, optionIndex, {
      text: (event.target as HTMLInputElement).value,
    });
  }

  onExamOptionCorrect(questionIndex: number, optionIndex: number, event: Event): void {
    const checked = (event.target as HTMLInputElement).checked;
    const question = this.examDraft().questions[questionIndex];
    if (!question) {
      return;
    }
    if (question.type !== 'SINGLE_CHOICE') {
      this.patchExamOption(questionIndex, optionIndex, { correct: checked });
      return;
    }
    this.patchExamQuestion(questionIndex, {
      options: question.options.map((option, position) => ({
        ...option,
        correct: position === optionIndex ? checked : false,
      })),
    });
  }

  addExamQuestion(): void {
    this.patchExamDraft({
      questions: [
        ...this.examDraft().questions,
        {
          prompt: '',
          type: 'SINGLE_CHOICE',
          options: [
            { text: '', correct: true },
            { text: '', correct: false },
          ],
        },
      ],
    });
  }

  removeExamQuestion(index: number): void {
    this.patchExamDraft({
      questions: this.examDraft().questions.filter((_, position) => position !== index),
    });
  }

  addExamOption(questionIndex: number): void {
    const question = this.examDraft().questions[questionIndex];
    if (!question || question.options.length >= 6) {
      return;
    }
    this.patchExamQuestion(questionIndex, {
      options: [...question.options, { text: '', correct: false }],
    });
  }

  removeExamOption(questionIndex: number, optionIndex: number): void {
    const question = this.examDraft().questions[questionIndex];
    if (!question || question.options.length <= 2) {
      return;
    }
    this.patchExamQuestion(questionIndex, {
      options: question.options.filter((_, position) => position !== optionIndex),
    });
  }

  saveExam(): void {
    const draft = this.examDraft();
    const problem = this.validateExam(draft);
    if (problem) {
      this.examError.set(problem);
      return;
    }

    this.examError.set('');
    this.examSaving.set(true);
    this.examService.save(this.courseId(), {
      ...draft,
      title: draft.title.trim() || 'Final exam',
    }).subscribe({
      next: () => {
        this.examSaving.set(false);
        this.examExists.set(true);
        this.toast.success(this.t('trainer.examSaved'));
        this.loadExamDraft();
        this.loadAll();
      },
      error: (err) => {
        this.examSaving.set(false);
        this.examError.set(this.lang.tApiError(err?.error?.message));
      },
    });
  }

  confirmDeleteExam(): void {
    this.examDeleteAsk.set(false);
    this.examService.remove(this.courseId()).subscribe({
      next: () => {
        this.toast.success(this.t('trainer.examDeleted'));
        this.closeExam();
        this.loadAll();
      },
      error: (err) => this.examError.set(this.lang.tApiError(err?.error?.message)),
    });
  }

  openCoding(episode: TrainerChapter, quiz: boolean): void {
    const target: CodingTarget = { episode, quiz };
    this.codingTarget.set(target);
    this.codingLoading.set(true);
    this.codingSaving.set(false);
    this.codingError.set('');
    this.codingExists.set(false);
    this.codingDeleteAsk.set(false);
    this.codingDraft.set(emptyCodingDraft());
    this.scrollTo(this.codingEditorRef);
    this.loadCodingDraft(target);
  }

  closeCoding(): void {
    this.codingTarget.set(null);
    this.codingLoading.set(false);
    this.codingSaving.set(false);
    this.codingError.set('');
    this.codingExists.set(false);
    this.codingDeleteAsk.set(false);
  }

  onCodingTitle(event: Event): void {
    this.patchCodingDraft({ title: (event.target as HTMLInputElement).value });
  }

  onCodingPrompt(event: Event): void {
    this.patchCodingDraft({ prompt: (event.target as HTMLTextAreaElement).value });
  }

  onCodingStarter(event: Event): void {
    this.patchCodingDraft({ starterCode: (event.target as HTMLTextAreaElement).value });
  }

  onCodingExpected(event: Event): void {
    this.patchCodingDraft({ expectedOutput: (event.target as HTMLTextAreaElement).value });
  }

  onCodingSolution(event: Event): void {
    this.patchCodingDraft({ solutionCode: (event.target as HTMLTextAreaElement).value });
  }

  onCodingLanguage(event: Event): void {
    const next = (event.target as HTMLSelectElement).value as CodingLanguage;
    if (!this.codingLanguages.includes(next)) {
      return;
    }
    const draft = this.codingDraft();
    const previousDefault = defaultCodingStarter(draft.language);
    const starterCode = draft.starterCode.trim() === '' || draft.starterCode === previousDefault
      ? defaultCodingStarter(next)
      : draft.starterCode;
    this.patchCodingDraft({ language: next, starterCode });
  }

  saveCoding(): void {
    const target = this.codingTarget();
    if (!target) {
      return;
    }
    const draft = this.codingDraft();
    const problem = this.validateCoding(draft);
    if (problem) {
      this.codingError.set(problem);
      return;
    }

    this.codingError.set('');
    this.codingSaving.set(true);
    const request = target.quiz
      ? this.codingService.saveQuiz(target.episode.id, draft)
      : this.codingService.saveChapter(target.episode.id, draft);
    request.subscribe({
      next: (exercise) => {
        if (this.codingTarget() === target) {
          this.codingExists.set(true);
          this.codingDraft.set({
            title: exercise.title,
            prompt: exercise.prompt,
            language: exercise.language,
            starterCode: exercise.starterCode,
            expectedOutput: exercise.expectedOutput ?? '',
            solutionCode: exercise.solutionCode ?? '',
          });
        }
        this.codingSaving.set(false);
        this.toast.success(this.t('trainer.codingSaved'));
        this.loadAll();
      },
      error: (err) => {
        this.codingSaving.set(false);
        this.codingError.set(this.lang.tApiError(err?.error?.message));
      },
    });
  }

  confirmDeleteCoding(): void {
    const target = this.codingTarget();
    if (!target) {
      return;
    }
    this.codingDeleteAsk.set(false);
    this.codingSaving.set(true);
    const request = target.quiz
      ? this.codingService.removeQuiz(target.episode.id)
      : this.codingService.removeChapter(target.episode.id);
    request.subscribe({
      next: () => {
        this.codingSaving.set(false);
        this.toast.success(this.t('trainer.codingDeleted'));
        this.closeCoding();
        this.loadAll();
      },
      error: (err) => {
        this.codingSaving.set(false);
        this.codingError.set(this.lang.tApiError(err?.error?.message));
      },
    });
  }

  private loadCodingDraft(target: CodingTarget): void {
    const request = target.quiz
      ? this.codingService.trainerQuiz(target.episode.id)
      : this.codingService.trainerChapter(target.episode.id);
    request.subscribe({
      next: (exercise) => {
        if (this.codingTarget() !== target) {
          return;
        }
        this.codingExists.set(true);
        this.codingDraft.set({
          title: exercise.title,
          prompt: exercise.prompt,
          language: exercise.language,
          starterCode: exercise.starterCode,
          expectedOutput: exercise.expectedOutput ?? '',
          solutionCode: exercise.solutionCode ?? '',
        });
        this.codingLoading.set(false);
      },
      error: (err) => {
        if (this.codingTarget() !== target) {
          return;
        }
        this.codingLoading.set(false);
        if (err?.status !== 404) {
          this.codingError.set(this.lang.tApiError(err?.error?.message));
        }
      },
    });
  }

  private validateCoding(draft: CodingExerciseDraft): string {
    if (!draft.prompt.trim()) {
      return this.t('trainer.codingNeedPrompt');
    }
    if (!draft.starterCode.trim()) {
      return this.t('trainer.codingNeedStarter');
    }
    if ((draft.language === 'PYTHON' || draft.language === 'JAVA')
        && !draft.expectedOutput.trim()) {
      return this.t('trainer.codingNeedExpected');
    }
    return '';
  }

  private patchCodingDraft(patch: Partial<CodingExerciseDraft>): void {
    this.codingDraft.update((draft) => ({ ...draft, ...patch }));
  }

  private loadExamDraft(): void {
    this.examService.trainerExam(this.courseId()).subscribe({
      next: (bank) => {
        if (!this.examOpen()) {
          return;
        }
        this.examExists.set(true);
        this.examMeta.set({
          attemptCount: bank.attemptCount,
          passCount: bank.passCount,
          bankSize: bank.questions.length,
          drawCount: bank.questionCount,
          version: bank.version,
        });
        this.examDraft.set({
          title: bank.title,
          questionCount: bank.questionCount,
          passPercent: bank.passPercent,
          timeLimitMinutes: bank.timeLimitMinutes,
          maxAttempts: bank.maxAttempts,
          cooldownDays: bank.cooldownDays,
          randomise: bank.randomise,
          questions: bank.questions.map((question) => ({
            prompt: question.prompt,
            type: question.type,
            options: question.options.map((option) => ({
              text: option.text,
              correct: option.correct === true,
            })),
          })),
        });
        this.examLoading.set(false);
      },
      error: (err) => {
        if (!this.examOpen()) {
          return;
        }
        this.examLoading.set(false);
        if (err?.status !== 404) {
          this.examError.set(this.lang.tApiError(err?.error?.message));
        }
      },
    });
  }

  private validateExam(draft: ExamDraft): string {
    if (draft.questions.length === 0) {
      return this.t('trainer.examNeedQuestion');
    }
    if (!Number.isInteger(draft.questionCount) || draft.questionCount < 1 || draft.questionCount > 200) {
      return this.t('trainer.examQuestionCountError');
    }
    if (!Number.isInteger(draft.passPercent) || draft.passPercent < 1 || draft.passPercent > 100) {
      return this.t('trainer.quizPassMarkError');
    }
    if (!Number.isInteger(draft.timeLimitMinutes)
        || draft.timeLimitMinutes < 1
        || draft.timeLimitMinutes > 600) {
      return this.t('trainer.examTimeError');
    }
    if (!Number.isInteger(draft.maxAttempts) || draft.maxAttempts < 1 || draft.maxAttempts > 10) {
      return this.t('trainer.examAttemptsError');
    }
    if (!Number.isInteger(draft.cooldownDays) || draft.cooldownDays < 0 || draft.cooldownDays > 365) {
      return this.t('trainer.examCooldownError');
    }
    for (const question of draft.questions) {
      if (!question.prompt.trim()) {
        return this.t('trainer.quizNeedPrompt');
      }
      if (question.options.length < 2) {
        return this.t('trainer.quizNeedOptions');
      }
      if (question.options.some((option) => !option.text.trim())) {
        return this.t('trainer.quizNeedOptionText');
      }
      const correct = question.options.filter((option) => option.correct).length;
      if (question.type === 'SINGLE_CHOICE' && correct !== 1) {
        return this.t('trainer.quizSingleNeedsOne');
      }
      if (question.type === 'MULTIPLE_CHOICE' && correct < 2) {
        return this.t('trainer.quizMultipleNeedsTwo');
      }
    }
    return '';
  }

  private patchExamDraft(patch: Partial<ExamDraft>): void {
    this.examDraft.update((draft) => ({ ...draft, ...patch }));
  }

  private patchExamQuestion(index: number, patch: Partial<ExamDraftQuestion>): void {
    this.examDraft.update((draft) => ({
      ...draft,
      questions: draft.questions.map((question, position) =>
        position === index ? { ...question, ...patch } : question,
      ),
    }));
  }

  private patchExamOption(
    questionIndex: number,
    optionIndex: number,
    patch: Partial<ExamDraftOption>,
  ): void {
    this.examDraft.update((draft) => ({
      ...draft,
      questions: draft.questions.map((question, questionPosition) =>
        questionPosition === questionIndex
          ? {
              ...question,
              options: question.options.map((option, optionPosition) =>
                optionPosition === optionIndex ? { ...option, ...patch } : option,
              ),
            }
          : question,
      ),
    }));
  }

  private loadQuizDraft(chapter: TrainerChapter): void {
    this.quizService.trainerQuiz(chapter.id).subscribe({
      next: (quiz) => {
        if (this.quizChapter()?.id !== chapter.id) {
          return;
        }
        this.quizExists.set(true);
        this.quizMeta.set({
          attemptCount: quiz.attemptCount,
          passCount: quiz.passCount,
        });
        this.quizDraft.set({
          title: quiz.title,
          passPercent: quiz.passPercent,
          questions: quiz.questions.map((question) => ({
            prompt: question.prompt,
            type: question.type,
            options: question.options.map((option) => ({
              text: option.text,
              correct: option.correct === true,
            })),
          })),
        });
        this.quizLoading.set(false);
      },
      error: (err) => {
        if (this.quizChapter()?.id !== chapter.id) {
          return;
        }
        this.quizLoading.set(false);
        if (err?.status !== 404) {
          this.quizError.set(this.lang.tApiError(err?.error?.message));
        }
      },
    });
  }

  private validateQuiz(draft: QuizDraft): string {
    if (draft.questions.length === 0) {
      return this.t('trainer.quizNeedQuestion');
    }
    if (!Number.isInteger(draft.passPercent) || draft.passPercent < 1 || draft.passPercent > 100) {
      return this.t('trainer.quizPassMarkError');
    }
    for (const question of draft.questions) {
      if (!question.prompt.trim()) {
        return this.t('trainer.quizNeedPrompt');
      }
      if (question.options.length < 2) {
        return this.t('trainer.quizNeedOptions');
      }
      if (question.options.some((option) => !option.text.trim())) {
        return this.t('trainer.quizNeedOptionText');
      }
      const correct = question.options.filter((option) => option.correct).length;
      if (question.type === 'SINGLE_CHOICE' && correct !== 1) {
        return this.t('trainer.quizSingleNeedsOne');
      }
      if (question.type === 'MULTIPLE_CHOICE' && correct < 2) {
        return this.t('trainer.quizMultipleNeedsTwo');
      }
    }
    return '';
  }

  private patchDraft(patch: Partial<QuizDraft>): void {
    this.quizDraft.update((draft) => ({ ...draft, ...patch }));
  }

  private patchQuestion(index: number, patch: Partial<QuizQuestionDraft>): void {
    this.quizDraft.update((draft) => ({
      ...draft,
      questions: draft.questions.map((question, position) =>
        position === index ? { ...question, ...patch } : question,
      ),
    }));
  }

  private patchOption(
    questionIndex: number,
    optionIndex: number,
    patch: Partial<QuizOptionDraft>,
  ): void {
    this.quizDraft.update((draft) => ({
      ...draft,
      questions: draft.questions.map((question, questionPosition) =>
        questionPosition === questionIndex
          ? {
              ...question,
              options: question.options.map((option, optionPosition) =>
                optionPosition === optionIndex ? { ...option, ...patch } : option,
              ),
            }
          : question,
      ),
    }));
  }

  resubmit(): void {
    this.resubmitting.set(true);
    this.trainer.submitForReview(this.courseId()).subscribe({
      next: () => {
        this.resubmitting.set(false);
        this.toast.success(this.t('toast.courseSubmitted'));
        this.loadAll();
      },
      error: () => {
        this.resubmitting.set(false);
        this.errorMessage.set(this.t('error.fallback'));
      },
    });
  }

  private scrollTo(ref: () => ElementRef<HTMLElement> | undefined): void {
    setTimeout(() => {
      ref()?.nativeElement.scrollIntoView({ behavior: 'smooth', block: 'start' });
    }, 60);
  }

  private embed(url: string): VideoPreview {
    if (!url) {
      return { kind: 'none', src: null };
    }
    const youtube = youtubeVideoId(url);
    if (youtube) {
      return {
        kind: 'iframe',
        src: this.sanitizer.bypassSecurityTrustResourceUrl(
          `https://www.youtube.com/embed/${youtube}?rel=0&modestbranding=1&playsinline=1`
        ),
      };
    }
    const vimeo = url.match(/vimeo\.com\/(\d+)/);
    if (vimeo) {
      return {
        kind: 'iframe',
        src: this.sanitizer.bypassSecurityTrustResourceUrl(
          `https://player.vimeo.com/video/${vimeo[1]}?playsinline=1`
        ),
      };
    }
    if (/^(https?:\/\/|\/)/i.test(url)) {
      return { kind: 'video', src: this.sanitizer.bypassSecurityTrustResourceUrl(url) };
    }
    return { kind: 'none', src: null };
  }
}
