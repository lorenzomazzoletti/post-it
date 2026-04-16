# Service Contracts: Photo Post Generator

**Branch**: `001-photo-post-generator` | **Date**: 2026-04-15

This application is a full-stack Vaadin web app with no external REST API. Contracts are
defined at the internal service boundaries that must be implemented and tested
independently.

---

## ExifService

Extracts GPS coordinates from raw image bytes.

```java
public interface ExifService {

    /**
     * Attempts to extract GPS coordinates from the given image bytes.
     *
     * @param imageBytes raw bytes of the uploaded image (JPEG, PNG, HEIC)
     * @return Optional containing [latitude, longitude] if GPS EXIF data is present;
     *         empty Optional if no GPS metadata exists or parsing fails
     */
    Optional<double[]> extractGpsCoordinates(byte[] imageBytes);
}
```

**Contract rules**:
- MUST return `Optional.empty()` (not throw) when no GPS tags are found.
- MUST return `Optional.empty()` (not throw) when the image format does not support EXIF.
- Latitude is index `[0]`, longitude is index `[1]` in the returned array.
- Latitude range: -90.0 to +90.0. Longitude range: -180.0 to +180.0.

---

## GeocodingService

Converts GPS coordinates into a human-readable place name.

```java
public interface GeocodingService {

    /**
     * Reverse-geocodes the given coordinates to a place name using Nominatim.
     *
     * @param latitude  decimal degrees latitude
     * @param longitude decimal degrees longitude
     * @return human-readable place name (city, town, village, or display_name);
     *         returns "this mysterious location" if Nominatim is unreachable or
     *         returns no usable result
     */
    String resolvePlaceName(double latitude, double longitude);
}
```

**Contract rules**:
- MUST never throw an exception regardless of network conditions.
- MUST return `"this mysterious location"` as the fallback string on any failure.
- Place name priority: `address.city` → `address.town` → `address.village` →
  `address.county` → `display_name` → fallback.
- MUST respect Nominatim's usage policy: include a `User-Agent` header identifying the
  application.

---

## PostService

Orchestrates the full post-creation flow.

```java
public interface PostService {

    /**
     * Creates a new Post from the uploaded image bytes.
     *
     * Execution order:
     *  1. Extract GPS from imageBytes via ExifService
     *  2. If GPS found: call GeocodingService.resolvePlaceName
     *  3. Select a random JokeTemplate via JokeTemplateRepository.findRandom()
     *  4. Substitute {place} in template with place name (or "this mysterious location")
     *  5. Persist Post entity via PostRepository
     *  6. Return saved Post
     *
     * @param imageBytes raw bytes of the uploaded photo
     * @return the persisted Post entity
     */
    Post createPost(byte[] imageBytes);

    /**
     * Returns all posts ordered by creation date descending (most recent first).
     *
     * @return list of Post entities; empty list if no posts exist
     */
    List<Post> getAllPostsDescending();
}
```

**Contract rules**:
- `createPost` MUST persist exactly one Post per call.
- `createPost` MUST NOT throw if GPS extraction or geocoding fails — it falls back.
- `getAllPostsDescending` MUST return an empty list (not null) when no posts exist.
- Photo duplication is permitted — no uniqueness check on `imageBytes`.

---

## DatabaseInitializer

Ensures the jokes table is seeded on first boot.

```java
public interface DatabaseInitializer {

    /**
     * Called at application startup (ApplicationRunner).
     * If the jokes table is empty, inserts all 100 joke templates.
     * If the jokes table already contains rows, does nothing.
     */
    void initializeIfNeeded();
}
```

**Contract rules**:
- MUST be idempotent — safe to call multiple times.
- MUST insert exactly 100 rows when seeding.
- MUST NOT modify the `posts` table.
- MUST complete before the UI is available to users.

---

## UI Contracts (Vaadin Components)

### MainView (`@Route("")`)

| Behaviour | Contract |
|-----------|----------|
| Page loads with no posts | Header + empty body + footer + upload button visible |
| Page loads with posts | All persisted posts rendered in reverse chronological order |
| Upload button position | Fixed in the bottom-right corner of the body at all times |
| Body scrolling | Vertical scroll enabled when posts exceed visible body height |
| Header content | App name "post-it" centred horizontally |
| Footer content | Text "I tre i tre" followed by current date and time |

### PostCard (Vaadin component)

| State | Contract |
|-------|----------|
| Loading | Full-width card with indeterminate spinner; no photo/map/text visible |
| Loaded (with GPS) | Full-width card divided: photo section \| map section \| joke section |
| Loaded (no GPS) | Full-width card divided: photo section \| "Location unavailable" notice \| joke section |
| Map | Interactive Leaflet map centred on post coordinates with a single marker |
| Joke | Plain text of the rendered ironic phrase (no HTML, no markdown) |
