# Research: Photo Post Generator

**Branch**: `001-photo-post-generator` | **Date**: 2026-04-15

## Decision Log

---

### 1. EXIF GPS Extraction Library

**Decision**: Apache Commons Imaging (Sanselan)

**Rationale**: Apache Commons Imaging provides a pure-Java EXIF parser that reads GPS
metadata from JPEG files without native dependencies. It integrates cleanly into a Spring
Boot Maven project and supports the standard EXIF GPS IFD tags (GPSLatitude,
GPSLongitude, GPSLatitudeRef, GPSLongitudeRef). It is actively maintained and available
on Maven Central.

**Alternatives considered**:
- `metadata-extractor` (Drew Noakes) — also excellent, marginally more popular; either
  works; Commons Imaging chosen for Apache licensing consistency.
- Manual byte parsing — rejected; error-prone and unnecessary when a library exists.

---

### 2. Reverse-Geocoding

**Decision**: OpenStreetMap Nominatim public API

**Rationale**: Free, no API key, no billing, covers worldwide locations. Adequate for a
demo application. HTTP GET to
`https://nominatim.openstreetmap.org/reverse?lat={lat}&lon={lon}&format=json` returns a
JSON object with `display_name` and `address` fields. The `address.city` or
`address.town` or `address.village` field is used as the place name for the joke
template substitution. Falls back to `display_name` if no city-level field is available.

**Alternatives considered**:
- Google Maps Geocoding API — rejected; requires API key and billing.
- Local offline database (GeoNames) — rejected; large data footprint, unnecessary for demo.

**Failure handling**: If Nominatim is unreachable or returns an error, the place name
falls back to `"this mysterious location"` and the map still renders at the raw
coordinates.

---

### 3. Map Rendering

**Decision**: Leaflet.js via Vaadin's `@JavaScript` integration or a Vaadin-Leaflet
add-on (e.g., `vaadin-map` / `vcf-leaflet`)

**Rationale**: Leaflet.js is the standard open-source map library. It renders
OpenStreetMap tiles with a marker at the GPS coordinates. Since the app uses Vaadin, the
map is embedded as a Vaadin component that wraps a Leaflet div. No API key required for
OSM tiles.

**Implementation note**: If a community Vaadin-Leaflet component is available for Vaadin
24/25, prefer it over a raw JS integration to stay consistent with the Vaadin model.
Otherwise, inject Leaflet via `@JavaScript` annotations on the Vaadin view.

**Alternatives considered**:
- Google Maps Embed — rejected; requires API key.
- Static map image — rejected; spec requires an interactive map.

---

### 4. Photo Storage Strategy

**Decision**: Store photo binary data directly in the `posts` table as a `bytea` column
in PostgreSQL.

**Rationale**: This is a demo application with no scale requirements. Storing the photo
in the database keeps the deployment self-contained (no S3 bucket, no file system
volume). The `bytea` column holds the raw JPEG bytes. Vaadin's `StreamResource` is used
to serve the image back to the browser.

**Alternatives considered**:
- File system storage with DB path reference — rejected; complicates Docker volume setup.
- S3/object storage — rejected; overkill for a demo.

---

### 5. Database Initialisation Strategy

**Decision**: Spring Boot `ApplicationRunner` + `@Transactional` seeder in
`DatabaseInitializer.java`

**Rationale**: On startup, `DatabaseInitializer` checks if the `jokes` table already
contains rows. If not, it inserts the 100 pre-generated joke templates (loaded from
`src/main/resources/jokes.sql` or embedded as a Java constant list). If rows exist, it
skips seeding. The `posts` table is created automatically by Hibernate via
`spring.jpa.hibernate.ddl-auto=update`.

**Alternatives considered**:
- Flyway / Liquibase migrations — considered but rejected; overkill for a demo with a
  single schema version.
- `schema.sql` / `data.sql` Spring Boot auto-init — rejected; harder to implement the
  "skip if already seeded" guard without extra logic.

---

### 6. Render.com Deployment

**Decision**: `render.yml` with a Web Service definition pointing to the Docker image
built from the project's `Dockerfile`.

**Rationale**: Render supports Docker-based deployments via a `render.yml` blueprint
file. The file defines the web service (Spring Boot app) and a PostgreSQL add-on. On
each push to the main branch, Render rebuilds and redeploys automatically.

**render.yml key fields**:
```yaml
services:
  - type: web
    name: post-it
    env: docker
    dockerfilePath: ./Dockerfile
    envVars:
      - key: SPRING_DATASOURCE_URL
        fromDatabase:
          name: post-it-db
          property: connectionString
databases:
  - name: post-it-db
    databaseName: postit
    user: postit
```

---

### 7. Spinner / Upload UX

**Decision**: The upload button triggers an async server call. While processing, a
`ProgressBar` (indeterminate) or a spinner overlay is shown on the post card placeholder
that is immediately added to the feed. The placeholder is replaced with the full post
card once the server returns the completed `Post` entity.

**Rationale**: Vaadin's push mechanism (`@Push`) allows the server to update the UI
asynchronously without polling. The `Upload` component's `SucceededListener` triggers
the server-side processing; a `UI.access()` call updates the view when done.

---

### 8. Vaadin Version

**Decision**: Vaadin 24 (LTS) with Spring Boot 4.0 compatibility layer.

**Rationale**: Vaadin 24 is the current LTS version with confirmed Spring Boot 3.x/4.x
compatibility. It uses Jakarta EE 10 APIs, aligning with Spring Boot 4.0. The Vaadin
Spring integration (`vaadin-spring-boot-starter`) handles auto-configuration.

---

### 9. Testing Stack

**Decision**: JUnit 5 + Spring Boot Test + Testcontainers (PostgreSQL)

**Rationale**:
- JUnit 5 is the standard for Java 25 / Spring Boot 4.0.
- `@SpringBootTest` integration tests use Testcontainers to spin up a real PostgreSQL
  container, ensuring repository and service tests run against actual SQL.
- Vaadin views tested with `vaadin-testbench` or basic Spring MVC test where applicable.
