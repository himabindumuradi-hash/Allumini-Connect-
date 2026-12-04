# AlumniConnect — Architecture

This document explains how AlumniConnect is put together: the layers, the data model, the request
lifecycle, the security decisions and the business rules that are not obvious from the code.

---

## 1. High-level shape

```
Browser
  │  HTML forms / fetch()
  ▼
Spring MVC controllers  ──►  services  ──►  Spring Data repositories  ──►  MySQL 8
  │                              │
  │  Model attributes            └── transactions, authorisation, business rules
  ▼
Thymeleaf templates (layout fragments + page templates)
```

The application is a classic server-rendered monolith:

- **Controllers** are thin. They parse request parameters, call a service, add model attributes and
  return a view name (or a redirect).
- **Services** own business rules, ownership checks, state transitions and transaction boundaries.
- **Repositories** are Spring Data JPA interfaces. A few use JPQL for multi-criteria search.
- **Templates** only render data. No business logic lives in Thymeleaf beyond simple conditionals.

There is no REST API for the UI itself; a handful of `/api/**` endpoints exist for progressive
enhancement (unread counters, chat polling, AJAX likes, profile summary).

---

## 2. Package layout

| Package | Responsibility |
| --- | --- |
| `config` | `SecurityConfig` (filter chain, password encoder, remember-me), `DataSeeder` (idempotent demo data). |
| `controller` | One controller per feature area; `GlobalModelAttributes` adds navbar counts to every authenticated page; `FileController` streams protected uploads. |
| `dto` | Form-backing objects with Bean Validation annotations and read-only view models (`MentorMatch`, `ConversationSummary`, `ProfileCompletion`, `DashboardStats`). |
| `entity` | JPA entities and enums. Entities are the persistence model and are used directly by templates through `open-in-view`. |
| `repository` | 19 Spring Data interfaces. |
| `security` | `UserPrincipal` (implements `UserDetails`), `CustomUserDetailsService`, `RoleBasedAuthSuccessHandler`. |
| `service` | 15 services: user/auth, profile, directory, connection, mentorship, messaging, forum, jobs, events, notifications, moderation, engagement, admin stats, file storage. |
| `exception` | `BusinessException`, `ResourceNotFoundException`, `GlobalExceptionHandler` that renders friendly error pages. |
| `util` | `TextUtils` (skill normalisation, initials, slugging), `DateUtils` (relative dates). |

---

## 3. Data model

### Core identity

```
User 1 ──── 0..1 StudentProfile
User 1 ──── 0..1 AlumniProfile
AlumniProfile 1 ──── * AlumniExperience
AlumniProfile 1 ──── * AlumniEducation
```

`User` stores identity and authentication data: full name, email (unique), BCrypt hash, role
(`STUDENT`, `ALUMNI`, `ADMIN`), account status (`ACTIVE`, `INACTIVE`, `SUSPENDED`), profile photo,
last login and timestamps. The role decides which profile table is populated.

`StudentProfile` holds university data (department, graduation year, enrollment number, skills,
career interests, bio, links) plus a profile-completion score calculated on read.

`AlumniProfile` holds professional data (current company, job title, experience years, skills,
mentorship availability and areas, verification status, links) and the education/experience child
collections.

### Social graph

```
User 1 ──── * Connection * ──── 1 User        (sender / receiver, status)
User 1 ──── * MentorshipRequest * ──── 1 User (student / alumni, status)
User 1 ──── * Message * ──── 1 User           (sender / receiver, read flag)
```

- `Connection` has a unique pair constraint so a request cannot be duplicated. Status is
  `PENDING`, `ACCEPTED`, `REJECTED`.
- `MentorshipRequest` stores the student's message, status (`PENDING`, `ACCEPTED`, `REJECTED`,
  `COMPLETED`) and timestamps.
- `Message` stores the conversation content, a read flag and a created timestamp. Conversations are
  derived by grouping messages between two users.

### Content and opportunities

```
User 1 ──── * Post 1 ──── * Comment
                 1 ──── * PostLike
User 1 ──── * Report * ──── 0..1 Post / 0..1 User
User 1 ──── * Job 1 ──── * JobApplication * ──── 1 User (student)
User 1 ──── * Event 1 ──── * EventRegistration * ──── 1 User
```

- `Post` + `Comment` + `PostLike` implement the forum. Likes are unique per (post, user).
- `Report` points at a reporter, an optional post and an optional reported user, with status
  `OPEN`, `RESOLVED`, `DISMISSED`.
- `Job` belongs to an alumni author and cascades to applications. `JobApplication` stores the resume
  path, cover note, status and timestamps. A student can apply once per job.
- `Event` belongs to a creator (alumni or admin) and cascades to registrations. Capacity is checked
  against active registrations before insert.

### Platform

- `Notification` — per-user message, type, optional deep link, read flag.
- `PasswordResetToken` — hashed token, expiry, used flag, user reference.
- `EngagementLog` — append-only activity record (`POST_CREATED`, `CONNECTION_ACCEPTED`, …) used by the
  admin activity page and weekly counts.

All entities use `@PrePersist`/`@PreUpdate` to set timestamps. `spring.jpa.open-in-view=true` keeps
lazy collections available while Thymeleaf renders, which is why templates can iterate
`post.comments` or `job.applications` without explicit fetch joins.

---

## 4. Request lifecycle

### Standard page request

1. Spring Security's filter chain authenticates the session and enforces URL rules.
2. `GlobalModelAttributes` (`@ControllerAdvice`) adds `currentUser`, unread message/notification
   counts and the profile-completion object to the model.
3. The controller calls a service inside a read-only or read-write transaction.
4. The service loads entities, applies authorisation, mutates state if needed and returns them.
5. The controller adds attributes and returns a template name.
6. Thymeleaf resolves the shared layout fragments (`head`, `appHeader`, `sidebar`, `alerts`,
   `confirmModal`, `scripts`) and renders the page.

### State-changing request

1. The form includes the CSRF token injected by Thymeleaf.
2. Bean Validation runs on the `@Valid` DTO; errors return the same view with field messages.
3. The service re-checks business invariants (ownership, duplicates, capacity, status transitions)
   and throws `BusinessException` when violated.
4. The controller redirects (Post/Redirect/Get) with a flash success or error message.
5. `GlobalExceptionHandler` maps unexpected exceptions to the 403/404/500 templates.

### AJAX endpoints

`/api/posts/{id}/like`, `/api/messages/{userId}`, `/api/notifications/unread` and `/api/me/summary`
return JSON. `app.js` reads the CSRF token from `<meta name="_csrf">` and sends it in the
`X-CSRF-TOKEN` header for POST requests.

---

## 5. Security design

### Authentication

- `DaoAuthenticationProvider` + `CustomUserDetailsService` load the user by email.
- `BCryptPasswordEncoder(12)` hashes passwords; the hash never leaves the service layer.
- `RoleBasedAuthSuccessHandler` redirects each role to its dashboard after login.
- Remember-me uses a configurable key with a seven-day validity.
- Sessions migrate on login, expire after 45 minutes, and cookies are HTTP-only and `SameSite=Lax`.

### Authorisation

Two layers:

1. **URL rules** in `SecurityConfig`:
   - public: `/`, `/login`, `/register`, `/forgot-password`, `/reset-password`, static assets,
     public photos, `/error`;
   - `/admin/**` requires `ROLE_ADMIN`;
   - `/student/**` requires `ROLE_STUDENT`;
   - `/alumni/**` requires `ROLE_ALUMNI`;
   - everything else requires authentication.
2. **Ownership checks** in services, because URL rules cannot express “only the author may delete
   this post” or “only the applicant, the posting alumni or an admin may download this resume”.

### CSRF and XSS

- CSRF protection is enabled. Thymeleaf adds the hidden `_csrf` field to every `th:action` form, and
  `app.js` mirrors the token into AJAX headers.
- Templates use `th:text` exclusively for user content, so Thymeleaf escapes HTML. No template uses
  `th:utext` with user input.

### Uploads

`FileStorageService` validates extension, declared content type and size, generates a random UUID
filename, and writes under `uploads/photos` or `uploads/resumes`. Only relative paths are stored in
the database. `FileController` checks authorisation before streaming a resume.

### Password reset

`UserService` creates a 256-bit random token, stores only its SHA-256 hash with a 30-minute expiry,
and marks it used when consumed. The raw link is shown in the UI only when
`app.password-reset-expose-link=true` (development). In production it would be emailed.

---

## 6. Business rules worth knowing

### Profile completion

Computed on read from required fields (name, photo, department, graduation year, skills, bio,
company/title for alumni, education/experience). The result is a `ProfileCompletion` with a
percentage plus `completed` and `missing` label lists, shown on dashboards, editors and settings.

### Mentorship matching

`MentorshipService.recommendMentors` is deliberately rule-based and explainable:

| Signal | Points |
| --- | --- |
| Same department | 35 |
| Shared skills | 8 per skill, capped at 25 |
| Career-interest overlap with skills, mentorship areas or job title | 7 per match, capped at 20 |
| Industry experience | 2 per year, capped at 10 |
| Verified alumni | 5 |

The total is capped at 100. Each match carries human-readable `reasons`, which the UI displays so a
student can see *why* a mentor was recommended. Ties are broken by verification status, experience
and name.

### Connection rules

- A user cannot connect to themselves.
- A pair can only have one connection row.
- Rejecting keeps the row with `REJECTED` so the UI can explain the state; re-requesting reuses it.
- Accepting a request is only allowed for the receiver while the status is `PENDING`.

### Job applications

- Only students can apply; only the posting alumni or an admin can view the applicant list.
- One application per (job, student).
- Applications are blocked after the deadline or when the posting is closed.
- Status transitions are validated: `APPLIED → UNDER_REVIEW → SHORTLISTED → ACCEPTED/REJECTED`.

### Events

- Capacity is optional; when set, registration is rejected once active registrations reach it.
- Duplicate active registration is rejected; cancelling flips the registration status so the user can
  register again later if space allows.
- Past events are read-only for registration.

### Moderation

- Authors can delete their own posts/comments; admins can delete any.
- Any authenticated user can report a post. Reports start `OPEN`.
- Admins resolve or dismiss reports; the reported content is not deleted automatically.
- Deactivating a user blocks login (the `UserDetails` account is disabled) but preserves content for
  audit purposes.

---

## 7. Frontend architecture

- `fragments/layout.html` defines the document head, public navbar, authenticated app header, sidebar,
  avatar renderer, flash alerts, confirm modal and script includes.
- Page templates follow the same shell: `head` → `appHeader` → `.app-shell` (sidebar + `.app-main`) →
  `alerts` → content → `confirmModal` → `scripts`.
- `app.css` is a small design system: CSS custom properties for the navy/royal/purple palette, cards,
  stat tiles, tables, badges, timelines, chat bubbles, progress rings, event covers and responsive
  sidebar behaviour.
- `app.js` handles: mobile sidebar, flash auto-dismiss, confirm dialogs for destructive forms,
  password visibility toggles, AJAX likes, conversation polling, notification polling, table filters,
  file-input previews and animated counters.
- Bootstrap 5 and Bootstrap Icons are loaded from CDN; Inter is loaded from Google Fonts. The
  application degrades gracefully to system fonts and default controls if the CDN is unavailable.

---

## 8. Configuration and environments

`application.properties` reads every environment-specific value from an environment variable with a
development default:

- database URL, username and password;
- server port;
- upload directory and size limits;
- demo seeding flag, demo password and admin credentials;
- remember-me key;
- password-reset link exposure;
- Hibernate DDL strategy, SQL logging and Thymeleaf cache.

Recommended production overrides:

```
DB_URL=jdbc:mysql://db-host:3306/alumniconnect_db?useSSL=true
DB_USERNAME=alumniconnect
DB_PASSWORD=<secret>
JPA_DDL_AUTO=validate
SEED_DEMO_DATA=false
RESET_LINK_IN_UI=false
THYMELEAF_CACHE=true
REMEMBER_ME_KEY=<random-secret>
ADMIN_PASSWORD=<strong-password>
```

---

## 9. Testing strategy

- **Unit tests** cover the rule-heavy services: mentorship scoring, connection transitions, job
  application rules, event capacity and notification read state.
- **Web-layer tests** use `MockMvc` with `@WithMockUser` to verify URL authorisation and form
  validation. Two test classes exercise the controller layer:

  - `AuthSecurityTests.java` — role-based URL access (`/admin/**` → ADMIN, `/student/**` → STUDENT,
    `/alumni/**` → ALUMNI, cross-role denial).
  - `WorkflowTests.java` — end-to-end controller integration tests covering the full CRUD and state-transition
    lifecycle for jobs, events, forum, messaging, profiles and admin actions.
- **Repository tests** run against H2 in MySQL compatibility mode (`MODE=MySQL`), so no external
  database is needed for `mvn test`.
- **Manual smoke test** follows the flow in the README (student → alumni → admin) to exercise the
  full stack against MySQL.
- **Manual integration test** (run against the running jar):

  ```bash
  # Start the app:
  $env:JAVA_HOME="$env:LOCALAPPDATA\Programs\Eclipse Adoptium\jdk-25.0.4.101-hotspot"
  $env:DB_URL="jdbc:mysql://[::1]:3306/alumniconnect_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&characterEncoding=UTF-8"
  java -jar target/alumniconnect.jar

  # Then run the PowerShell smoke test:
  powershell -NoProfile -ExecutionPolicy Bypass -File %TEMP%\opencode\smoke3.ps1
  ```

  This exercises the complete user-facing workflows including job applications with resume uploads,
  event registration/cancellation, forum posting/liking/reporting, mentorship request/accept,
  profile editing, password changes, admin user management, and CSRF-protected state changes.

---

## 10. Known trade-offs

- Entities are rendered directly in templates (`open-in-view=true`). This keeps the code compact for
  a teaching project but is not ideal for very large datasets; a production version would use
  projections or DTOs and explicit fetch plans.
- File storage is local disk. A production deployment would use object storage and signed URLs.
- Password reset links are surfaced in the UI for evaluation convenience; production should send
  them by email.
- Notifications are polled every 30 seconds rather than pushed over WebSocket/SSE.
- Demo seeding is idempotent only at the “is the users table empty?” level; deleting individual demo
  rows will not re-create them until the table is emptied.
