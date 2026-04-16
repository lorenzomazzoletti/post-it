# Data Model: Photo Post Generator

**Branch**: `001-photo-post-generator` | **Date**: 2026-04-15

## Database: PostgreSQL

Two tables. Schema is managed by Hibernate (`ddl-auto=update`). Jokes table is seeded on
first boot via `DatabaseInitializer`.

---

## Table: `posts`

Stores one row per uploaded photo.

| Column | Type | Constraints | Description |
|--------|------|-------------|-------------|
| `id` | `BIGSERIAL` | PRIMARY KEY | Auto-generated surrogate key |
| `photo` | `BYTEA` | NOT NULL | Raw binary data of the uploaded image |
| `location` | `VARCHAR(255)` | NULLABLE | Resolved place name from Nominatim (null if no GPS or geocoding failed) |
| `latitude` | `DOUBLE PRECISION` | NULLABLE | GPS latitude from EXIF (null if no GPS metadata) |
| `longitude` | `DOUBLE PRECISION` | NULLABLE | GPS longitude from EXIF (null if no GPS metadata) |
| `joke` | `VARCHAR(500)` | NOT NULL | Ironic phrase with `{place}` already substituted |
| `created_at` | `TIMESTAMP` | NOT NULL, DEFAULT NOW() | Post creation timestamp |

**Notes**:
- `location`, `latitude`, `longitude` are nullable — photos without GPS metadata produce
  rows where all three are NULL. The UI omits the map for such rows.
- `photo` stores the full image bytes. No file-system or object-storage reference.
- Photo duplicates across different posts are permitted (no unique constraint on `photo`).
- No foreign keys. No soft-delete column — posts are immutable once created.

### JPA Entity: `Post.java`

```java
@Entity
@Table(name = "posts")
public class Post {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Lob
    @Column(nullable = false)
    private byte[] photo;

    @Column(length = 255)
    private String location;       // null when no GPS

    private Double latitude;       // null when no GPS
    private Double longitude;      // null when no GPS

    @Column(nullable = false, length = 500)
    private String joke;

    @Column(nullable = false)
    private LocalDateTime createdAt;
}
```

---

## Table: `jokes`

Pre-seeded with 100 ironic phrase templates. Read-only after application startup.

| Column | Type | Constraints | Description |
|--------|------|-------------|-------------|
| `id` | `BIGSERIAL` | PRIMARY KEY | Auto-generated surrogate key |
| `template` | `VARCHAR(500)` | NOT NULL, UNIQUE | Ironic sentence with `{place}` placeholder |

**Notes**:
- Exactly 100 rows are inserted on first boot by `DatabaseInitializer`.
- A random row is selected per post creation via
  `SELECT * FROM jokes ORDER BY RANDOM() LIMIT 1`.
- The `{place}` token in `template` is replaced with the resolved place name
  (or `"this mysterious location"` on geocoding failure) before storing in `posts.joke`.

### JPA Entity: `JokeTemplate.java`

```java
@Entity
@Table(name = "jokes")
public class JokeTemplate {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 500)
    private String template;
}
```

---

## Repositories

### `PostRepository`

```java
public interface PostRepository extends JpaRepository<Post, Long> {
    List<Post> findAllByOrderByCreatedAtDesc();
}
```

### `JokeTemplateRepository`

```java
public interface JokeTemplateRepository extends JpaRepository<JokeTemplate, Long> {
    @Query(value = "SELECT * FROM jokes ORDER BY RANDOM() LIMIT 1", nativeQuery = true)
    JokeTemplate findRandom();

    long count();
}
```

---

## Entity Relationships

```
posts (1) ──── (N) [no FK — joke text stored denormalised in posts.joke]
jokes  [lookup table, read-only after seeding]
```

No foreign-key relationship between `posts` and `jokes`. The rendered joke text is stored
denormalised in `posts.joke` at creation time so the post is self-contained even if the
jokes table were modified later.

---

## State Transitions

### Post Lifecycle

```
[User uploads photo]
       │
       ▼
[EXIF extraction]──────────────────────────────────┐
       │ GPS found                                  │ No GPS
       ▼                                            ▼
[Nominatim geocoding]──── failure ─────► place = "this mysterious location"
       │ success                                    │
       ▼                                            │
  place = resolved name ◄──────────────────────────┘
       │
       ▼
[Random joke selected] → template.replace("{place}", place) → joke text
       │
       ▼
[Post saved to DB] → [Post card rendered in UI feed]
       │
       ▼
  [PERMANENT — no deletion]
```

---

## Seed Data: 100 Joke Templates

Stored in `src/main/resources/jokes.sql` and loaded by `DatabaseInitializer` on first
boot. The `{place}` token is replaced at runtime.

```sql
INSERT INTO jokes (template) VALUES
('So you went to {place}? Bold move for someone who owns exactly one pair of shoes.'),
('Welcome back from {place}. We were starting to think you''d actually found happiness there.'),
('Ah, {place}. The perfect destination for people who ran out of better ideas.'),
('{place}? That explains the inexplicable confidence you''ve had lately.'),
('Of all the places in the world, you chose {place}. Respect the commitment.'),
('They say everyone finds themselves in {place}. Most come back more lost.'),
('{place} called. It wants its tourist back.'),
('You went to {place} and all we got was this post. Checks out.'),
('There you are in {place}, living your best life on someone else''s itinerary.'),
('Nothing says "I needed a change" like a selfie from {place}.'),
('{place}: where dreams go to get a stamp in their passport.'),
('You survived {place}. The souvenir shops were probably the hardest part.'),
('Ah yes, {place} — a classic choice for those who Googled "where should I go".'),
('Your therapist said to travel more. You went to {place}. Close enough.'),
('{place} didn''t know what was coming when you showed up.'),
('Still processing the emotional journey that is a photo from {place}.'),
('Of course it''s {place}. It''s always {place} with you.'),
('You look right at home in {place}. That''s either a compliment or a warning.'),
('{place}: officially on the map now that you''ve been there.'),
('Another day, another photo proving you were indeed in {place}.'),
('The people of {place} have no idea how lucky they were.'),
('Somewhere in {place}, a local is using this photo as evidence.'),
('You went all the way to {place} just to take the same photo everyone else takes. Iconic.'),
('{place} survived the visit. This time.'),
('Checking in from {place}, where the Wi-Fi was fine and the existential dread was free.'),
('{place}: not your first choice, but definitely your most documented.'),
('We see you in {place}. The question is: does {place} see you?'),
('Greetings from {place}, land of overpriced coffee and underestimated weather.'),
('You made it to {place}. The map did not lie, apparently.'),
('{place} has officially been conquered. Plant the flag.'),
('If {place} had a star rating, your presence would definitely affect it.'),
('You in {place} is the crossover nobody asked for but everyone needed.'),
('Living proof that {place} exists and people willingly go there.'),
('{place}: the kind of place you visit and immediately plan to revisit, just to make sure.'),
('Dispatches from {place}, where time moves differently and luggage fees do not.'),
('{place} looks exactly like its Wikipedia photo. Bold choice going anyway.'),
('You''ve been to {place}. Your camera roll will never fully recover.'),
('In {place}, nobody knows your name. You seem fine with that.'),
('A rare photo of you in {place}, looking like you know where you''re going.'),
('{place}: the answer to the question nobody asked but you answered anyway.'),
('Somewhere between here and {place}, you lost a charger and found yourself. Worth it?'),
('You and {place}: an unexpected pairing with surprisingly good reviews.'),
('{place} has seen better days, but it''s never seen you. Until now.'),
('Just a person in {place}, doing person things, taking person photos.'),
('{place} didn''t make your itinerary; you made {place}''s itinerary.'),
('This is your official proof of {place}. Frame it. Insure it.'),
('The locals in {place} are still talking about you. Mostly good things.'),
('You look suspiciously comfortable in {place}. Should we be worried?'),
('{place}: the destination that sounded better out loud than in practice.'),
('Everyone goes to {place} at least once. You''ve already forgotten how many times.'),
('Photo evidence that you were, in fact, in {place} and not just claiming it.'),
('{place}: where your phone battery went to die heroically.'),
('The real treasure of {place} was the photos we took along the way.'),
('You walked through {place} like you owned it. You did not own it.'),
('{place} on a Tuesday. That''s a very you move.'),
('Proof that even {place} has good lighting if you stand in exactly the right spot.'),
('{place} added to the list. The list is getting very long. Nobody is counting.'),
('You brought your best self to {place}. {place} was not prepared.'),
('{place}: reviewed, photographed, and mildly misunderstood.'),
('Another stamp, another memory, another photo from {place} nobody will ask about.'),
('There you are in {place}, doing the thing. You know the thing.'),
('{place}: you either love it or you take a photo and love it later.'),
('Your footprints are now officially in {place}. The earth will recover.'),
('{place} didn''t change you. But you changed {place}''s photo album.'),
('Fully committed to the bit, you went all the way to {place}.'),
('{place}: a place so real you had to photograph it to believe it.'),
('In another life you probably live in {place}. This life, you just visit.'),
('{place} got a visitor. {place} will remember this for years.'),
('You went to {place} and somehow the sky cooperated. Impressive.'),
('{place}: where your data plan went to meet its maker.'),
('Not all who wander are lost, but you were definitely looking for {place}.'),
('{place} is just {place}. You, however, are extraordinary. Probably.'),
('Photographic confirmation that {place} is real and not a collective hallucination.'),
('You managed to find the one good angle in all of {place}. Talent.'),
('{place}: visited, photographed, and immediately turned into a screensaver.'),
('Live from {place}: it''s you, slightly jet-lagged, entirely committed.'),
('{place} never asked for you to come. It''s better for it now that you did.'),
('You went to {place}. The souvenir you brought back is this post.'),
('Somewhere in {place}, a pigeon watched you take this photo. It judged nothing.'),
('{place}: officially approved by the one person whose opinion matters here.'),
('You look like you belong in {place}. That''s either geography or destiny.'),
('{place} is the kind of place that sounds mysterious until you''re actually there.'),
('One more pin on the map. {place} is now part of your story. Congratulations.'),
('{place}: allegedly a place, confirmed by this very photo.'),
('You arrived in {place} with purpose. You left with photos. Net positive.'),
('{place} was there. You were there. The camera was there. History was made.'),
('Everyone keeps asking how {place} was. You keep showing them this photo.'),
('{place}: not a vibe, a whole personality choice.'),
('The road to {place} is paved with ambition and probably a long layover.'),
('You went to {place} and you''d do it again. Probably already planning it.'),
('{place}: a destination chosen by instinct, regretted by your feet, loved in photos.'),
('You made {place} look effortless. It was not effortless. We know. We were watching.'),
('{place}: the kind of place that makes you feel things you can''t explain to customs.'),
('This is the {place} post. We all knew a {place} post was coming.'),
('{place}: where the maps were accurate but the expectations were not.'),
('You went to {place} and the city held its breath. Then exhaled. You were fine.'),
('{place}: discovered, documented, slightly mythologised in post-processing.'),
('Another successful deployment to {place}. Mission: unclear. Result: photo.'),
('Welcome to {place}. Population: you, briefly, with a camera.'),
('You brought exactly the right amount of chaos to {place}. Measured. Deliberate.');
```
