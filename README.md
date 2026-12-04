# AlumniConnect — University Alumni Networking Portal

AlumniConnect is a full-stack, database-backed web application that connects students, alumni and
university administrators on one platform. Students discover mentors, alumni share opportunities and
events, and administrators keep the community verified and healthy.

The application is built with **Java 25 + Spring Boot 3.5**, **Spring MVC**, **Spring Data JPA /
Hibernate**, **Spring Security**, **MySQL 8** and **Thymeleaf + Bootstrap 5**. There is no separate
JavaScript SPA — every page is rendered server-side, and a small amount of vanilla JavaScript adds
live search, chat polling and confirm dialogs.

---

## Table of contents

1. [Feature overview](#feature-overview)
2. [Technology stack](#technology-stack)
3. [Prerequisites](#prerequisites)
4. [Quick start](#quick-start)
5. [Configuration](#configuration)
6. [Demo accounts](#demo-accounts)
7. [Module guide](#module-guide)
8. [Security model](#security-model)
9. [Project structure](#project-structure)
10. [Database scripts](#database-scripts)
11. [Testing the application](#testing-the-application)
12. [Troubleshooting](#troubleshooting)

---

## Feature overview

| Area | What it does |
| --- | --- |
| Authentication | Registration with role choice, email + password login, BCrypt hashing, remember-me, forgot/reset password with single-use DB tokens, logout. |
| Profiles | Separate student and alumni profile editors, profile photo upload, education and experience records, skills, bio, links, profile-completion score. |
| Alumni directory | Search by name, company, job title or skill; filter by department, graduation year and company; send connection requests. |
| Student directory | Alumni can browse students by department, skills and graduation year. |
| Connections | Send, accept, reject and remove connections; pending request inbox; connection state reflected across the app. |
| Mentorship | Students receive rule-based mentor recommendations with an explainable score, send mentorship requests with a message, alumni accept/reject/complete requests. |
| Messaging | Authorised one-to-one conversations stored in the database, inbox with unread counts, live polling on the conversation view. |
| Forum | Create posts, comment, like (AJAX), delete own content, report posts for moderation. |
| Jobs & internships | Alumni post opportunities, students apply with a resume upload and cover note, posters track applications and update statuses. |
| Events | Alumni and admins create events, students and alumni register/cancel, capacity tracking, attendee lists. |
| Notifications | In-app notifications for connection, mentorship, message, job and event activity; unread badge and mark-as-read. |
| Admin | Dashboard statistics, user search/filter, activate/deactivate accounts, verify alumni, manage events, moderate jobs and forum content, resolve reports, inspect activity logs. |
| Settings | Change password with current-password verification and live password-strength feedback. |

---

## Technology stack

- **Language / runtime:** Java 25 (LTS)
- **Framework:** Spring Boot 3.5.16 (Web MVC, Validation, Security, Data JPA)
- **Persistence:** Hibernate 6 / MySQL 8 (`mysql-connector-j`)
- **Templates:** Thymeleaf + Thymeleaf Spring Security extras
- **Frontend:** Bootstrap 5.3, Bootstrap Icons, Google Fonts (Inter), custom CSS design system, vanilla JS
- **Build:** Maven 3.9+
- **Testing:** JUnit 5, Spring Boot Test, Spring Security Test, Mockito, H2 (test profile)
- **Utilities:** Lombok, Spring Boot DevTools (development only)

---

## Prerequisites

- JDK 25 (`java -version` must report 25)
- Maven 3.9+ (or use the Maven wrapper / a local Maven install)
- MySQL 8.x running locally
- A modern browser

---

## Quick start

### 1. Create the database

```sql
CREATE DATABASE alumniconnect_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;
```

You can run the full scripts instead if you prefer a pre-built schema:

```bash
mysql -u root -p < database/schema.sql
mysql -u root -p alumniconnect_db < database/sample-data.sql
```

### 2. Configure the connection

The application reads credentials from environment variables, with development-friendly defaults:

| Variable | Default | Purpose |
| --- | --- | --- |
| `DB_URL` | `jdbc:mysql://localhost:3306/alumniconnect_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&characterEncoding=UTF-8` | JDBC URL |
| `DB_USERNAME` | `root` | Database user |
| `DB_PASSWORD` | *(empty)* | Database password |
| `SERVER_PORT` | `8080` | HTTP port |
| `UPLOAD_DIR` | `uploads` | Root folder for photos and resumes |
| `SEED_DEMO_DATA` | `true` | Seed sample users/content on first start |
| `DEMO_PASSWORD` | `Demo@12345` | Password for every seeded account |
| `ADMIN_EMAIL` | `admin@alumniconnect.edu` | Seeded administrator email |
| `ADMIN_PASSWORD` | *(falls back to `DEMO_PASSWORD`)* | Seeded administrator password |
| `RESET_LINK_IN_UI` | `true` | Show password-reset links in the UI (development only) |
| `JPA_DDL_AUTO` | `update` | Hibernate schema strategy |

For example, on PowerShell:

```powershell
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "your-password"
```

### 3. Run the application

```bash
mvn spring-boot:run
```

or build a runnable jar:

```bash
mvn -DskipTests package
java -jar target/alumniconnect.jar
```

Open <http://localhost:8080>.

On first start the schema is created by Hibernate and `DataSeeder` inserts realistic sample data
(users, profiles, connections, mentorship requests, posts, jobs, applications, events, messages and
notifications). Seeding is skipped automatically when the `users` table already contains rows.

---

## Demo accounts

All seeded accounts use the password **`Demo@12345`** unless `DEMO_PASSWORD` is overridden.

| Role | Email |
| --- | --- |
| Admin | `admin@alumniconnect.edu` |
| Alumni | `arjun.mehta@alumni.edu` |
| Alumni | `priya.sharma@alumni.edu` |
| Alumni | `rohan.iyer@alumni.edu` |
| Alumni | `sneha.kulkarni@alumni.edu` |
| Student | `aarav.gupta@student.edu` |
| Student | `diya.patel@student.edu` |
| Student | `kabir.singh@student.edu` |

The admin password can be overridden with `ADMIN_PASSWORD`; if it is not set the demo password is
used and a warning is logged at startup.

> These credentials exist for evaluation only. Change the admin password and disable
> `SEED_DEMO_DATA` before exposing the application to anyone else.

---

## Module guide

### Public pages

- `/` — marketing landing page with platform highlights and demo credentials.
- `/login`, `/register` — authentication. Registration enforces a role choice (student or alumni),
  password confirmation and server-side validation.
- `/forgot-password`, `/reset-password` — token-based reset flow. In development the reset link is
  displayed on the page; in production it would be emailed.

### Student experience

- `/student/dashboard` — profile completion, recommended mentors, open jobs, upcoming events,
  pending connections and recent forum activity.
- `/directory` — searchable alumni directory with department, graduation-year and company filters.
- `/mentorship` — ranked mentor matches with an explanation of every score, plus request history.
- `/jobs`, `/jobs/{id}`, `/jobs/my-applications` — browse and apply for opportunities.
- `/events`, `/events/{id}` — browse, register and cancel registrations.
- `/forum` — discussion feed with likes, comments and reporting.

### Alumni experience

- `/alumni/dashboard` — profile completion, pending connection requests, mentorship requests,
  posted jobs, applicant pipeline and event registrations.
- `/students` — student directory.
- `/connections` — accepted, incoming and outgoing connections.
- `/jobs/new`, `/jobs/{id}/edit`, `/jobs/{id}/applications` — publish and manage opportunities and
  move applicants through `APPLIED → UNDER_REVIEW → SHORTLISTED → ACCEPTED / REJECTED`.
- `/events/new` — create events (administrators can also create events).
- `/mentorship` — manage incoming requests and complete mentorships.

### Shared authenticated pages

- `/profile/{id}` — read-only profile with role-aware details, education, experience and actions.
- `/profile/edit` — routes to the correct editor for the signed-in role.
- `/messages` and `/messages/{userId}` — inbox and conversation view.
- `/notifications` — full notification list.
- `/settings` — account summary, profile strength, password change.
- `/connections`, `/mentorship`, `/forum`, `/jobs`, `/events` — available to every signed-in role,
  with role-appropriate actions.

### Administration

- `/admin/dashboard` — platform statistics, pending alumni verifications, open reports, recent users
  and activity breakdown.
- `/admin/users` — search and filter users by role and status; activate/deactivate and verify alumni.
- `/admin/events` — create, edit, delete events and inspect registrations.
- `/admin/jobs` — close/reopen or delete postings.
- `/admin/posts` — search and remove forum posts and individual comments.
- `/admin/reports` — resolve or dismiss community reports.
- `/admin/activity` — chronological engagement log with weekly counts and activity mix.

---

## Security model

- **Password hashing:** BCrypt with strength 12. Plain-text passwords are never stored or logged.
- **Authentication:** Spring Security form login using `email` and `password`; session fixation
  protection and a 45-minute session timeout.
- **Authorisation:** URL-level rules (`/admin/**` → `ADMIN`, `/student/**` → `STUDENT`,
  `/alumni/**` → `ALUMNI`) plus ownership checks inside services for messages, applications,
  profiles and content deletion.
- **CSRF:** enabled for all state-changing requests; Thymeleaf injects the token into every form and
  the JavaScript reads the `_csrf` meta tags for AJAX calls.
- **Validation:** Jakarta Bean Validation on every form DTO, with server-side re-checks for
  uniqueness, capacity, ownership and state transitions.
- **XSS:** all dynamic text is rendered with `th:text` (auto-escaped). User HTML is never inserted
  with `th:utext`.
- **File uploads:** photos limited to 3 MB and resumes to 5 MB, extension and content-type checks,
  randomised filenames, files stored outside the classpath. Resume downloads are authorised: only
  the applicant, the posting alumni and administrators can fetch a resume.
- **Password reset:** random 256-bit tokens stored hashed in the database with an expiry window and
  single use.
- **Headers:** frame options `SAMEORIGIN`, same-origin referrer policy, HTTP-only session cookie.

---

## Project structure

```
alumniconnect/
├── pom.xml
├── README.md
├── database/
│   ├── schema.sql
│   └── sample-data.sql
├── docs/
│   └── architecture.md
├── src/main/java/com/alumniconnect/
│   ├── AlumniConnectApplication.java
│   ├── config/          # Security, data seeding
│   ├── controller/      # MVC controllers + REST endpoints
│   ├── dto/             # Form objects and view models
│   ├── entity/          # JPA entities and enums
│   ├── exception/       # Business exceptions and global handler
│   ├── repository/      # Spring Data repositories
│   ├── security/        # UserDetails, success handler
│   ├── service/         # Business logic and authorisation
│   └── util/            # Small helpers
├── src/main/resources/
│   ├── application.properties
│   ├── static/css/app.css
│   ├── static/js/app.js
│   └── templates/       # Thymeleaf pages and layout fragments
├── src/test/java/com/alumniconnect/
│   ├── AuthSecurityTests.java — role-based URL access control
│   └── WorkflowTests.java — end-to-end controller integration tests
```

---

## Database scripts

- `database/schema.sql` — complete MySQL DDL for every table, index and foreign key. Generated from the
  Hibernate mappings and also available as `database/schema_dynamic.sql` (auto-dumped from the running
  instance).
- `database/sample-data.sql` — optional SQL sample rows (a small subset mirroring the seeder) for
  reviewers who prefer to inspect the database directly. Also available as
  `database/sample_data_dynamic.sql` (auto-dumped from the running instance).

The application uses `spring.jpa.hibernate.ddl-auto=update` by default so it can create the schema
itself. For a controlled deployment, run `schema.sql` once and set `JPA_DDL_AUTO=validate`.

---

## Testing the application

### Automated tests

```bash
mvn test
```

The test suite covers:

- registration validation and duplicate-email handling,
- BCrypt password encoding and login,
- role-based access rules (student / alumni / admin),
- connection request state transitions,
- mentorship scoring and request/accept/complete flows,
- job application ownership and status transitions (`APPLIED → UNDER_REVIEW → SHORTLISTED → ACCEPTED / REJECTED`),
- event capacity and duplicate registration,
- notification read state,
- controller layer smoke tests (CRUD for jobs, events, forum, messaging, profiles, admin actions).

Tests run against an in-memory H2 database in MySQL compatibility mode, so MySQL does not need to be
running for `mvn test`.

The test classes are:

- `AuthSecurityTests.java` — role-based URL access control
- `WorkflowTests.java` — end-to-end controller integration tests covering the full CRUD and state-transition
  lifecycle for jobs, events, forum, messaging, profiles and admin actions

### Manual smoke test

1. Start MySQL and the application.
2. Sign in as a student (`aarav.gupta@student.edu` / `Demo@12345`).
3. Open **Mentorship**, review the ranked mentors and send a request.
4. Open **Alumni directory**, filter by department, and send a connection request.
5. Sign in as the target alumni (`arjun.mehta@alumni.edu`) and accept the request and mentorship.
6. Post in the forum, like a post, comment, then report another user's post.
7. Create a job as alumni, sign in as the student, upload a resume and apply, then review the
   application as the alumni and change its status.
8. Register for an event and confirm the attendee count changes.
9. Sign in as the administrator and resolve the report, verify an alumnus, and deactivate a user.
10. Check notifications for each actor.

---

## Troubleshooting

| Symptom | Fix |
| --- | --- |
| `Access denied for user 'root'@'localhost'` | Set `DB_USERNAME` / `DB_PASSWORD` to valid MySQL credentials. |
| `Unknown database 'alumniconnect_db'` | Create the database first, or set `DB_URL` to an existing schema. |
| Port 8080 already in use | Set `SERVER_PORT` to another port. |
| Uploaded files not visible | Ensure the process can write to `UPLOAD_DIR`; the default is `./uploads`. |
| Demo data missing | Delete the schema or set `SEED_DEMO_DATA=true`; seeding only runs on an empty `users` table. |
| Remember-me cookie not working | Set `REMEMBER_ME_KEY` to a non-default value; the default is for development only. |
| `Password reset link not shown` | Set `RESET_LINK_IN_UI=true` (development only). In production set `false` and configure email delivery. |

---

## Documentation

- [`docs/architecture.md`](docs/architecture.md) — layered architecture, entity relationships,
  request flow, security decisions and the mentorship scoring algorithm.
