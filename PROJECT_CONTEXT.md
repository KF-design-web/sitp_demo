# PROJECT_CONTEXT.md

> **Refreshed 2026-11-24 (R6 — Media closed).** Supersedes the pre-R1 text that
> still described the maths captcha, Bunny Stream and MinIO. The canonical
> position is `notes/general/ROADMAP.md` (R1–R8); this file is the router to the
> code.

## 1. Purpose
Corporate e-learning platform (SITP) for a company in Cameroon. Two audiences: **interns** (free, time-boxed access) and **outsiders** (paid per course, lifetime ownership). Built as a deliberate Spring Boot practice project — architecture reasoning is a goal, not just code.

## 2. Stack & Versions
- **Java 17**, Spring Boot 4.1.1 (Maven, `mvnw`)
- Spring Data JPA, Spring Security, Spring Mail, springdoc-openapi 3.1.1
- **AWS SDK v2 (`s3`)** against any S3-compatible bucket (rclone locally, managed S3 in production)
- PostgreSQL (`sitp_demo`); H2 in-memory for tests
- Lombok (`@Getter/@Setter/@Builder` on all entities/DTOs)
- Frontend: Angular 21 + Tailwind 4 in `sitp-web/` (separate, proxy to `:8080`)

## 3. Architecture
**Package-by-feature** (vertical slices). Each feature owns its full stack: `model/`, `repository/`, `service/`, `controller/`, `dto/`, `exception/`. `common/` holds cross-cutting machinery (error shape, storage seam, secure code generator).

**Auth flow:** `SessionAuthFilter` (custom `OncePerRequestFilter`) reads `sitp_session` cookie → `AuthService.resolveSessionUser(token)` → sets `SecurityContext` with principal = `Long userId` + `ROLE_<enum>`. Stateless (no HTTP sessions). CSRF disabled. Single active session per user (login invalidates prior sessions).

**Data flow:** Controller → Service (`@Transactional`) → JPA Repository → PostgreSQL. DTOs are immutable records/built via `fromEntity`. Entities use `@Builder` + Lombok.

**Captcha (R1, 2026-11-10):** Google **reCAPTCHA v2 checkbox**. `RecaptchaService` verifies the token server-side against Google's `siteverify`; `app.recaptcha.verify=true` is the production default and **fails the boot** if the site or secret key is blank; the test profile sets `verify=false`. The browser gets the public site key from `GET /api/auth/captcha-config` and sends `captchaToken` on register and login. The arithmetic `CaptchaChallenge` entity/doors were deleted.

**Storage (R1, 2026-11-10):** `StorageProperties` + a plain S3 client (AWS SDK v2). The bucket is **private**; the app reads pictures back through its own public door `GET /api/media/pictures/**` (30-day cache). `S3PictureStorageService` stores pictures under `pictures/`; `UnavailablePictureStorageService` answers an honest **503** when storage is off. Episode files use the same bucket under `videos/`, read through `GET /api/media/videos/**` with HTTP **Range** (206) so seeking and fullscreen work. `ReceiptFileStore` writes payment receipts under `receipts/` when storage is on, keeps the local disk when off, and reads a legacy disk file **first** so old rows keep working. Nothing in the domain code knows the vendor: `STORAGE_ENDPOINT` + keys + bucket are the only differences between a laptop (`rclone serve s3`), a VPS, R2 or B2. An unreachable S3 at boot is now a **warning**, not a startup failure: the app boots and uploads answer **502** until the storage server returns.

**Video (R6, 2026-11-24):** every Bunny/video storage seam stays deleted; `Chapter.videoUrl` is a plain reference string holding the pasted link. `VideoLink` validates it at the door (http/https only — YouTube, Vimeo or a direct video file) and answers **400** "Paste a full video link starting with http:// or https:// (YouTube, Vimeo or a direct video)." for garbage, `iframe` HTML or `ftp://`. The learn screen builds the embed (YouTube iframe API, Vimeo iframe, or native `<video>`), and a link YouTube refuses shows the honest "This video is not available" overlay with an "Open the original video" escape — the server cannot know a video id is dead, only the player can. A chapter with no link says "This episode has no video yet."

**Email:** `EmailSender` interface with two impls — `ConsoleEmailSender` (default, `app.mail.enabled=false`) and `GmailEmailSender` (`@ConditionalOnProperty`). Verification codes are 6-digit, BCrypt-hashed, 15-min TTL. A failed send never rolls back a signup: the undelivered code is retired and the user can call `resend-verification` immediately.

## 4. Folder Structure
- `src/main/java/com/example/sitp/auth/` — register, login, logout, session, reCAPTCHA
- `.../user/` — User entity, Role/AccountType/Gender/Track enums, UserRepository, profile edit
- `.../course/` — Course, Chapter, Audience enum, CourseAccessGuard, catalog + detail + trainer studio
- `.../access/` — Session, RedeemableCode, RedeemableCodeStatus, code generation/redemption/revoke
- `.../verification/` — email verification, password reset, VerificationCode, EmailSender
- `.../payment/` — PaymentProof, receipt store, submit/queue/approve/reject/receipt doors
- `.../media/` — picture + episode-video upload, public read doors (video range-capable), services and DTOs
- `.../common/` — ErrorResponse, GlobalExceptionHandler, SecureCodeGenerator, StorageProperties, PictureStorageService, OpenApiConfig
- `src/test/java/...` — MockMvc integration tests + service/repository tests (H2)
- `sitp-web/` — Angular 21 frontend
- `notes/` — living project memory: `notes/general/ROADMAP.md` (canonical position), `SESSION-MEMORY.md` (snapshot, overwritten each session), `PROMPT-HISTORY.md` (append-only diary), `GIT-RULES.md` (locked commit/push law), `ARCHITECTURE.md` (locked decisions), `VISION-SYNC.md` (ledger), `REVAMP-QUESTIONS.md` / `FOLLOWUP-QUESTIONS.md` (gates), per-slice folders
- `SITP-Docs/` — original contract (requirements, api-spec, ai-context) plus `revamp-plan.md`

## 5. Core Entities
- **User**: id, email (unique), username (unique, lowercase), passwordHash, role (BOSS/TRAINER/ADMIN_ASSISTANT/TRAINEE), accountType (INTERN/OUTSIDER), firstName, lastName, phoneNumber?, address?, country?, gender?, birthdate?, profilePictureUrl?, enabled (default false), createdAt, updatedAt
- **Session**: id, user (ManyToOne), token (unique), active (default true), expiresAt
- **Course**: id, title, description?, labels?, thumbnailUrl?, price (BigDecimal, nullable), targetAudience (INTERN/OUTSIDER), status (PENDING/APPROVED/REJECTED), reviewNote?, reviewedAt?, trainer (ManyToOne, nullable — pre-slice + Boss-unassigned courses)
- **CourseReviewLog**: id, course (ManyToOne), reviewer (ManyToOne), decision (APPROVED/REJECTED), note?, decidedAt — append-only, one row per review decision; the history's `reviewedBy` reads the latest row
- **Chapter**: id, title, description?, labels?, thumbnailUrl?, videoUrl?, position, course (ManyToOne)
- **ChapterNote**: id, chapter (ManyToOne), user (ManyToOne), body, timestampSeconds?, createdAt, updatedAt — private per learner, the Q17 note parked until R6 and delivered with it
- **RedeemableCode**: id, code (unique), course (ManyToOne), claimant (ManyToOne?), validityDays?, status (ACTIVE/REVOKED), redeemedAt?, createdAt
- **VerificationCode**: id, username, purpose (VERIFY_EMAIL/RESET_PASSWORD), codeHash, expiresAt, used, createdAt
- **PaymentProof**: id, uploader (User), course, linkedCode? (RedeemableCode), fileUrl (relative key: `receipts/<uuid>-<name>` or a legacy disk name), amount (BigDecimal), paymentMethod (free String), status (PENDING/APPROVED/REJECTED), decidedAt?, createdAt

## 6. Key Endpoints
All POST/PUT bodies are **form-urlencoded** unless marked multipart.

| Method | Path | Purpose |
|---|---|---|
| POST | `/api/auth/register` | Form: email, username, password, passwordConfirm, firstName, lastName, phoneNumber?, address?, country?, gender?, birthdate?, captchaToken. Creates disabled user, sends email code. Always 201; header `X-Verification-Mail: sent|failed`. |
| POST | `/api/auth/login` | Form: **email**, password, captchaToken. Validates reCAPTCHA + creds, sets `sitp_session` cookie. |
| GET | `/api/auth/captcha-config` | Public. Returns `{siteKey}` for the Angular reCAPTCHA widget. |
| GET | `/api/auth/me` | Current user from session cookie (401 if dead/absent). |
| POST | `/api/auth/logout` | Invalidates session, clears cookie → 204. |
| POST | `/api/verification/verify-email` | Form: username, code. Enables the user **and signs them in** (sets `sitp_session`) → 204. |
| POST | `/api/verification/resend-verification` | Form: username. Fresh code; 404 unknown/already verified, 429 within 60 s of the last code. |
| POST | `/api/verification/forgot-password` | Form: email. Sends reset code; always 204 (unknown email or failed send stay silent). |
| POST | `/api/verification/reset-password` | Form: username, code, newPassword, newPasswordConfirm. Resets password, invalidates sessions → 204. |
| POST | `/api/users/me` | Form profile edit for the logged-in user → 200 updated `UserResponse`. |
| GET | `/api/courses` | Public catalog — **APPROVED courses only** (`status`/null legacy ⇒ APPROVED). Price only if authenticated (`priceVisible`). |
| GET | `/api/courses/mine` | The logged-in user's courses — **one row per course** (the best code wins), and one valid INTERN code lists every APPROVED intern course. |
| GET | `/api/courses/{id}` | Detail + chapters. Public door requires auth and an **APPROVED** course (else 404); access guard: exact ACTIVE code, or an INTERN holding any unexpired INTERN-course code. Boss bypasses. 403 otherwise. |
| POST | `/api/courses/trainer` | Trainer-only create (form: title, description?, targetAudience, price?) → 201, **PENDING**; trainer from principal. |
| GET | `/api/courses/trainer/mine` | Trainer's own courses only (all statuses + `reviewNote`). |
| GET | `/api/courses/trainer/{id}` | Trainer reads OWN course detail + episodes WITHOUT a redeemable code. |
| PUT | `/api/courses/{id}` | Trainer updates OWN course — title/description/labels/thumbnailUrl/price ONLY; `targetAudience` not editable. **Q15=A:** title/description/labels/cover change ⇒ PENDING; price-only keeps the status. |
| POST | `/api/courses/{id}/submit` | Trainer resubmits a REJECTED course ⇒ PENDING, clears the old reason; 409 when already APPROVED. |
| DELETE | `/api/courses/{id}` | Trainer deletes OWN course — 409 while redeemable codes exist; deletes chapters first → 204. |
| GET | `/api/admin/courses/review` | Publication queue (BOSS + ADMIN_ASSISTANT): PENDING courses with trainer name. 403 for anyone else. |
| GET | `/api/admin/courses/history` | Every course, pending or decided, newest first (BOSS + ADMIN_ASSISTANT). The review page reads this so approved/rejected courses stay visible; decided rows carry `reviewedAt` and `reviewedBy` (latest review-log row; legacy rows have no reviewer). |
| POST | `/api/admin/courses/{id}/approve` | BOSS/ADMIN_ASSISTANT approve a PENDING course ⇒ APPROVED + `reviewedAt` (logged). |
| POST | `/api/admin/courses/{id}/reject` | BOSS/ADMIN_ASSISTANT reject a PENDING course; form `reason` required (400 blank) ⇒ REJECTED + `reviewNote` + `reviewedAt` (logged). |
| POST | `/api/courses/{id}/chapters` | Trainer adds an episode to OWN course — title/description/labels/videoUrl?/thumbnailUrl?/position (auto-appends last) → 201. |
| PUT | `/api/chapters/{id}` | Trainer updates an episode of OWN course (all fields incl. position). |
| DELETE | `/api/chapters/{id}` | Trainer deletes an episode of OWN course → 204. |
| GET | `/api/chapters/{id}/notes` | The caller's OWN notes on a chapter they can open → 200 (anon 401, no course access 403). |
| POST | `/api/chapters/{id}/notes` | Form: body, timestampSeconds? → 201 `NoteResponse`. Blank body 400. |
| PUT | `/api/notes/{id}` | Edit OWN note (body, timestampSeconds?) → 200; someone else's note 404. |
| DELETE | `/api/notes/{id}` | Delete OWN note → 204; someone else's note 404. |
| POST | `/api/codes?courseId&count&validityDays?` | Generate codes (BOSS/ADMIN_ASSISTANT only). Intern minting requires 1–3650 days; outsider mint forces lifetime (null). |
| GET | `/api/codes?courseId&status&claimed&createdFrom&createdTo&revokedFrom&revokedTo&search&claimant&sort` | Filter the whole codes table (BOSS/ADMIN_ASSISTANT only); every param optional, filters AND together, dates are whole days, sort newest/oldest. The admin UI exposes code search, course, one state select (available / claimed / revoked), created dates and order; the other params remain API-only. |
| POST | `/api/codes/{code}/redeem` | Redeem code → grants course access. |
| POST | `/api/codes/{code}/revoke` | Revoke (BOSS/ADMIN_ASSISTANT) — ACTIVE→REVOKED, claimant/redeemedAt untouched; re-revoke 409. |
| POST | `/api/payment-proofs` | Multipart (file field `receipt`, plus courseId, amount, paymentMethod, transactionReference?). OUTSIDER only → 201. Unknown method 400; reference required for the three non-cash methods; dup pending 409; intern course 403. |
| GET | `/api/payment-methods` | The one fixed payment-method list (MTN Mobile Money · Orange Money · Bank transfer · Cash at the office) with labels and `referenceRequired` — any signed-in member. |
| GET | `/api/payment-proofs/pending` | Review queue (PENDING only). Admin_Assistant + Boss (Boss reads only). |
| GET | `/api/payment-proofs/history` | Every proof, pending or decided, newest first. Admin_Assistant + Boss. The admin page reads this so approved/rejected rows stay visible. |
| POST | `/api/payment-proofs/{id}/approve` | Admin_Assistant only → mints + claims a lifetime code in one transaction → 200. |
| POST | `/api/payment-proofs/{id}/reject` | Admin_Assistant only → row REJECTED + all uploader sessions killed → 200. |
| GET | `/api/payment-proofs/{id}/receipt` | Streams the stored receipt (Admin_Assistant + Boss only; buyer 403, anon 401). |
| GET | `/api/payment-proofs/trainer` | Trainer's own money trail: every proof for a course they own, all statuses, newest first → 200. |
| POST | `/api/media/pictures` | Multipart `file` (any authenticated member). JPG/PNG/WebP/GIF, 5 MB max → 201 `{url}`. 400 bad type/oversize; 503 "Picture upload is not configured." when storage is off. |
| GET | `/api/media/pictures/{*objectPath}` | Public read door for stored pictures (30-day cache). |
| POST | `/api/media/videos` | Multipart `file` (any authenticated member). MP4/WebM/OGG/MOV, 200 MB max → 201 `{url}`. 400 bad type/oversize; 503 "Video upload is not configured." when storage is off. |
| GET | `/api/media/videos/{*objectPath}` | Public playback door; answers `Range` with **206 + Content-Range** (7-day cache). |

## 7. Conventions
- **Naming**: packages lowercase, classes PascalCase, DTOs suffixed `Request`/`Response`, exceptions suffixed `Exception`.
- **Error handling**: `GlobalExceptionHandler` (`@RestControllerAdvice`) maps domain exceptions → `ErrorResponse(status, message, timestamp)`. All domain exceptions are bare `RuntimeException` subclasses (no fields).
- **DTO pattern**: Immutable, `@Getter @Builder`, static `fromEntity(entity)` factory. Records for simple shapes (ErrorResponse).
- **Auth approach**: Session cookie (`sitp_session`, HttpOnly, Secure, SameSite=Lax, 7-day). Principal is `Long userId`. Roles as `ROLE_<ENUM>`. **Login is by email**, not username.
- **Validation**: Jakarta `@Valid @ModelAttribute` on form DTOs. Custom setters normalize (trim/lowercase) email + username. `captchaToken` is `@NotBlank` on register/login.
- **Storage**: one seam (`PictureStorageService`) + `ReceiptFileStore`; both take `StorageProperties`; a missing/disabled storage never half-works — it answers 503 or falls back to disk, never silently drops bytes.
- **Code style**: Constructor injection (no `@Autowired`). `@Transactional` on service write methods. Lombok for boilerplate.

## 8. Important Decisions
- **Session over JWT** (locked): simpler revocation, no token storage on client.
- **Users born disabled**: email verification required before login. `AccountDisabledException` if not enabled.
- **Verification signs you in (2026-11-17)**: a correct email code enables the account **and** opens its session (`AuthService.openSession`; `SessionCookie` is the one cookie law for login, verification and logout) — the new member lands inside My learning instead of retyping the password. A wrong code mints no session (pinned).
- **Single active session**: login calls `invalidateByUserId` — financial anti-sharing measure.
- **Price visibility**: `priceVisible` flag in DTOs; price null for anonymous. Frontend never guesses.
- **Course detail access** (0d / 0f): `CourseAccessGuard` checks `RedeemableCode`. Two halves — (1) exact: a claimed ACTIVE code covering THIS course (expiry computed at read from `redeemedAt` + `validityDays`; null `validityDays` = the deliberate lifetime null); (2) intern: an INTERN holding ONE unexpired claimed code over an INTERN-targeted course opens EVERY INTERN-targeted course; an OUTSIDER only the exact course. No cover → `NoAccessGrantedException` (403). Boss reads every course without a code (read-only; edit doors stay owner-only).
- **Revoke door + duplicate law (0g, 2026-10-15):** revoke = one row edit ACTIVE→REVOKED (claimant/redeemedAt stay — the crossed-out row history); the claimant loses access at read. Re-revoking refuses 409 "This code was revoked." Duplicate redeem: an OUTSIDER claiming a course they already hold → 409 `CourseAlreadyHeldException` (code NOT burned); an INTERN claiming again is ALLOWED (renewal).
- **Trainer CRUD doors + studio (2026-10-15 → 2026-10-21):** create/list/update/delete are TRAINER-only (`requireTrainerId` → else 403); writes are owner-only via `getCourseForTrainer` (unknown → 404) → `CourseOwnershipException` 403 "This course belongs to another trainer." Update never touches `targetAudience`. Delete refuses 409 `CourseDeletionBlockedException` while any code exists, else wipes chapters then the course. Episode doors use the same law. Labels are free-text comma strings on Course + Chapter; thumbnails both. The owner detail door `GET /api/courses/trainer/{id}` exists so the owner needs no redeemable code.
- **Review audit + legacy stamp (2026-11-23 late):** every approve/reject writes one append-only `CourseReviewLog` row (reviewer, decision, reason, time); `GET /api/admin/courses/history` exposes the latest reviewer as `reviewedBy`, so the UI can print "Decided … · by …". Courses decided before `reviewed_at` existed are stamped with the honest floor `2026-11-23 00:00` by an idempotent boot backfill (`LegacyReviewBackfill` → `CourseService.backfillLegacyReviewedAt`), never an invented precise time. Legacy rows have no log row, so they show a date but no reviewer. Deleting a course deletes its log rows.
- **R1 storage decision (2026-11-10, replaces Bunny):** S3-compatible **private** bucket through the AWS SDK. Two prefixes: `pictures/` and `receipts/`. Pictures are read through the app's public door; receipts only through the assistant/Boss-only download door. Off by default; the honest 503 keeps the UI truthful. Local dev uses `rclone serve s3`; production points the same `STORAGE_*` values at managed S3. The free MinIO edition is archived (binaries 410 Gone) — not the enterprise path.
- **R1 receipts (Q3=B):** new receipts go into object storage under `receipts/`; legacy disk receipts remain readable (disk first, then S3); the buyer never gets a public receipt URL.
- **R1 video (Q6=C):** all Bunny classes/config/tests deleted; `Chapter.videoUrl` kept as a plain reference for R6's YouTube links; the trainer video-link input and library link line are hidden, not removed.
- **R1 captcha (item 4):** Google reCAPTCHA v2 replaces the arithmetic challenge. `verify=true` (default) refuses the request without a valid token and refuses to boot without keys; tests run `verify=false`. Google's **test key pair** is in `.env` today; real keys are required before the defence. Forgot-password is deliberately not reCAPTCHA-gated in R1. ⚠ **2026-11-11:** the developer reports the Angular widget does not render in the browser; the server-side proofs stand. Carried gap, deferred. **Resolved 2026-11-17:** the developer confirmed the widget renders and works on real keys.
- **Palette (2026-11-13, D1-AMEND-3):** `--color-primary: #7C0594` (royal plum, dominant) with `--color-primary-dark: #5E0470` and `--color-primary-soft: #D0BBD5`; `--color-accent: #C8791B` (gold, complementary) with `--color-accent-dark: #8A4E0C` and `--color-accent-soft: #F6E7D2`. The R1 gold-primary state (item 7) is preserved in `UI-DECISIONS.md` as D1-AMEND-2.
- **Brand slot (Q25, 2026-11-13):** `sitp-web/public/logo/sitp-logo.webp` (source `logo/Servoo_infinity.webp`) renders in the header via `ui/logo/logo.ts`; on image error the SITP wordmark is the fallback. The footer carries the confirmed full name **“Servoo Infinity Training Platform · SITP”**. Replacing the file swaps the mark with no code change.
- **Landing copy (Q24, 2026-11-13):** the hero leads with the real-field promise, names university students and professionals, and makes **Browse courses** the primary CTA. No course counts, testimonials or partner logos render until real data exists. Boss-managed categories remain an R4 build item; live DB counts remain R7.
- **R1 loader (item 10):** `InfinityLoader` (SVG lemniscate, reduced-motion aware) is wired into long actions; `tone="current"` lets buttons show it inline.
- **OpenApiConfig**: Customizer converts `$ref` object query params to form request bodies (form-urlencoded endpoints).

## 9. Current State
- **Done:** old Slices 1–6, UI waves 1–3, and **R1 — Foundation** (items 1, 4, 7, 10) closed on **2026-11-11**: suite **183/183 BUILD SUCCESS**, `ng build` **0** at **482.96 kB**, `ng test` **2/2** (re-run 2026-11-11, exit 0), Bunny gone from `src/` and `sitp-web/`, DB scan clean (`%b-cdn%` = 0, `%bunny%` = 0), live walk green (picture 201→read 200 same bytes; 400 bad type/oversize; 401 anon; receipt under `receipts/` downloaded byte-identically by assistant/Boss, 403 buyer), plus the two owed proofs re-run 2026-11-11: **storage off → 503** "Picture upload is not configured." and **wrong reCAPTCHA secret → 400** "Captcha check failed. Please try again."
- **R1 paperwork closed 2026-11-22:** the developer gave the word for the **two commits** (code+tests, then docs) and the **push** — Q34=C is spent.
- **R2 — Backbone implemented 2026-11-12, ✅ closed 2026-11-16:** the full public/learner/trainer/admin route map, `authGuard`/`rolesGuard` (guest → `/login?returnUrl=…`, wrong role → `/403`), 403/404/500, toast host, breadcrumbs, collapsible studio/admin sidebar, and lazy `PlaceholderPage` empty states. Proof in `logs/r2-proofs-2026-11-12.txt`; the developer's role walk on 2026-11-16 found three shell inconsistencies (learner-only My learning, studio proportions, dropdown dismissal) — all fixed and re-proved live. `ng build` exit 0 at **535.96 kB**, `ng test` **8/8**.
- **R3 — Entry implemented 2026-11-16, ✅ closed 2026-11-17:** register is a four-screen wizard (identity → password with live rules → robot check with review → check email) sharing one form model; login stays one step; forgot-password stays email → code + new password. Toasts cover profile/course/episode saves and deletes, code mint/revoke, picture upload, payment proof and payment decisions; blocking modals cover session expiry (401 → sign in with `returnUrl`) and API 5xx; field errors stay inline. `CaptchaField` shows a loading line until Google's script arrives. Proof: live wizard walk to step 3, forced-401 modal + redirect, forced-500 modal + close; `ng build` exit 0 at **559.07 kB** (warning ceiling 550→560 kB), `ng test` **8/8**, backend **190/190**. **2026-11-17:** verification now signs the member in — a correct code enables the account and mints the `sitp_session` cookie (same law as login); the page hydrates `/me` and lands on `/my-learning` (trainers → `/trainer`). Live probe: wrong code → 400 with no cookie, right code → 204 + cookie, and that cookie alone opened `/api/auth/me` 200. **Closed by the developer's real-mailbox walk on 2026-11-17** (user `naira`: account enabled, code used, session minted at verify time): register → code → verify landed inside with no second login. R3 is ✅.
- **R4 — Trainer ✅ closed 2026-11-22:** `Course` gained `status` (`PENDING`/`APPROVED`/`REJECTED`) and `reviewNote`; the catalog + public detail show APPROVED only. **Q14=B** one publication queue for BOSS + ADMIN_ASSISTANT (`GET /api/admin/courses/review`, `POST …/approve`, `POST …/reject` with a required, logged reason); **Q15=A** content/curriculum edits send an approved course back to PENDING while price-only edits do not; **Q16=A** the trainer reads the rejection reason and resubmits (`POST /api/courses/{id}/submit`). Trainers get their own payments table (`GET /api/payment-proofs/trainer`, scoped to their courses). On the developer's direction the UI was rebuilt table-first: dashboard = compact stats + pending/payments tables; `/trainer/courses` = course table; course create/edit = full form page (`/trainer/courses/new`, `/:id/edit`) with cover upload + preview and a publication rail; episode add/edit = inline panel (no modal) with cover and video preview; `/admin/courses/review` = queue table with inline rejection reason. Q17=A learner notes are recorded but parked with the player (R6). Legacy rows backfilled APPROVED. Proof: backend **198/198**, `ng test` **8/8**, `ng build` **547.99 kB**; live probe on `:8080`: create→PENDING (catalog 6)→queue→approve→catalog 7→delete→6, and reject→reason read→resubmit→PENDING. **Closed by the developer's browser walk on 2026-11-22** (create→PENDING→hidden→approve→visible, rejection reason + resubmit, payments table). One cleanup with the verdict: the placeholder **Curriculum** card on the course form and its three i18n keys were removed — episodes live on the manage page, which the course table and dashboard already link to (`ng build` **548.14 kB**, `ng test` **8/8**). **2026-11-21 browser-walk fixes:** the shared picture uploader now shows the current image with **Change** and **Remove** (profile, course cover, episode cover); learner episode lists render the stored cover or YouTube's own `hqdefault` instead of the placeholder; course-detail is now a lazy route. `ng build` **548.36 kB**, `ng test` **8/8**.
- **R5 — Commerce ✅ closed 2026-11-22:** the Q18=A list is one backend catalog (`GET /api/payment-methods`: MTN Mobile Money · Orange Money · Bank transfer · Cash at the office, each with `referenceRequired`). The proof form is now a dropdown fed by that endpoint, and the review queue filters by the same list, so the two screens cannot drift. `PaymentProof` gained `transactionReference`; the backend refuses a missing reference on the three non-cash methods and refuses any unknown method (**400**), storing only canonical labels. **Codes table filters (developer's ask):** `GET /api/codes` now accepts course, status, claimed, created-from/to, revoked-from/to, code-contains, claimant-contains and newest/oldest, all optional and ANDed; `RedeemableCode` gained `revokedAt` (stamped on revoke, null for old rows — honest, no backfill) and the admin page is one table with a filter bar plus Clear. Proof: backend **216/216 BUILD SUCCESS** (13 new pins: 4 payment-method, 9 code-filter), `ng build` exit 0, `ng test` **8/8**.
- **2026-11-23 hotfix (learner, storage, filter):** three separate causes. (1) `rclone serve s3` was not running on `:9000` while `.env` has `STORAGE_ENABLED=true`, so every receipt upload died with a generic **500**; storage now runs from `.s3data`, and a storage failure answers **502** "Receipt storage is unavailable." instead of "Unexpected server error." (2) The intern's 30-day code had expired (0 days left) and `/api/courses/mine` returned one row per claimed code — the same course twice after a new code — and hid the other INTERN courses; it now returns one row per course (best code wins) and a valid intern code lists every APPROVED intern course, matching the door rule. (3) The codes table filtered correctly (headless browser: 19 → 6 on Claimed), but legacy REVOKED rows carry no `revokedAt`, so revoked-date filters returned nothing; those rows now read **Not recorded** with a hint, and new revokes stamp the date. Old lowercase method labels (`orange money`) now match the queue filter case-insensitively. A fresh 30-day intern code (`HRE-T7S39FNG`) was minted and redeemed so the learner is unblocked; one test proof from `naira` sits PENDING (id 15) for the commerce walk.
- **2026-11-23 follow-up (leaner filters, payment & course-review history):** the codes filter bar was cut from ten controls to one compact row — code search, course, one **State** select (available / claimed / revoked), created-from/to and order; the revoked-date pair and the separate claimant box are gone from the UI (the API still accepts them), and the revocation hint only appears when State = revoked. The whole bar is now collapsed behind a small **Filters** button with an active-count badge, exactly like the payments page, so the table is all that shows by default. Payments: `GET /api/payment-proofs/history` (Admin_Assistant + Boss) returns every proof newest first, and the page reads it instead of the pending-only queue, so an approved or rejected proof stays visible with a status badge and decided date; a small **Filters** button reveals status (pending/approved/rejected) and method selects, and approve/reject stay available only on pending rows. Course review: `Course` gained `reviewedAt` (stamped on approve/reject, cleared on resubmit/reopen; null for legacy rows) and `GET /api/admin/courses/history` (Boss + Admin_Assistant) returns every course newest first; `/admin/courses/review` reads it (pending first, then newest) with a status badge, decided date, rejection reason, pending-only approve/reject buttons, and the same small collapsible **Filters** button for status.
- **2026-11-24 (review audit recorded):** the unrecorded late-2026-11-23 work is now documented and proved. `CourseReviewLog` (append-only reviewer/decision/note/time), `reviewedBy` on `CourseReviewResponse`, the `LegacyReviewBackfill` boot stamp (all six live courses now read `2026-11-23 00:00`), and the review page's extra **trainer** + **decided-from/to** filters. Proof: full backend **222/222 BUILD SUCCESS**, `ng build` exit 0 at **530.38 kB**, `ng test` **8/8**, `strip-comments.mjs check` = **0** (2 files cleaned); live Boss walk on `:8080`/`:4200` — seeded pending course → visible as Pending → Approve → "Decided 2026-11-24 · by Boss Demo" → history 200; status filter approved 7 / pending 0 / rejected 0, date range 7 → impossible range 0, trainer "Trainer Demo" 1, closing the panel keeps the filter and badge; probe course + log row deleted (6 courses, 0 log rows). Transcript `logs/course-review-live-walk-2026-11-24.txt`. **Uncommitted — no commit word yet.**
- **Q24/Q25 early implementation 2026-11-13:** landing hero/CTA and no-invented-numbers note, supplied logo in the header with wordmark fallback, footer full name, and a French sweep from “cours” to “Formation”. Proof: `logs/q24-q25-proof-2026-11-13.txt`; `ng build` exit 0 at **534.91 kB**, `ng test` **8/8**, screenshots `logs/q24-q25-home-2026-11-13.png` (EN) and `logs/q24-q25-home-fr-2026-11-13.png` (FR).
- **Git (2026-11-22):** the developer's word arrived — two commits (code+tests, then docs) carry the whole R1–R4 + Q24/Q25 tree, and all six commits are pushed to `origin/main` (exact ref recorded in `SESSION-MEMORY.md`'s hash note). Tree clean.
- **Resolved gap (2026-11-17):** the developer confirmed the widget works on real keys. Historic note (2026-11-11): the developer reported the Angular reCAPTCHA widget did not render in the browser; the server-side proofs stand. **Re-tested 2026-11-16:** the iframe renders in headless Chrome after Google's script arrives (~3–6 s) and `CaptchaField` now shows a loading line until then. If the browser still shows nothing after that line, the cause is network/keys. Local `.env` currently runs `STORAGE_ENABLED=true`; start rclone on `:9000` before uploading. The backend now boots even if rclone is down (one WARN, uploads 502).
- **R6 — Media built and proved 2026-11-24; the developer's browser walk is the closing verdict** (`Scenario 4` in `notes/SCENARIOS.md`): YouTube/Vimeo/direct links validated at the door and played in the learn screen (Q21/Q22), thumbnails stored or derived from the link (Q23), and Q17 learner notes delivered as private per-user rows with player timestamps. Files: `VideoLink`, `ChapterNote`, `ChapterNoteService`, `ChapterNoteController`, `NoteRequest`/`NoteResponse`, `NoteNotFoundException`, `InvalidVideoLinkException`; frontend `core/video-embed.ts` + `notes/` + `pages/learn/learn.ts`. Proof (re-run 2026-11-24, after the interrupted session's figures were found wrong): backend **237/237 BUILD SUCCESS**, `ng build` exit 0 at **535.74 kB**, `ng test` **11/11**, `strip-comments check` = **0**; API walk `logs/r6-live-walk-2026-11-24.txt` (learner opens the episode, note save/edit/delete, outsider 403, garbage/`iframe`/`ftp` links 400, throwaway course cleaned); browser walks `logs/r6-browser-*.txt` (iframe created, unavailable overlay, no-video overlay, unplayable-link overlay, note saved showing `0:00` + toast). The interrupted session had also skipped the diary entry — booked as #211.
- **Next:** walk **Scenario 4** for the R6 verdict, then **R7 — Public face** (remaining Q24/Q25 landing work, live DB counts, 11 + 15) on the developer's word. R6 proved 2026-11-24; R5 closed 2026-11-22 (payment-method catalog + codes filters); R4 closed 2026-11-22 by the browser walk; R3 closed 2026-11-17 by the real-mailbox walk. The Q7–Q37 pass is answered and registered in `VISION-SYNC.md` §5.1; Q7=A route map, Q8=A dropped features, Q9=A admin scope, Q10=C top bar + studio/admin sidebar. Q24 landing content and Q25 logo path/full name were supplied on 2026-11-13 and implemented early the same day; **Q35=B keeps this file**. Q31 standards table and Q32 signatory remain R8 inputs.
- **Tech debt:** `Track` enum exists but unused (label-only by design). No progress tracking (R8). Receipts/receipt-URL columns carry legacy disk names by design.

## 10. Session Tracking & Followups
The project is **self-documenting across sessions** via `notes/`:
- **`notes/general/ROADMAP.md`** — canonical position: R1–R8 ladder, what closes each row. Read FIRST.
- **`notes/general/SESSION-MEMORY.md`** — living snapshot: where we stand, locked decisions, teaching-style contract. **Overwritten** at end of each session.
- **`notes/general/PROMPT-HISTORY.md`** — append-only diary: every developer prompt verbatim + an Outcome line. Read its TAIL to recall where a disconnected session died.
- **`notes/general/GIT-RULES.md`** — commit message style (one plain-English line, no project vocab, no footers/trailers), single-author rule, pre-push verification ritual, `--force-with-lease` policy. Standing exclusions: `mvnw`, `.md`.
- **`notes/general/ARCHITECTURE.md`** — "we decided, stop re-litigating" list. Read before ANY design discussion.
- **`notes/general/VISION-SYNC.md`** — R1–R8 ledger + reconciliation of the 15-item vision against locked decisions.
- **`notes/general/REVAMP-QUESTIONS.md`** / **`FOLLOWUP-QUESTIONS.md`** — the two answer gates.
- **Per-slice folders** (`notes/slice-N/`) — historical tasklists, previews, walks. Append-only.
- **Root `ANSWER-SHEET-Q7-Q37.txt`** — the printable Q7–Q37 gate (lettered options + blanks).
- **`notes/SCENARIOS.md`** — boss/trainer/intern test personas + runnable scenarios.
- **`notes/general/IMAGE-STORAGE-DIARY.md`** — the picture/receipt storage walk (why S3 replaced Bunny, upload/read flow, config, failure edges, gotchas) for the development diary.

**Followup mechanism:** each session starts by reading `ROADMAP.md` + `SESSION-MEMORY.md` + tail of `PROMPT-HISTORY.md`; ends by overwriting `SESSION-MEMORY.md` and appending to `PROMPT-HISTORY.md`. Conflicts between code and `SITP-Docs/` are **flagged loudly** (⚠ REALITY FLAG), never silently resolved.

## 11. Gotchas
- **Form-urlencoded, not JSON**: POST/PUT endpoints consume `application/x-www-form-urlencoded` (multipart for pictures/receipts). Use `@ModelAttribute`, not `@RequestBody`.
- **Principal is `Long`**, not `User`. Cast: `(Long) auth.getPrincipal()`.
- **Login takes `email`**, not username; both register and login require `captchaToken`.
- **reCAPTCHA in tests**: the test profile sets `app.recaptcha.verify=false`, but a **blank** token still fails — pass any non-blank string. Google's test secret always passes, which is why the wrong-secret run is the real wiring proof.
- **Storage in tests**: `application-test.yaml` forces `app.storage.enabled=false`. Without that, the context inherits `.env`'s `STORAGE_ENABLED=true` and every test tries `localhost:9000` (the #192 finding: 153 context errors).
- **Storage server down at boot**: with `STORAGE_ENABLED=true`, an unreachable `STORAGE_ENDPOINT` used to abort the whole context (`SdkClientException` in `ensureBucketExists`). Since 2026-11-21 it logs one WARN and continues; picture/video/receipt operations answer **502** until the server is back. Start rclone first if you want uploads immediately.
- **Tests use `@Transactional(NOT_SUPPORTED)`** + manual `cleanTables()` — each test wipes all tables.
- **`ddl-auto: update`** in prod, `create-drop` in tests. No Flyway/Liquibase.
- **Security permits**: `/api/auth/register`, `/api/auth/login`, `/api/auth/captcha-config`, `/api/verification/**`, `GET /api/courses`, `GET /api/media/pictures/**`, `GET /api/media/videos/**`, Swagger. Everything else needs auth; `/api/courses/{id}` needs the access guard on top.
- **Email codes are BCrypt-hashed** — cannot query plaintext. Console sender logs them.
- **Receipts**: relative keys, never absolute paths. `ReceiptFileStore` reads a legacy disk file before S3 so pre-R1 rows keep working.
- **`.env` is read by Spring** (`optional:file:.env[.properties]`), so storage/mail/reCAPTCHA keys survive terminal restarts. It is gitignored.

## 12. Key Smells & Signatures (things that look wrong but aren't)
- **`RedeemableCodeService.computeAccessUntil`** returns a raw `String` (`"lifetime"`, or `"X days left"` for an intern claimant with a validity box — display contract, not a date). Expiry is computed at read (null `validityDays` = lifetime; intern rows never mint without one).
- **`reviewedBy` is derived, not stored on `Course`**: it is the reviewer name from the latest `CourseReviewLog` row. Legacy courses (decided before the log existed) show `reviewedAt` but no `reviewedBy` — that is the honest record, not a missing join.
- **A dead YouTube id is invisible to the backend**: `VideoLink` validates shape only (http/https), never liveness. "This video is not available" comes from the player's `onError` in the learn page — that overlay is the honest detector, not a missing server check.
- **`ChapterNote` privacy is ownership, not role**: list/edit/delete answer **404** for another learner's note (never 403), so the door never confirms that a note exists. Notes for a course you cannot open answer **403** at the course guard first.
- **`RegisterRequest.setEmail/setUsername`** trim + lowercase via custom setters — normalization happens at the DTO boundary, not in the service.
- **`VerificationService`** uses `passwordEncoder.encode(codeHash)` for verification codes (BCrypt on 6-digit codes). Works but unusual — don't "fix" it to plain hashing without considering timing attacks.
- **Repository signatures** to know: `RedeemableCodeRepository.findByClaimantIdAndCourseIdAndStatus` + `findByClaimantIdAndStatus` (both `List`-returning — the intern half needs to SCORE time boxes per row), `VerificationCodeRepository.findFirstByUsernameIgnoreCaseAndPurposeAndUsedFalseOrderByCreatedAtDesc`, `SessionRepository.invalidateByUserId` (`@Modifying` bulk update).
- **`CourseService`** reads `SecurityContextHolder` directly (not method-param `Authentication`) — consistent pattern in this codebase.
- **`ReceiptFileStore`** prefers the local disk file even when S3 is on — that is the legacy-compatibility law, not a bug.
- **`PictureController.read`** serves any authenticated-free path under `pictures/`; the bucket stays private and this door is the only public read.

## 13. Representative Test Pattern
```java
@SpringBootTest @AutoConfigureMockMvc @ActiveProfiles("test")
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class SomeControllerTest {
    @Autowired MockMvc mockMvc;
    @Autowired SomeRepository repo;
    // each test: cleanTables() → seed → mockMvc.perform(get("/api/..."))
    // assertions via jsonPath / status().isXxx()
}
```
- H2 in-memory, `create-drop`, no SMTP (`app.mail.enabled=false`), no S3 (`app.storage.enabled=false`), no Google round-trip (`app.recaptcha.verify=false`).
- Captcha: pass any non-blank `captchaToken`.
- Auth: POST `/api/auth/login` with the **email** → capture `sitp_session` cookie → send as `Cookie` header.

## 14. Frontend API Consumption (Angular)
- **Proxy**: browser → `:4200` → `/api/*` proxied to `:8080`. Never call `:8080` directly from browser.
- **Auth**: login POST form-urlencoded → store `sitp_session` cookie (HttpOnly, so JS can't read it) → send on every request via `withCredentials` / interceptor.
- **Captcha**: `core/captcha`/`captcha-field` fetches `/api/auth/captcha-config`, renders the Google v2 widget, and sends its token.
- **Media**: `core/media.service.ts` POSTs `FormData` to `/api/media/pictures` / `/api/media/videos`; `ui/picture-upload` and `ui/video-upload` are shared by profile, trainer cover and episode editor. `picture-upload` shows the current picture with **Change** and **Remove** (the parent owns the URL). Episode covers come from the YouTube thumbnail automatically (`core/video-thumbnail.ts`), a captured frame of an uploaded video, or a manual upload/link; learner episode lists render the stored cover first, then YouTube's own thumbnail.
- **Errors**: backend returns `ErrorResponse {status, message, timestamp}` — Angular interceptor extracts `message` to display.
- **Routes** (`app.routes.ts`, R2 map): public `''`, `login`, `register`, `verify-email`, `forgot-password`, `welcome`, `teach`, `courses`, `categories`, `categories/:slug`, `search`, `courses/:id`; learner `my-learning` (`dashboard` redirects), `learn/:courseId/:chapterId`, `certificates`, `payments`, `account/profile|security|notifications`, `profile/:username`; trainer `trainer`, `trainer/courses`, `trainer/courses/new`, `trainer/courses/:id`, `trainer/courses/:id/manage`, `trainer/performance|insights|payouts|communications`; admin `admin`, `admin/courses/review`, `admin/payments`, `admin/codes`, `admin/codes/create`, `admin/users`; errors `403`, `404`, `500`, `**`. Old `/codes` paths redirect into `/admin`. Guards: signed-in for learner screens; `TRAINER` for the studio; `BOSS`/`ADMIN_ASSISTANT` for admin; wrong role → `/403`, guest → `/login?returnUrl=…`. R2 screens that belong to later slices render `PlaceholderPage`, not dead links. The shared shell adds breadcrumbs, a collapsible studio/admin sidebar, and a toast host.

## 15. How to Run
```bash
# Backend (needs PostgreSQL on :5432, db sitp_demo)
./mvnw spring-boot:run   # current .env: STORAGE_ENABLED=true; start rclone first for uploads (boot works without it, uploads 502)

# Tests (H2 in-memory, no external deps)
./mvnw test

# Frontend (from sitp-web/)
npm install && npm start   # ng serve with proxy to :8080
```

**Optional object storage** (pictures + receipts). With `STORAGE_ENABLED=false` the app boots standalone: picture uploads answer 503 and receipts use `./receipts/`. If `STORAGE_ENABLED=true` but rclone is down, the app still boots with one warning; uploads answer **502** until rclone is back. To turn storage on, start `rclone serve s3` on `:9000` and set `STORAGE_ENABLED=true`:
```bash
./.tools/rclone/rclone.exe serve s3 .s3-data --addr :9000 --auth-key "$STORAGE_ACCESS_KEY,$STORAGE_SECRET_KEY"
```

**Env vars**: `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD`, `MAIL_HOST`, `MAIL_PORT`, `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD`, `MAIL_ENABLED`, `MAIL_FROM`, `RECEIPTS_DIR`, `STORAGE_ENABLED`, `STORAGE_ENDPOINT`, `STORAGE_REGION`, `STORAGE_ACCESS_KEY`, `STORAGE_SECRET_KEY`, `STORAGE_BUCKET`, `STORAGE_PUBLIC_BASE_URL`, `RECAPTCHA_VERIFY`, `RECAPTCHA_SITE_KEY`, `RECAPTCHA_SECRET_KEY`.

---

## Not covered — read on demand, only when the task requires it
This file is a **router**, not an encyclopedia. Don't re-read the whole tree upfront; read deep only when a command demands it:
- **Frontend components/services** → `sitp-web/src/app/`
- **Full requirements contract** → `SITP-Docs/requirements.md`
- **API specification** → `SITP-Docs/api-specification.md`
- **Revamp order + open decisions** → `SITP-Docs/revamp-plan.md`
- **Position + next slice** → `notes/general/ROADMAP.md`
- **Reconciliation + ledger** → `notes/general/VISION-SYNC.md`
- **Decisions register** → `notes/general/ARCHITECTURE.md`
- **UI design system** → `notes/ui-plan/`
- **DTO field-level details** → open the DTO in `auth/dto/`, `course/dto/`, `payment/dto/`, `media/dto/`
- **Test examples** → `src/test/java/...` (pattern in §13)
- **Not yet built**: R7–R8 (remaining public face, program features). R1–R5 are closed; R6 is built and proved with its walk pending; the R1–R4 commits + push landed 2026-11-22 on the developer's word, and the R5 + R6 tree awaits its commit word.
