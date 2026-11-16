# Prayer Book API

Java Spring Boot REST API for a prayer book application. The API manages users,
prayers, and prayer likes, and is deployable to Railway or another platform that
provides a Java runtime and MySQL database.

## Technology Stack

- Java 17 source compatibility
- Spring Boot 4.1.0
- Spring Web MVC for REST endpoints
- Spring Data JPA and Hibernate for persistence
- MySQL for production and H2 for the development/test profile
- Spring Security, BCrypt password hashing, and CORS configuration
- Maven Wrapper for builds and tests
- Lombok for entity and DTO boilerplate

## Project Architecture

The application follows a layered architecture. Requests enter through REST
controllers, business operations are handled by services, and repositories
provide the persistence boundary. DTOs prevent API contracts from depending
directly on most entity details.

```mermaid
flowchart LR
	Client[Web client] --> Security[Security and CORS]
	Security --> Controllers[REST controllers]
	Controllers --> Services[Service layer]
	Services --> Mappers[DTO mappers]
	Services --> Repositories[Spring Data repositories]
	Repositories --> JPA[JPA entities]
	JPA --> Database[(MySQL production\nH2 development/test)]
	Services --> Logging[Logging aspect]
```

### Package Responsibilities

| Package | Responsibility |
| --- | --- |
| `controller` | HTTP routes, request validation, status codes, and response bodies |
| `Service` | User, prayer, and like business operations |
| `Repo` | Spring Data JPA repositories and database queries |
| `utility` | JPA entities such as `User`, `Prayer`, and `LikedPrayer` |
| `dto` | Request and response models exposed by the API |
| `mapper` | Conversion between entities and DTOs |
| `config` | Spring Security, password encoding, and CORS configuration |
| `aop` | Logging around service-layer calls |

### Data Model

```mermaid
erDiagram
	USER ||--o{ LIKED_PRAYER : creates
	PRAYER ||--o{ LIKED_PRAYER : receives
	BOOK ||--o{ BOOK_PAGE : contains
	USER ||--o{ BOOKMARK : creates
	BOOK_PAGE ||--o{ BOOKMARK : identifies

	USER {
		long id PK
		string username
		string password
	}
	PRAYER {
		long number PK
		string name
		text content
	}
	LIKED_PRAYER {
		long id PK
		long user_id FK
		long prayer_id FK
	}
	BOOK {
		long id PK
		string title
		string publication_status
	}
	BOOK_PAGE {
		long id PK
		long book_id FK
		int page_number
		text content
	}
	BOOKMARK {
		long id PK
		long user_id FK
		long book_page_id FK
		timestamp created_at
	}
```

## API Reference

JSON request and response bodies are used unless otherwise noted. Prayer reads
and account registration/login are public; other operations may require
authentication as described below.

The interactive API reference is available at `http://localhost:8080/swagger-ui/index.html`;
the generated OpenAPI document is at `/v3/api-docs`. Swagger UI is public, and
the **Authorize** button accepts a JWT bearer access token for protected
operations. Paginated endpoints return a stable JSON shape with `content` and a
`page` object containing `size`, `number`, `totalElements`, and `totalPages`.

### Prayers

| Method | Path | Description |
| --- | --- | --- |
| `POST` | `/prayer` | Create a prayer |
| `GET` | `/prayer?page=0&size=10` | Return a page of prayers ordered by like count |
| `GET` | `/prayer/{id}` | Return one prayer |
| `GET` | `/prayer/names` | Return only the names of all prayers |
| `GET` | `/prayer/search?query=morning` | Search prayer names |
| `GET` | `/prayerList?page=0&size=10` | Backward-compatible alias for the paginated prayer list |
| `PUT` | `/prayer/{id}` | Update a prayer |
| `DELETE` | `/prayer/{id}` | Delete a prayer |

Example response from `GET /prayer/names`:

```json
[
	{"number": 1, "name": "Morning Prayer"},
	{"number": 2, "name": "Evening Prayer"}
]
```

Use the returned `number` to fetch the selected prayer with `GET /prayer/{id}`.

### Books, pages, and bookmarks

Books are a shared catalog curated by administrators. Public catalog and page
reads return only `PUBLISHED` books; drafts are not publicly addressable. Page
content is stored as Markdown text. A frontend should use one shared renderer,
disable raw HTML, and sanitize generated HTML if rendering plugins can emit it.
Only ingest content Praybook may distribute, and preserve its source, license,
and attribution in the book metadata. The supported authoring subset is headings,
paragraphs, emphasis, lists, and block quotes; use a blank line between paragraphs
and Markdown's two trailing spaces when a deliberate line break is needed.

| Method | Path | Description |
| --- | --- | --- |
| `GET` | `/api/v1/books?page=0&size=20&query=morning` | Search published books by title or author |
| `GET` | `/api/v1/books/{bookId}` | Get published book metadata |
| `GET` | `/api/v1/books/{bookId}/pages?page=0&size=50` | List published page numbers in order |
| `GET` | `/api/v1/books/{bookId}/pages/{pageNumber}` | Read page content and previous/next page numbers |
| `GET` | `/api/v1/admin/books?page=0&size=20` | List all books, including drafts (admin) |
| `GET` | `/api/v1/admin/books/{bookId}` | Get book metadata, including drafts (admin) |
| `POST` | `/api/v1/admin/books` | Create a book (admin; defaults to `DRAFT`) |
| `PUT` | `/api/v1/admin/books/{bookId}` | Update metadata or publication status (admin) |
| `DELETE` | `/api/v1/admin/books/{bookId}` | Delete book, pages, and bookmarks (admin) |
| `GET` | `/api/v1/admin/books/{bookId}/pages/{pageNumber}` | Read a page from a draft or published book (admin) |
| `POST` | `/api/v1/admin/books/{bookId}/pages` | Add a page (admin) |
| `PUT` | `/api/v1/admin/books/{bookId}/pages/{pageNumber}` | Update page content or number (admin) |
| `DELETE` | `/api/v1/admin/books/{bookId}/pages/{pageNumber}` | Delete page and its bookmarks (admin) |
| `GET` | `/api/v1/users/me/bookmarks?page=0&size=20` | List the signed-in user's bookmarks |
| `POST` | `/api/v1/users/me/bookmarks/{bookId}/pages/{pageNumber}` | Bookmark a published page (login required) |
| `DELETE` | `/api/v1/users/me/bookmarks/{bookId}/pages/{pageNumber}` | Remove the signed-in user's bookmark |

Create a book with a request such as:

```json
{
  "title": "Example prayer book",
  "author": "Author name",
  "description": "A short description",
  "language": "en",
  "source": "Source URL or publication",
  "license": "Public domain",
  "attribution": "Attribution details",
  "publicationStatus": "DRAFT"
}
```

Add page text as Markdown using `{"pageNumber":1,"content":"## Opening\\n\\nPrayer text."}`.
Bookmark requests derive account identity from the bearer token; clients cannot
choose a user ID. Book/page and bookmark listings are paginated (maximum 100).

### Shared Tsok prayer sequences

Creating a Tsok requires signing in, and each account can own at most three.
Anyone with its share URL can view the prayer sequence without signing in.
Creation returns a separate management token; keep it private because it allows
editing or deleting that Tsok. Only the share-token and management-token hashes
are stored.

| Method | Path | Description |
| --- | --- | --- |
| `POST` | `/api/v1/tsoks` | Create a Tsok from 1–100 ordered prayer IDs (login required; max 3 per account) |
| `GET` | `/api/v1/tsoks/{shareToken}` | Read the shared prayers in their saved order |
| `PUT` | `/api/v1/tsoks/{shareToken}` | Replace the name or ordered prayers; send `X-Tsok-Manage-Token` |
| `DELETE` | `/api/v1/tsoks/{shareToken}` | Delete the Tsok; send `X-Tsok-Manage-Token` |
| `POST` | `/api/v1/tsoks/{shareToken}/participants` | Start an anonymous participant session |
| `GET` | `/api/v1/tsoks/{shareToken}/progress` | Read progress; send `X-Tsok-Participant-Token` |
| `PUT` | `/api/v1/tsoks/{shareToken}/progress` | Save a 0-based next-prayer position; `prayers.length` means complete |
| `POST` | `/api/v1/tsoks/{shareToken}/likes/{prayerId}` | Like a prayer in this Tsok with the participant token |

Participant tokens keep progress and likes separate for each guest, without a
user account. Store the participant token in the browser if progress should
survive reloads; losing it means that guest's saved position cannot be recovered.
Tsok likes are anonymous and scoped to that participant/Tsok; they do not count
toward account-based global prayer popularity.

Example creation flow (send a bearer access token):

```http
POST /api/v1/tsoks
Authorization: Bearer <accessToken>
Content-Type: application/json

{"name":"Morning practice","prayerIds":[12,4,9]}
```

Save the returned `shareUrl` and `manageToken` separately. Anyone with the
share URL can read the sequence without signing in. A guest starts their own resumable session by
calling `POST {shareUrl}/participants`; save its `participantToken` in that
browser and send it as `X-Tsok-Participant-Token` when reading or updating
`{shareUrl}/progress`. Update or delete the Tsok only with
`X-Tsok-Manage-Token`; never put that token in the share URL.

### Users

| Method | Path | Required input | Output / access |
| --- | --- | --- | --- |
| `POST` | `/api/v1/auth/signup` | JSON: username, firstName, lastName, password; email optional | `201` profile; public |
| `POST` | `/api/v1/auth/login` | JSON: username, password | `200` token pair and profile; public |
| `POST` | `/api/v1/auth/refresh` | JSON: refreshToken | `200` rotated token pair; public |
| `POST` | `/api/v1/auth/logout` | JSON: refreshToken | `204`; public |
| `GET` | `/api/v1/users/me` | Bearer access token | `200` own profile |
| `PUT` | `/api/v1/users/me` | Bearer token and JSON: username, firstName, lastName; email optional | `200` updated profile |
| `PATCH` | `/api/v1/users/me/password` | Bearer token and JSON: currentPassword, newPassword | `204`; revokes refresh tokens |
| `DELETE` | `/api/v1/users/me` | Bearer access token | `204`; deletes own account |
| `GET` | `/api/v1/users?page=0&size=20` | Admin bearer token; optional page/size | `200` page of profiles |
| `GET` | `/api/v1/admin/users/{id}` | Admin bearer token and user ID | `200` profile |
| `PUT` | `/api/v1/admin/users/{id}` | Admin token, user ID, and profile JSON | `200` updated profile |
| `DELETE` | `/api/v1/admin/users/{id}` | Admin token and user ID | `204` |

Account operations use `/api/v1/users/me` so callers cannot select another
account by ID. User-ID operations are kept only for administrators under
`/api/v1/admin/users/{id}`. Signup is available only at `/api/v1/auth/signup`;
the duplicate `/api/v1/users` and legacy `/user`, `/signup`, and `/login`
aliases have been removed. The server always assigns non-admin access and stores
only a BCrypt password hash. Registration returns `201`; duplicate usernames
or emails return `409`.

Signup request:

```json
{"username":"sangha","email":"user@example.com","firstName":"Tenzin","lastName":"Dolkar","password":"at-least-8-characters"}
```

Profile response (password is never returned):

```json
{"id":42,"username":"sangha","email":"user@example.com","firstName":"Tenzin","lastName":"Dolkar"}
```

Login request and response shape:

```json
{"username":"sangha","password":"at-least-8-characters"}
```

```json
{"tokenType":"Bearer","accessToken":"<access-token>","refreshToken":"<refresh-token>","expiresIn":900,"user":{"id":42,"username":"sangha","email":"user@example.com","firstName":"Tenzin","lastName":"Dolkar"}}
```

To update a profile, send `PUT /api/v1/users/me` with the same profile fields
except `password`. To change a password, send
`{"currentPassword":"old-password","newPassword":"new-password"}` to
`PATCH /api/v1/users/me/password`.

Protected endpoints use stateless bearer access tokens. Send the login
`accessToken` as `Authorization: Bearer <accessToken>`. Access tokens expire
after 15 minutes by default. Keep the opaque refresh token private and send it
to `/api/v1/auth/refresh` after access-token expiry; each refresh invalidates
the previous refresh token and returns a replacement pair. Logout revokes the
provided refresh token. Refresh-token hashes, not raw refresh tokens, are stored
in the database. `/api/v1/users/me` is the preferred way for a client to access
its own account. The user collection is admin-only. User list pagination uses
zero-based pages and a page size from 1 to 100.

Set `JWT_SECRET` to a Base64-encoded random key of at least 32 bytes before
starting the application. Access/refresh token lifetimes can be configured with
`JWT_ACCESS_TOKEN_TTL_MS` and `JWT_REFRESH_TOKEN_TTL_MS`; the defaults are 15
minutes and 7 days. Admin privileges are never accepted during public
registration and must be provisioned through a trusted administrative process.

### One-time admin provisioning

There is deliberately no public admin-signup endpoint. To provision the first
admin, first apply
`src/main/resources/db/manual/remove_legacy_user_name_unique_indexes.sql` if
upgrading an existing database, then build and run the application once in
non-web mode with bootstrap enabled. The bootstrap refuses to run if an admin
already exists, requires at least 16 password characters (maximum 72 UTF-8
bytes for BCrypt), and stores only its BCrypt hash.

```bash
./mvnw package
printf 'Admin username: '; read -r ADMIN_BOOTSTRAP_USERNAME
printf 'First name: '; read -r ADMIN_BOOTSTRAP_FIRST_NAME
printf 'Last name: '; read -r ADMIN_BOOTSTRAP_LAST_NAME
printf 'Admin password (16+ characters, max 72 UTF-8 bytes): '
trap 'stty echo; unset ADMIN_BOOTSTRAP_USERNAME ADMIN_BOOTSTRAP_FIRST_NAME ADMIN_BOOTSTRAP_LAST_NAME ADMIN_BOOTSTRAP_PASSWORD' EXIT
stty -echo
read -r ADMIN_BOOTSTRAP_PASSWORD
stty echo
printf '\n'
export ADMIN_BOOTSTRAP_USERNAME ADMIN_BOOTSTRAP_FIRST_NAME ADMIN_BOOTSTRAP_LAST_NAME ADMIN_BOOTSTRAP_PASSWORD
java -jar target/demo-0.0.1-SNAPSHOT.jar \
  --app.admin.bootstrap.enabled=true \
  --spring.main.web-application-type=none
```

Run this command against the intended database with normal application startup
disabled. Do not set `app.admin.bootstrap.enabled=true` for a web deployment or
store the bootstrap password in source control or `.env`. The ordinary signup
API always creates non-admin accounts.

For local VS Code launches, create the ignored `.env` file once:

```bash
printf 'JWT_SECRET=%s\n' "$(openssl rand -base64 32)" > .env
```

Spring imports this file automatically, and VS Code launch configurations also
load it. Keep the key private and stable between restarts; changing it invalidates
issued access tokens. Production deployments should set `JWT_SECRET` in their
environment or secret manager instead of relying on a local `.env` file.

Login returns `tokenType`, `accessToken`, `refreshToken`, `expiresIn` (seconds),
and the user profile. Refresh accepts `{"refreshToken":"..."}` and returns a
new token pair in the same format. Send access tokens as bearer credentials:

```http
Authorization: Bearer <accessToken>
```

### Likes

| Method | Path | Description |
| --- | --- | --- |
| `POST` | `/api/v1/users/me/likes/{prayerId}` | Like a prayer as the authenticated user |
| `PUT` | `/api/v1/users/me/likes/{prayerId}` | Idempotently ensure the current user likes a prayer |
| `DELETE` | `/api/v1/users/me/likes/{prayerId}` | Remove the current user's like |
| `GET` | `/api/v1/users/me/likes` | Return the authenticated user's liked prayer IDs |
| `GET` | `/api/v1/users/me/likes/prayers` | Return the authenticated user's liked prayer summaries |
| `GET` | `/liked/top-liked` | Return the ten most-liked prayers with like counts |

Like-management routes require a bearer access token. The user is always derived
from the token; the API does not accept a user ID for private like operations.

Page requests use zero-based `page` values and accept `size` from 1 to 100.
Prayer creation ignores any client-supplied `number`; IDs are generated by the
server and returned in the response with a `Location` header. The `POST` like
returns `201 Created` for a new like and `200 OK` if it already exists; `PUT`
returns `204 No Content`. Missing prayer or user IDs return `404 Not Found`.

## Running Locally

### Prerequisites

- JDK 17 or later
- MySQL for the default production profile, or use the development profile with H2
- A database named `Prayer` when using MySQL

From the `demo` directory:

```bash
./mvnw spring-boot:run
```

The API starts on `http://localhost:8080` by default. To use the development
profile with the embedded H2 database:

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

Build the project:

```bash
./mvnw clean package
```

Run tests:

```bash
./mvnw test
```

## Configuration

Configuration is stored in `demo/src/main/resources`:

- `application.properties` defines shared defaults and uses `prod` as the default profile.
- `application-dev.properties` uses a disposable in-memory H2 database and verbose logging.
- `application-test.properties` uses a dedicated in-memory H2 database for tests.
- `application-prod.properties` uses MySQL, Flyway migrations, and environment variables.

All Spring integration tests inherit a test configuration that pins the JDBC URL
to `jdbc:h2:mem:praybook-test` and verifies that URL before the application
context starts. Tests create/drop their schema with Hibernate and never use the
production MySQL database. The test profile is also selected explicitly rather
than relying on the application's default profile.

Production schema changes are managed by Flyway under
`src/main/resources/db/migration` and Hibernate runs in `validate` mode; do not
use Hibernate `update` to change the production schema. `V1__baseline_schema.sql`
creates the original schema for a new database; subsequent migrations such as
`V2__create_books_pages_and_bookmarks.sql` add newer features. On the first
startup against an existing non-empty database, Flyway baselines it at version 1,
skips V1, and applies later migrations; Hibernate then validates the existing
schema against the application and startup fails if required tables or columns
are missing. Back up the database and verify the current schema before deploying
this change. Resolve any validation errors with a reviewed, forward-only migration
rather than changing data manually or enabling schema update. Development and test
profiles intentionally disable Flyway and use disposable Hibernate-managed H2
schemas.

Production database settings can be supplied with:

```bash
export DB_URL='jdbc:mysql://localhost:3306/Prayer?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC'
export DB_USERNAME='root'
export DB_PASSWORD='your-password'
export PORT=8080
```

If upgrading a database created by an older version, apply
`src/main/resources/db/manual/remove_legacy_user_name_unique_indexes.sql` once. It drops
the legacy unique indexes on `users.first_name` and `users.last_name`; those
fields are not unique, while username and email are checked during registration.

The application also allows the configured local development origins and the
deployed frontend origin `https://prayer-frontend-eight.vercel.app` through CORS.

## Deployment

The repository contains the Maven project under `demo`, so a deployment service
should use `demo` as the working directory and run:

```bash
./mvnw spring-boot:run
```

For a packaged deployment, build with `./mvnw clean package` and run the generated
JAR from `demo/target`. Set `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, and `PORT` in
the deployment environment rather than committing credentials.

## Repository Layout

```text
Praybook/
├── README.md
└── demo/
	├── pom.xml
	├── mvnw
	└── src/
		├── main/java/com/prayer/demo/
		│   ├── aop/
		│   ├── config/
		│   ├── controller/
		│   ├── dto/
		│   ├── mapper/
		│   ├── Repo/
		│   ├── Service/
		│   └── utility/
		└── test/java/com/prayer/demo/
```

## Security Notes

Passwords are encoded with BCrypt before persistence. CSRF is disabled because
the application exposes a stateless REST API. Prayer reads, the top-liked
endpoint, account registration, login, refresh, and logout are public. Other
user-specific operations, including likes and bookmarks, require a valid access
token and use the authenticated account rather than a caller-supplied user ID.
Creating, updating, or deleting prayers, books, or book pages and listing users
require an admin account. Public book reads include published books only.
