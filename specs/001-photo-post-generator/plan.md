# Implementation Plan: Photo Post Generator

**Branch**: `001-photo-post-generator` | **Date**: 2026-04-15 | **Spec**: [spec.md](spec.md)
**Input**: Feature specification from `/specs/001-photo-post-generator/spec.md`

## Summary

Build a single-page Vaadin web application that lets users upload photos and automatically
generates a post for each one. Each post consists of the photo, an interactive OpenStreetMap
map pinpointing the GPS coordinates extracted from the photo's EXIF metadata, and an ironic
message selected at random from a pre-seeded database table of 100 joke templates with a
`{place}` placeholder substituted at post-creation time. The application persists posts in a
containerised PostgreSQL database accessed via Spring Data JPA. No authentication, session,
deletion, or observability is required — this is a demo application.

## Technical Context

**Language/Version**: Java 25
**Primary Dependencies**: Spring Boot 4.0, Vaadin (full-stack server-side UI), Spring Data JPA
(Hibernate ORM), Apache Commons Imaging (EXIF extraction)
**Storage**: PostgreSQL (containerised via Docker Compose); credentials supplied via `.env` file
**Testing**: JUnit 5, Spring Boot Test, Testcontainers (PostgreSQL)
**Target Platform**: Docker (local development) + Render (cloud auto-deploy via `render.yml`)
**Project Type**: Single-project Spring Boot web application
**Build Chain**: Maven
**Performance Goals**: Post generation (upload → full post displayed) within 5 seconds
**Constraints**: Demo application — no auth, no observability, no secrets management; 20 MB
photo file-size limit; single photo per upload action
**Scale/Scope**: Single-user demo; no scalability requirements

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Principle | Status | Evidence |
|-----------|--------|---------|
| I. Spec-First Development | ✅ PASS | Full spec + clarifications complete before this plan |
| II. Test-Driven Implementation | ✅ PASS | All tasks will have tests; JUnit 5 + Testcontainers confirmed |
| III. Incremental & Independent Delivery | ✅ PASS | 3 prioritised user stories, each independently testable |
| IV. Simplicity (YAGNI) | ✅ PASS | No abstractions beyond ORM; direct service calls; no extra layers |
| V. Observability & Traceability | ✅ PASS | Traceability via story labels; logging exempt per demo exception in constitution |
| Rule: Java 25 | ✅ PASS | Mandated in constitution; applied here |
| Rule: Spring Boot 4.0 | ✅ PASS | Mandated in constitution; applied here |
| Rule: Vaadin | ✅ PASS | Mandated in constitution; sole UI framework |
| Rule: PostgreSQL only | ✅ PASS | No other storage engine used |
| Rule: Tests mandatory | ✅ PASS | Every task will include at least one test |
| Rule: Prefer rewrite over abstraction | ✅ PASS | No generic abstractions; direct service implementations |
| Rule: Push requires human approval | ✅ PASS | Process constraint, not code |
| Rule: Co-authored commit messages | ✅ PASS | Process constraint, not code |

**Gate result: ALL PASS — proceed to Phase 0.**

*Post-Phase 1 re-check: no new violations introduced by design.*

## Project Structure

### Documentation (this feature)

```text
specs/001-photo-post-generator/
├── plan.md              # This file
├── research.md          # Phase 0 output
├── data-model.md        # Phase 1 output
├── quickstart.md        # Phase 1 output
├── contracts/           # Phase 1 output
│   └── service-contracts.md
└── tasks.md             # Phase 2 output (/speckit.tasks)
```

### Source Code (repository root)

```text
src/
├── main/
│   ├── java/com/postit/
│   │   ├── PostItApplication.java
│   │   ├── config/
│   │   │   └── DatabaseInitializer.java   # Seeds jokes table on first boot
│   │   ├── domain/
│   │   │   ├── Post.java                  # JPA entity: posts table
│   │   │   └── JokeTemplate.java          # JPA entity: jokes table
│   │   ├── repository/
│   │   │   ├── PostRepository.java        # Spring Data JPA repository
│   │   │   └── JokeTemplateRepository.java
│   │   ├── service/
│   │   │   ├── PostService.java           # Orchestrates upload flow
│   │   │   ├── ExifService.java           # Extracts GPS from photo bytes
│   │   │   └── GeocodingService.java      # Nominatim reverse-geocoding
│   │   └── ui/
│   │       ├── MainView.java              # Single Vaadin page (@Route(""))
│   │       └── PostCard.java             # Vaadin component for one post
│   └── resources/
│       ├── application.properties         # Reads from .env
│       └── jokes.sql                      # 100 pre-seeded joke templates
├── test/
│   └── java/com/postit/
│       ├── repository/
│       │   ├── PostRepositoryTest.java
│       │   └── JokeTemplateRepositoryTest.java
│       ├── service/
│       │   ├── PostServiceTest.java
│       │   ├── ExifServiceTest.java
│       │   └── GeocodingServiceTest.java
│       └── ui/
│           └── MainViewTest.java
docker-compose.yml                         # PostgreSQL container
.env                                       # DB credentials (hardcoded)
render.yml                                 # Render.com auto-deploy config
pom.xml                                    # Maven build
```

**Structure Decision**: Single-project Spring Boot layout. Vaadin handles both server and UI
in one process — no separate frontend project. Maven is the build chain as mandated in the
plan notes.

## Implementation Notes

The following constraints and decisions are sourced directly from the plan notes provided
and take precedence over earlier assumptions:

### Application Behaviour

- **Startup initialisation**: On startup, the application checks whether the database is
  already initialised. If not, it creates an empty `posts` table and a `jokes` table
  pre-seeded with 100 ironic phrase templates. If already initialised, it loads posts
  normally.
- **Database credentials**: Hardcoded in the `.env` file. Credentials are also requested
  as input during project creation (e.g., prompted via the startup script or documented
  in quickstart.md so the developer fills them in before first run).
- **No session / no authentication**: The application is fully public with no login.

### Data Model

- **`jokes` table**: 100 rows, each containing one ironic phrase template with a `{place}`
  placeholder. Read-only after seeding.
- **`posts` table**: Four columns — `photo` (binary image data), `location` (resolved place
  name string), `joke` (the rendered ironic phrase with `{place}` already substituted),
  `created_at` (timestamp). No foreign keys. Photo duplicates across posts are allowed.

### Layout & UX

- **Page layout**: Header (app name "post-it" centred) → scrollable body (posts feed) →
  footer. The body allows vertical scrolling when posts exceed available space. Posts are
  loaded from the database until they fill the available body space.
- **Empty state**: When the `posts` table is empty, the page shows the header, an empty
  body, the footer, and the upload button.
- **Post card layout**: Each post occupies the full body width and is divided horizontally
  into three sections: photo | map | ironic phrase.
- **No GPS metadata**: When a photo has no GPS EXIF tags, the map section is omitted
  entirely from the post card. A friendly notice is shown in its place.
- **Spinner**: A spinner appears on the post card placeholder for the **entire upload
  duration** (from file selection until the complete post is saved and returned by the
  server). The upload button remains active throughout.
- **Footer content**: Displays the phrase **"I tre i tre"** followed by the current date
  and time.
- **No search**: No search or filter functionality on the page.
- **No deletion**: Posts cannot be deleted via the UI.

### Infrastructure

- **Build**: Maven-based. Standard Spring Boot Maven project structure.
- **Containerisation**: Spring webapp runs in Docker. PostgreSQL runs in a separate Docker
  container. `docker-compose.yml` coordinates both services.
- **Render deployment**: A `render.yml` file at the project root enables auto-deploy on the
  Render platform.

## Complexity Tracking

> No constitution violations — section intentionally empty.
