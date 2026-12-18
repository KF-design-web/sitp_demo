# SITP

SITP is a corporate e-learning platform built for a company in Cameroon. It connects
trainers with two audiences: interns, who receive free access to the catalogue for a
fixed period, and outside learners, who purchase individual courses and keep lifetime
access to them.

The repository contains a full-stack application: a Spring Boot API and an Angular
single-page frontend.

## Features

**Public website**

- Landing page with live platform statistics and featured trainers
- Course catalogue with category and audience filters
- Course detail pages with chapter lists and public trainer profiles
- Certificate verification page

**Learners**

- Registration with email verification, login and password reset
- Payment proofs with receipt upload and an approval queue
- Course access codes (single-use and time-boxed intern codes)
- Classroom with embedded video (YouTube, Vimeo or a direct link), private notes and resume
- Chapter quizzes, coding exercises, a final exam, grades, results and notifications
- Course ratings and downloadable certificates

**Trainers**

- Studio for creating courses and episodes and submitting them for approval
- Authoring tools for quizzes, coding exercises and exams
- Performance console with revenue share and payout views

**Staff (Boss and assistant)**

- Command centre dashboard: revenue, people, catalogue and activity metrics
- Course approval and payment review queues
- User directory, activity log, categories, codes and certificate management

The interface is available in English and French with XAF price formatting.

## Tech stack

| Layer | Technology |
| --- | --- |
| API | Java 17, Spring Boot 4.1 (Maven) |
| Persistence | Spring Data JPA with PostgreSQL (H2 for tests) |
| Security | Spring Security, cookie sessions, Google reCAPTCHA v2 |
| Storage | S3-compatible object storage (AWS SDK v2) |
| API docs | springdoc-openapi (Swagger UI) |
| Frontend | Angular 21, Tailwind CSS 4 |
| Email | SMTP sender in production, console sender in development |

The API is organised package by feature: every feature owns its model, repository,
service, controller and DTO code. Services are defined as interfaces with their Spring
implementations in `service/impl`. Spring profiles select the runtime behaviour:
`dev` (default, schema updates and SQL logging), `prod` (validated schema, API docs
disabled) and `test` (H2 in memory, external verification disabled).

## Project structure

    sitp_demo/
    |-- pom.xml                    Maven build for the API
    |-- src/main/java/...          Spring Boot application, package by feature
    |-- src/main/resources/        application.yaml and profile configuration
    |-- src/test/java/...          Integration and service tests (H2)
    `-- sitp-web/                  Angular application
        |-- src/app/               routes, features and shared components
        |-- public/                static assets
        `-- proxy.conf.json        dev proxy: /api to http://localhost:8080

## Getting started

### Prerequisites

- JDK 17 or newer (the Maven wrapper is included)
- PostgreSQL
- Node.js with npm

### 1. Database

Create a PostgreSQL database named `sitp_demo`. The default connection is
`localhost:5432` with user `postgres` and password `password`; override it with
`DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME` and `DB_PASSWORD`.

### 2. API

    ./mvnw spring-boot:run

On Windows PowerShell use `.\mvnw spring-boot:run`. The API listens on
`http://localhost:8080`.

### 3. Frontend

    cd sitp-web
    npm install
    npm start

The development server runs on `http://localhost:4200` and proxies `/api` requests
to the API.

### Local configuration

Settings are read from environment variables; a local `.env` file (not committed)
is also picked up. The defaults suit development, with one exception:

- `RECAPTCHA_VERIFY=false` is required locally. Verification is enabled by default
  and the application refuses to start without Google reCAPTCHA keys.

Everything else runs out of the box: mail falls back to the console sender
(`MAIL_ENABLED=false`), storage writes to local disk (`STORAGE_ENABLED=false`), and
`PRESENTATION_SEED=true` seeds demo courses and accounts on startup (disabled by
default). `SPRING_PROFILES_ACTIVE` selects `dev`, `prod` or `test`.

### Tests

    ./mvnw test

    cd sitp-web
    npm test

### API documentation

With the default `dev` profile the API documentation is served at
`http://localhost:8080/swagger-ui.html`. The `prod` profile disables it.
