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
import { youtubeThumbnailUrl, youtubeVideoId } from '../../core/video-thumbnail';
import { Button } from '../../ui/button/button';
import { TextField } from '../../ui/text-field/text-field';
import { ErrorSlip } from '../../ui/error-slip/error-slip';
import { InfinityLoader } from '../../ui/infinity-loader/infinity-loader';
import { ConfirmModal } from '../../ui/confirm-modal/confirm-modal';
import { PictureUpload } from '../../ui/picture-upload/picture-upload';
import { VideoUpload } from '../../ui/video-upload/video-upload';
import { StatusBadge } from '../../ui/status-badge/status-badge';

interface VideoPreview {
  kind: 'iframe' | 'video' | 'none';
  src: SafeResourceUrl | null;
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
            <button
              type="button"
              class="inline-flex items-center rounded-full bg-primary px-3.5 py-1.5 text-xs font-semibold text-white hover:bg-primary-dark"
              (click)="startAdd()"
            >+ {{ t('trainer.addEpisode') }}</button>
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
        </section>
      }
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
  `,
})
export class TrainerCoursePage {
  private trainer = inject(TrainerService);
  private router = inject(Router);
  private route = inject(ActivatedRoute);
  private toast = inject(ToastService);
  private lang = inject(LangService);
  private media = inject(MediaService);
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

  private readonly editorRef = viewChild<ElementRef<HTMLElement>>('editor');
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
    this.trainer.deleteEpisode(episode.id).subscribe({
      next: () => {
        this.toast.success(this.t('toast.episodeDeleted'));
        this.loadAll();
      },
      error: () => this.errorMessage.set(this.t('error.fallback')),
    });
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
