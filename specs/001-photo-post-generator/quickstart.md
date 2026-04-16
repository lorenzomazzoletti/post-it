# Quickstart: Photo Post Generator

**Branch**: `001-photo-post-generator` | **Date**: 2026-04-15

## Prerequisites

- Java 25 JDK installed and on `PATH`
- Maven 3.9+ installed
- Docker + Docker Compose installed
- Git

---

## 1. Clone the repository

```bash
git clone <repository-url>
cd post-it
```

---

## 2. Configure database credentials

Copy the example env file and fill in your credentials:

```bash
cp .env.example .env
```

Edit `.env` and set:

```env
POSTGRES_HOST=localhost
POSTGRES_PORT=5432
POSTGRES_DB=postit
POSTGRES_USER=postit
POSTGRES_PASSWORD=changeme
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/postit
SPRING_DATASOURCE_USERNAME=postit
SPRING_DATASOURCE_PASSWORD=changeme
```

> **Note**: These credentials are used by both `docker-compose.yml` (to configure the
> PostgreSQL container) and `application.properties` (to connect the Spring app to the
> database). Keep them in sync.

---

## 3. Start the PostgreSQL container

```bash
docker compose up -d db
```

Verify it is running:

```bash
docker compose ps
```

The database will be available at `localhost:5432`. On first application start, the
`posts` table (empty) and the `jokes` table (100 pre-seeded templates) will be created
automatically.

---

## 4. Build the application

```bash
mvn clean package -DskipTests
```

---

## 5. Run the application

```bash
mvn spring-boot:run
```

Or run the packaged JAR:

```bash
java -jar target/post-it-*.jar
```

Open your browser at **http://localhost:8080**.

---

## 6. Use the application

1. Click the **upload button** (bottom-right corner of the body).
2. Select a JPEG photo. If the photo has GPS EXIF metadata, the post will include a map.
3. A loading spinner appears on the post card while processing.
4. The completed post (photo + map + ironic message) appears at the top of the feed.
5. Repeat for additional photos.

---

## 7. Run the tests

```bash
mvn test
```

Tests use Testcontainers to spin up a real PostgreSQL container. Docker must be running.

---

## 8. Full Docker deployment (app + database)

```bash
docker compose up --build
```

This builds the Spring Boot Docker image and starts both the app and the database
container. The app is available at **http://localhost:8080**.

---

## 9. Deploy to Render

The `render.yml` file at the project root configures auto-deploy on
[Render](https://render.com).

1. Push the repository to GitHub.
2. Go to [dashboard.render.com](https://dashboard.render.com) → **New** → **Blueprint**.
3. Connect the repository. Render reads `render.yml` and provisions:
   - A **Web Service** running the Docker image.
   - A **PostgreSQL** database add-on (`post-it-db`).
4. Environment variables are injected automatically from the Render blueprint.
5. Every push to the default branch triggers a new deploy.

---

## Project Structure Reference

```text
src/main/java/com/postit/
├── PostItApplication.java          # Spring Boot entry point
├── config/DatabaseInitializer.java # Seeds jokes table on first boot
├── domain/Post.java                # posts table entity
├── domain/JokeTemplate.java        # jokes table entity
├── repository/PostRepository.java
├── repository/JokeTemplateRepository.java
├── service/PostService.java        # Orchestrates upload flow
├── service/ExifService.java        # EXIF GPS extraction
├── service/GeocodingService.java   # Nominatim reverse-geocoding
└── ui/MainView.java                # Single Vaadin page
```

---

## Troubleshooting

| Problem | Solution |
|---------|----------|
| `Connection refused` on startup | Ensure `docker compose up -d db` completed successfully |
| No map appears on post | Photo has no GPS EXIF metadata — this is expected behaviour |
| Spinner never resolves | Check network access to `nominatim.openstreetmap.org` |
| `jokes` table empty after start | Check `DatabaseInitializer` logs; restart the app once |
| Port 8080 already in use | Change `server.port` in `application.properties` |
