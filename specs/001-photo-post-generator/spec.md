# Feature Specification: Photo Post Generator

**Feature Branch**: `001-photo-post-generator`
**Created**: 2026-04-15
**Status**: Draft
**Input**: User description: "An application must be developed that generates one post for
each uploaded photograph. Each post is composed of three elements: the photo, a map that
geolocates the position retrieved from the uploaded photo's metadata tags, and an ironic
message that makes it clear to the reader that the photo was taken in that place. The
application has a single page, with the following layout: a header, a body containing the
posts, and a footer. In the bottom-right corner of the body, there must be a photo upload
button. In the header, the application name must be centered."

## Clarifications

### Session 2026-04-16

- Q: When a user uploads a photo larger than 20 MB, what should the application do? → A:
  Automatically resize/compress the photo server-side before saving. No upload rejection
  based on file size; the app reduces the image dimensions/quality as needed before
  persisting to the database.
- Q: Should the footer date/time update live or show a static page-load timestamp? → A:
  Live real-time clock — the date and time in the footer update every second while the
  page is open.

- Q: Should posts be persisted server-side in the database or remain session-only? → A: Posts
  are persisted server-side in a containerised PostgreSQL database. The application has no
  session concept — all posts are permanently stored and visible across page refreshes and
  restarts. Docker configuration and credentials will be defined in the plan phase.
- Q: Can users delete posts from the feed? → A: No — posts are permanent once created.
  Post deletion is out of scope for v1.
- Q: What feedback does the user see while a post is being generated after upload? → A: The
  post card appears immediately in the feed with a loading spinner. Content (map, ironic
  message) fills in progressively once ready. The upload button remains active.
- Q: Which reverse-geocoding service converts GPS coordinates into a place name? → A:
  OpenStreetMap Nominatim — free public endpoint, no API key required.
  → A: Template-based. The database contains a pre-seeded table of 100 ironic sentence
  templates (with a place-name placeholder). At post-creation time one template is selected
  at random and the placeholder is substituted with the resolved place name. No external AI
  service is involved. Templates are pre-generated and seeded into the database.
- Q: Is observability (logging, metrics, tracing) required? → A: No. This is a demo
  application; observability is explicitly out of scope.
- Q: How are database credentials managed? → A: Credentials are hardcoded in the
  application's `.env` file. No secrets manager or secure credential store is required for
  the demo.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Upload Photo and View Generated Post (Priority: P1)

A user opens the application and sees a single-page layout with a header showing the app
name, a body area for posts, and a footer. They click the upload button in the bottom-right
corner of the body, select a photo from their device, and the application generates a new
post. The post appears in the body and contains: the photo itself, a map pinpointing the
location extracted from the photo's GPS metadata, and an ironic caption referencing that
location.

**Why this priority**: This is the entire core value of the application. Without it, nothing
else exists. Every other story builds on this.

**Independent Test**: A user can upload a single photo with GPS metadata and immediately see
a fully formed post (photo + map + ironic message) appear on the page without any other
feature being present.

**Acceptance Scenarios**:

1. **Given** the user is on the application home page, **When** they click the upload button
   and select a JPEG photo containing GPS EXIF metadata, **Then** a new post card appears
   immediately in the body with a loading spinner, and within 5 seconds transitions to show
   the photo, a map centred on the GPS coordinates, and an ironic message referencing the
   location.
2. **Given** a post is being generated, **When** the post card is in its loading state,
   **Then** the upload button remains active and the user can initiate another upload.
3. **Given** a post has been generated, **When** the user views the map element, **Then** the
   map shows a marker at the exact coordinates extracted from the photo's metadata.
3. **Given** a post has been generated, **When** the user reads the ironic message, **Then**
   the message clearly and humorously references the fact that the photo was taken at that
   specific place.

---

### User Story 2 - Multiple Photos Produce Multiple Posts (Priority: P2)

A user uploads several photos in sequence. Each upload generates one independent post. All
posts are visible in the body of the page, ordered with the most recent post at the top.

**Why this priority**: The application is described as generating "one post for each uploaded
photograph", implying a feed of posts. This story validates the accumulation behaviour.

**Independent Test**: A user can upload three photos and see three distinct posts, each with
its own photo, map, and ironic message, stacked in the body.

**Acceptance Scenarios**:

1. **Given** one post already exists, **When** the user uploads a second photo, **Then** a
   second independent post is added to the body alongside the first.
2. **Given** multiple posts are present, **When** the user scrolls the body, **Then** all
   posts are accessible and each shows its own photo, map, and ironic message.

---

### User Story 3 - Upload Photo Without GPS Metadata (Priority: P3)

A user uploads a photo that contains no GPS metadata. The application handles this gracefully,
informing the user that location data could not be found, and either omits the map or shows a
placeholder, while still generating the post with the photo and a fallback message.

**Why this priority**: Edge case that must not crash the application. Lower priority than the
happy path but required for a robust experience.

**Independent Test**: A user uploads a photo with no GPS EXIF tags and sees a clear, friendly
message instead of a map, with the rest of the post still rendered.

**Acceptance Scenarios**:

1. **Given** the user uploads a photo with no GPS metadata, **When** the application processes
   the photo, **Then** the post is still created with the photo visible and a user-friendly
   notice indicating that location data was not available.
2. **Given** the post is created without location data, **When** the user views it, **Then** no
   broken map or error is shown — only the photo and a fallback message.

---

### Edge Cases

- What happens if the Nominatim reverse-geocoding service is unreachable? The application
  MUST still create the post. The ironic message template MUST be filled with a generic
  fallback term (e.g., "this mysterious location") and the map element MUST display a
  static pin at the raw GPS coordinates without a place-name label.
- What happens when the user uploads a file that is not a photo (e.g., a PDF or text file)?
  The application MUST reject the file and display a clear error message before any processing
  occurs.
- What happens when the GPS coordinates extracted from the photo are in a remote or unnamed
  location? The ironic message MUST still be generated using whatever location context is
  available (coordinates, country, or region).
- What happens if the user uploads an extremely large photo file? The application MUST
  automatically resize/compress the image server-side before persisting it. No file-size
  rejection is shown to the user; the photo is always accepted and stored in a normalised
  form.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: The application MUST display a single-page layout consisting of a header, a
  scrollable body, and a footer.
- **FR-002**: The header MUST display the application name, centred horizontally.
- **FR-003**: The body MUST contain a photo upload button permanently positioned in the
  bottom-right corner.
- **FR-004**: When a user uploads a photo, the application MUST generate exactly one post for
  that photo and add it to the body.
- **FR-005**: Each post MUST contain three elements: the uploaded photo, an interactive map
  geolocating the photo's position, and an ironic text message referencing the location.
- **FR-006**: The application MUST extract GPS coordinates from the uploaded photo's EXIF
  metadata and resolve them into a human-readable place name using the OpenStreetMap
  Nominatim reverse-geocoding API (free, no API key required).
- **FR-007**: The ironic message MUST be generated by randomly selecting one entry from a
  pre-seeded database table of 100 ironic sentence templates. Each template contains a
  place-name placeholder that MUST be substituted with the resolved place name (derived from
  the photo's GPS coordinates) at post-creation time. No external AI or LLM service is used.
- **FR-008**: When a photo has no GPS metadata, the application MUST create a post without a
  map and display a user-friendly notice in place of the location elements.
- **FR-009**: The application MUST reject non-photo file types and display an error message.
- **FR-010**: Posts MUST be displayed in reverse chronological order (most recent first).
- **FR-012**: Post deletion is NOT supported in v1. Once a post is created it is permanent.
- **FR-013**: When a photo is uploaded, the application MUST immediately insert a new post
  card in the feed showing a loading spinner. The card MUST transition to its full state
  (photo, map, ironic message) once all elements are ready. The upload button MUST remain
  active during this transition so the user can upload additional photos without waiting.
- **FR-014**: The application MUST automatically resize/compress every uploaded photo
  server-side before persisting it to the database. No file-size limit is enforced via
  rejection; all valid image files are accepted and stored in a normalised form.
- **FR-011**: All posts MUST be persisted in the server-side PostgreSQL database. Posts MUST
  survive page refreshes, browser restarts, and server restarts. The database MUST run in a
  Docker container. Connection credentials are supplied via a `.env` file.

- **FR-015**: The footer MUST display a live real-time clock showing the current date and
  time, updated every second using Vaadin's server-push mechanism.

### Key Entities

- **Photo**: An image file uploaded by the user, carrying optional EXIF metadata including GPS
  coordinates, timestamp, and device information.
- **Post**: A generated content unit composed of a photo, a map (when GPS data is available),
  and an ironic message. One post is created per uploaded photo. Posts are permanently
  persisted in the database and are visible to all visitors at all times.
- **Location**: The geographic point derived from a photo's GPS EXIF tags. Raw coordinates
  are resolved to a human-readable place name via the OpenStreetMap Nominatim API. Used
  to render the map marker and fill the ironic message template.
- **IronicMessageTemplate**: One of 100 pre-seeded sentence templates stored in the database.
  Each template contains a `{place}` placeholder. A random template is selected at
  post-creation time and the placeholder is replaced with the resolved place name.
- The ironic message corpus (100 templates) is pre-generated and seeded into the database
  at application startup; no external AI service is required or permitted.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: A user can upload a photo and see a complete post (photo + map + ironic message)
  appear on the page within 5 seconds of selecting the file.
- **SC-002**: 100% of uploaded photos with valid GPS metadata produce a post with a correctly
  placed map marker.
- **SC-003**: 100% of ironic messages reference a recognisable aspect of the photo's location
  (place name, region, or notable characteristic).
- **SC-004**: Users uploading photos without GPS metadata always receive a graceful fallback
  with no application errors or blank screens.
- **SC-005**: The upload button is visible and accessible at all times, regardless of how many
  posts are present in the body.
- **SC-007**: A post card loading placeholder MUST appear in the feed within 1 second of the
  user confirming the file selection, before any processing completes.

## Assumptions

- Users have access to a modern web browser; no native mobile app is required for this
  version.
- The application name to display in the header is "post-it".
- Photos are expected to be in common formats (JPEG, PNG, HEIC). JPEG is the primary format
  since it is the most common carrier of EXIF GPS metadata.
- Ironic messages are produced by randomly selecting from a pre-seeded table of 100 sentence
  templates stored in the database. Each template has a `{place}` placeholder substituted
  with the resolved place name at post-creation time. No external AI service is used.
- The map is an embedded interactive map using OpenStreetMap tile data; Nominatim is used
  for reverse-geocoding GPS coordinates to place names. No API key is required.
- File size limit is not enforced via rejection. Uploaded photos are automatically
  resized/compressed server-side before being stored in the database.
- Posts are persisted permanently in a containerised PostgreSQL database. The application has
  no concept of a user session — the full post feed is always visible to any visitor.
  Credentials are stored in a `.env` file.
- Only one photo can be uploaded at a time per upload action (batch upload is out of scope
  for v1).
- **This is a demo application.** Observability (structured logging, metrics, distributed
  tracing) is explicitly out of scope. No logging framework or monitoring tooling is
  required.
- Database credentials (host, port, username, password, database name) are stored in a
  plain `.env` file co-located with the application. No secrets manager, vault, or
  environment-specific credential rotation is required.
