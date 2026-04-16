# Tasks: Photo Post Generator

**Input**: Design documents from `/specs/001-photo-post-generator/`
**Prerequisites**: plan.md ✅ | spec.md ✅ | research.md ✅ | data-model.md ✅ | contracts/ ✅

**Tests**: Tests are **MANDATORY** for every task — per the project constitution (Rules to Follow §
Testing Mandate). Every implementation task MUST have at least one automated test. Tasks
without tests MUST NOT be marked complete.

**Organization**: Tasks are grouped by user story to enable independent implementation and
testing of each story.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel (different files, no dependencies on incomplete tasks)
- **[Story]**: Which user story this task belongs to (e.g., US1, US2, US3)
- Include exact file paths in all descriptions

## Path Conventions

All source paths are relative to the repository root:

- **Production code**: `src/main/java/com/postit/`
- **Resources**: `src/main/resources/`
- **Tests**: `src/test/java/com/postit/`

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Project initialization — creates the Maven skeleton, Docker infrastructure,
deployment config, and Spring Boot bootstrap. All tasks here must pass before any Phase 2
work begins. Validation for each config file is satisfied by the Spring context loading
successfully in Phase 2 tests.

- [x] T001 Create `pom.xml` at project root: Spring Boot 4.0 parent, Java 25, dependencies — `spring-boot-starter-web`, `vaadin-spring-boot-starter` (Vaadin 24), `spring-boot-starter-data-jpa`, `postgresql`, `commons-imaging`, `spring-boot-starter-test`, `testcontainers` (postgresql), Maven wrapper; verify with `./mvnw dependency:resolve`
- [x] T002 [P] Create `docker-compose.yml` at project root: defines `db` service (postgres:16-alpine), port 5432, env vars for user/password/db read from `.env`; verify with `docker compose config`
- [x] T003 [P] Create `.env` at project root with hardcoded credentials: `POSTGRES_USER=postit`, `POSTGRES_PASSWORD=postit`, `POSTGRES_DB=postit`, `SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/postit`, `SPRING_DATASOURCE_USERNAME=postit`, `SPRING_DATASOURCE_PASSWORD=postit`; document in `quickstart.md` that developer must fill this before first run
- [x] T004 [P] Create `Dockerfile` at project root: multi-stage build — Maven build stage (eclipse-temurin:25-jdk) then runtime stage (eclipse-temurin:25-jre-alpine), EXPOSE 8080, ENTRYPOINT for the fat JAR
- [x] T005 [P] Create `render.yml` at project root: Web Service (type: web, env: docker, dockerfilePath: ./Dockerfile) referencing a `post-it-db` PostgreSQL add-on; set `SPRING_DATASOURCE_URL` from database connectionString env var
- [x] T006 Create `src/main/java/com/postit/PostItApplication.java`: standard Spring Boot `@SpringBootApplication` main class; create `src/main/resources/application.properties` reading all datasource properties from environment variables (mapped from `.env`); set `spring.jpa.hibernate.ddl-auto=update` and `spring.jpa.open-in-factory=false`; verify Spring context loads with `@SpringBootTest` smoke test in `src/test/java/com/postit/PostItApplicationTest.java`

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: JPA entities, repositories, seed data, and database initializer that ALL user
stories depend on. No user-story work may begin until this phase is complete.

**⚠️ CRITICAL**: All tests in this phase use Testcontainers (real PostgreSQL container).
Write each test FIRST and confirm it FAILS before implementing.

- [x] T007 Implement `Post` JPA entity in `src/main/java/com/postit/domain/Post.java`: fields `id` (BIGSERIAL PK), `photo` (byte[] @Lob NOT NULL), `location` (String 255 nullable), `latitude` (Double nullable), `longitude` (Double nullable), `joke` (String 500 NOT NULL), `createdAt` (LocalDateTime NOT NULL); no-arg constructor + all-arg constructor + getters/setters
- [x] T008 [P] Implement `JokeTemplate` JPA entity in `src/main/java/com/postit/domain/JokeTemplate.java`: fields `id` (BIGSERIAL PK), `template` (String 500 NOT NULL UNIQUE); no-arg constructor + all-arg constructor + getters/setters
- [x] T009 [P] Implement `PostRepository` in `src/main/java/com/postit/repository/PostRepository.java`: extends `JpaRepository<Post, Long>`, adds `List<Post> findAllByOrderByCreatedAtDesc()`
- [x] T010 [P] Implement `JokeTemplateRepository` in `src/main/java/com/postit/repository/JokeTemplateRepository.java`: extends `JpaRepository<JokeTemplate, Long>`, adds `@Query(value = "SELECT * FROM jokes ORDER BY RANDOM() LIMIT 1", nativeQuery = true) JokeTemplate findRandom()` and inherits `count()`
- [x] T011 Create `src/main/resources/jokes.sql` containing all 100 ironic phrase templates from `data-model.md` (INSERT INTO jokes statements with `{place}` placeholder); this file is loaded by `DatabaseInitializer` at runtime
- [x] T012 Implement `DatabaseInitializer` in `src/main/java/com/postit/config/DatabaseInitializer.java`: implements `ApplicationRunner`; on run, if `jokeTemplateRepository.count() == 0` reads `jokes.sql` from classpath and executes each INSERT; otherwise does nothing (idempotent)
- [x] T013 [P] Write `PostRepositoryTest` in `src/test/java/com/postit/repository/PostRepositoryTest.java` (Testcontainers): assert `save` persists a Post; assert `findAllByOrderByCreatedAtDesc` returns posts newest-first; assert `photo` bytes round-trip correctly — **write first, run, confirm RED**
- [x] T014 [P] Write `JokeTemplateRepositoryTest` in `src/test/java/com/postit/repository/JokeTemplateRepositoryTest.java` (Testcontainers): assert `findRandom` returns a non-null JokeTemplate when rows exist; assert `count()` reflects inserted rows — **write first, run, confirm RED**
- [x] T015 [P] Write `DatabaseInitializerTest` in `src/test/java/com/postit/config/DatabaseInitializerTest.java` (Testcontainers): assert 100 rows after first `initializeIfNeeded()` call; assert count remains 100 after a second call (idempotent); assert `posts` table untouched — **write first, run, confirm RED**

**Checkpoint**: All Phase 2 tests GREEN → Foundation ready, user stories can begin

---

## Phase 3: User Story 1 — Upload Photo and View Generated Post (Priority: P1) 🎯 MVP

**Goal**: A user uploads a JPEG with GPS metadata and sees a fully formed post (photo + interactive
Leaflet map + ironic message) on the page within 5 seconds. The upload button stays active
during processing.

**Independent Test**: Upload `test-photo-with-gps.jpg` (GPS: 41.9028°N, 12.4964°E — Rome) →
a PostCard appears with loading spinner, then transitions to photo + Leaflet map centred on
Rome + an ironic message containing a place name. No other feature needs to be present.

### Tests for User Story 1 ✅ REQUIRED (write first — confirm RED before implementing)

- [x] T016 [P] [US1] Write `ExifServiceTest` in `src/test/java/com/postit/service/ExifServiceTest.java`: assert `extractGpsCoordinates` returns correct lat/lon for a JPEG fixture with known GPS EXIF tags; assert returns `Optional.empty()` for a JPEG fixture with no GPS tags; assert returns `Optional.empty()` (not throw) for a PNG with no EXIF — **confirm RED**
- [x] T017 [P] [US1] Write `GeocodingServiceTest` in `src/test/java/com/postit/service/GeocodingServiceTest.java`: mock HTTP client; assert `resolvePlaceName` returns city name from a valid Nominatim JSON response; assert returns `"this mysterious location"` on HTTP 500; assert returns `"this mysterious location"` on connection timeout — **confirm RED**
- [x] T018 [US1] Write `PostServiceTest` in `src/test/java/com/postit/service/PostServiceTest.java` (Testcontainers + mocked GeocodingService): assert `createPost` persists exactly one Post; assert `joke` field is non-null and non-empty; assert `location` is non-null when GPS is present; assert returned Post has same photo bytes (after resize) as input (approx — assert not empty); assert `getAllPostsDescending` returns empty list when no posts — **confirm RED**

### Implementation for User Story 1

- [x] T019 [P] [US1] Implement `ExifService` interface in `src/main/java/com/postit/service/ExifService.java` and `ExifServiceImpl` in `src/main/java/com/postit/service/ExifServiceImpl.java` using Apache Commons Imaging: parse GPSLatitude/GPSLongitude/GPSLatitudeRef/GPSLongitudeRef EXIF tags; convert DMS to decimal degrees; return `Optional.empty()` on any error
- [x] T020 [P] [US1] Implement `GeocodingService` interface in `src/main/java/com/postit/service/GeocodingService.java` and `GeocodingServiceImpl` in `src/main/java/com/postit/service/GeocodingServiceImpl.java`: HTTP GET to `https://nominatim.openstreetmap.org/reverse?lat={lat}&lon={lon}&format=json` with `User-Agent: post-it-demo/1.0`; resolve place name by priority (city → town → village → county → display_name → fallback); catch all exceptions and return `"this mysterious location"`
- [x] T021 [US1] Implement `PostService` interface in `src/main/java/com/postit/service/PostService.java` and `PostServiceImpl` in `src/main/java/com/postit/service/PostServiceImpl.java`: full orchestration per contract (EXIF → geocoding → random joke → substitute `{place}` → resize image using `javax.imageio` (scale to max 1200px wide, JPEG quality 0.8) → persist Post → return); inject `ExifService`, `GeocodingService`, `JokeTemplateRepository`, `PostRepository`
- [x] T022 [US1] Implement `MainView` in `src/main/java/com/postit/ui/MainView.java`: `@Route("")`, `@Push`; VerticalLayout root (full height); header (`H1("post-it")` centred); body (`VerticalLayout` with `overflow-y: auto`, flex-grow 1) for posts feed; footer (`Div("I tre i tre ")` + live clock `Span` updated via `UI.access()` scheduler every second using `ScheduledExecutorService`); `Upload` button component fixed bottom-right inside body (absolute CSS position); on upload success call `postService.createPost(bytes)` async, show spinner placeholder immediately, replace with PostCard on completion
- [x] T023 [US1] Implement `PostCard` in `src/main/java/com/postit/ui/PostCard.java`: Vaadin `Div` full-width, 3-column `HorizontalLayout` (photo | map | joke); **loading state**: indeterminate `ProgressBar` spanning all columns; **loaded state** (with GPS): left column = `Image` from `StreamResource`; centre column = Leaflet map via `@JavaScript` injection or Vaadin LitElement wrapper at `[latitude, longitude]`; right column = `Span` with rendered joke text
- [x] T024 [US1] Write `MainViewTest` in `src/test/java/com/postit/ui/MainViewTest.java` (Spring Boot Test + mocked PostService): assert header contains "post-it"; assert upload button is present; assert body is empty when `getAllPostsDescending` returns `[]`; assert footer contains "I tre i tre"

**Checkpoint**: Phase 3 complete → User Story 1 fully functional and independently testable as a demo

---

## Phase 4: User Story 2 — Multiple Photos Produce Multiple Posts (Priority: P2)

**Goal**: Uploading N photos produces N independent post cards. All posts are displayed in
reverse-chronological order (newest first). Body scrolls vertically when posts overflow.

**Independent Test**: Seed the DB with 3 Post rows with distinct `createdAt` values → open the
page → 3 PostCards visible in newest-first order; body container has `overflow-y: auto`.

### Tests for User Story 2 ✅ REQUIRED (write first — confirm RED before implementing)

- [x] T025 [P] [US2] Extend `PostRepositoryTest` with multi-post ordering test: insert 3 Posts with `createdAt` spaced 1 second apart; assert `findAllByOrderByCreatedAtDesc` returns them newest-first — **confirm RED before implementing T026**
- [x] T026 [US2] Write multi-post feed test in `MainViewTest`: mock `getAllPostsDescending` returning 3 Posts; assert 3 PostCard components are rendered in the body; assert order matches newest-first — **confirm RED**

### Implementation for User Story 2

- [x] T027 [US2] Update `MainView.java` (`src/main/java/com/postit/ui/MainView.java`) to call `postService.getAllPostsDescending()` during `@PostConstruct` init and add a `PostCard` (in loaded state) for each returned Post to the body feed
- [x] T028 [US2] Confirm body layout in `MainView.java` has CSS `overflow-y: auto` (or `scroll`) on the posts container so the page scrolls vertically when posts exceed visible height; add a `@SpringBootTest` integration test asserting body container CSS class / style attribute contains overflow rule

**Checkpoint**: Phase 4 complete → User Stories 1 + 2 both functional; feed accumulates correctly

---

## Phase 5: User Story 3 — Upload Photo Without GPS Metadata (Priority: P3)

**Goal**: A photo with no GPS EXIF tags still produces a valid post. The map section is replaced
by a user-friendly "Location unavailable" notice. No crash, no broken layout.

**Independent Test**: Upload a JPEG with no GPS tags → PostCard renders with photo visible,
centre column shows "📍 Location unavailable", right column shows ironic message using
`"this mysterious location"` as the place name.

### Tests for User Story 3 ✅ REQUIRED (write first — confirm RED before implementing)

- [x] T029 [P] [US3] Extend `ExifServiceTest` with no-GPS fixture test: upload a stripped JPEG (no EXIF) → assert `extractGpsCoordinates` returns `Optional.empty()` without throwing — **confirm RED**
- [x] T030 [US3] Write `PostCardTest` in `src/test/java/com/postit/ui/PostCardTest.java`: construct a `PostCard` with a `Post` where `latitude`, `longitude`, and `location` are null; assert the "Location unavailable" notice is rendered; assert no map element is present; assert joke text is rendered — **confirm RED**

### Implementation for User Story 3

- [x] T031 [P] [US3] Update `PostCard.java` (`src/main/java/com/postit/ui/PostCard.java`) loaded state: check `post.getLatitude() == null`; if true, replace centre column map div with a `Span("📍 Location unavailable")` styled with muted text; if false, render Leaflet map as normal
- [x] T032 [US3] Confirm `PostServiceImpl.java` (`src/main/java/com/postit/service/PostServiceImpl.java`) no-GPS path: when `ExifService` returns `Optional.empty()`, set `location`, `latitude`, `longitude` to null on the Post; still select a random joke and substitute `{place}` with `"this mysterious location"`; add a dedicated test case in `PostServiceTest` for the no-GPS code path — **confirm RED then implement if not already covered in T018**

**Checkpoint**: All 3 user stories independently functional

---

## Phase 6: Polish & Cross-Cutting Concerns

**Purpose**: File-type rejection, end-to-end integration test, and deployment validation.

- [x] T033 Add non-photo file type rejection in `MainView.java` (`src/main/java/com/postit/ui/MainView.java`): configure Vaadin `Upload` component to accept only `image/jpeg,image/png,image/heic`; in the `FailedListener` / upload rejection callback display a Vaadin `Notification` ("Only photo files are accepted") and discard the upload without calling PostService
- [x] T034 [P] Write non-photo rejection test in `MainViewTest` (`src/test/java/com/postit/ui/MainViewTest.java`): simulate uploading a `.pdf` file; assert PostService is NOT called; assert a rejection notification is shown
- [x] T035 [P] Write full end-to-end integration test in `src/test/java/com/postit/PostIntegrationTest.java` (Testcontainers + real Spring context): POST a JPEG with GPS bytes → assert one Post row in DB with non-null `joke`, non-null `location`, non-empty `photo`; assert `getAllPostsDescending` returns the new post as first element
- [x] T036 Validate deployment config: run `docker compose config` to assert `docker-compose.yml` parses cleanly; run `./mvnw package -DskipTests` to assert fat JAR builds; assert `render.yml` is valid YAML with `type: web` and `type: pgsql` service entries; document any issues in `quickstart.md`

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: No dependencies — start immediately
- **Foundational (Phase 2)**: Depends on Phase 1 completion — **BLOCKS all user stories**
- **User Story phases (3, 4, 5)**: Depend on Phase 2 completion; can proceed in P1→P2→P3 order or in parallel if team-staffed
- **Polish (Phase 6)**: Depends on all desired user stories being complete

### User Story Dependencies

- **US1 (P1)**: Requires Phase 2; no dependency on US2/US3
- **US2 (P2)**: Requires Phase 2 + US1 PostCard/MainView scaffolding from T022–T024
- **US3 (P3)**: Requires Phase 2 + US1 PostCard (T023); extends ExifService already written in T019

### Within Each User Story

1. Write tests FIRST — confirm RED
2. Implement until tests go GREEN
3. Entities / service interfaces before service implementations
4. Services before UI components
5. Story complete before moving to next priority

### Parallel Opportunities

| Group | Parallel Tasks |
|-------|---------------|
| Phase 1 setup | T002, T003, T004, T005 (after T001) |
| Phase 2 entities/repos | T008, T009, T010 (after T007) |
| Phase 2 tests | T013, T014, T015 (after T012) |
| US1 test authoring | T016, T017 (after T015) |
| US1 service impls | T019, T020 (after T018) |
| US2 | T025 (extension of T013); T027, T028 independently |
| US3 | T029, T030 (after T024) |
| Polish | T034, T035 in parallel |

---

## Parallel Example: User Story 1

```bash
# Write all US1 tests in parallel first:
Task T016: ExifServiceTest.java
Task T017: GeocodingServiceTest.java
# Then T018: PostServiceTest.java (depends on T016/T017 test fixtures)

# Once tests are RED, implement services in parallel:
Task T019: ExifServiceImpl.java
Task T020: GeocodingServiceImpl.java
# Then T021: PostServiceImpl.java (depends on both)

# Then UI:
Task T022: MainView.java
Task T023: PostCard.java  (parallel with T022 — different files)
```

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Complete Phase 1: Setup
2. Complete Phase 2: Foundational (CRITICAL — blocks all stories)
3. Complete Phase 3: User Story 1
4. **STOP and VALIDATE**: Upload a photo → verify complete post appears within 5 s
5. Demo-ready at this checkpoint

### Incremental Delivery

1. Setup + Foundational → foundation ready
2. User Story 1 → test + demo (MVP!)
3. User Story 2 → test + demo (feed accumulation)
4. User Story 3 → test + demo (graceful GPS-less handling)
5. Polish → deployment-ready

### Parallel Team Strategy

With two developers:

1. Complete Phase 1 + 2 together
2. Dev A: US1 (ExifService + GeocodingService + PostService + MainView + PostCard)
3. Dev B: Writes tests for US2 and US3 while Dev A builds US1
4. Once US1 merges: Dev A US2, Dev B US3 simultaneously

---

## Notes

- `[P]` = different files, no unmet dependencies — safe to run in parallel
- `[USn]` maps each task to a specific user story for traceability
- All tests use Testcontainers — Docker must be running locally
- Commits must include `Co-authored-by: Copilot <223556219+Copilot@users.noreply.github.com>` trailer
- Every push requires human approval before merge (constitution rule)
- Prefer direct implementation over new abstractions (constitution rule: rewrite over abstraction)
- Total tasks: 36 | US1: 9 | US2: 4 | US3: 4 | Foundational: 10 | Setup: 6 | Polish: 4
