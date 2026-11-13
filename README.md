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
```

## API Reference

JSON request and response bodies are used unless otherwise noted. Prayer reads
and account registration/login are public; other operations may require
authentication as described below.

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

### Users

| Method | Path | Description |
| --- | --- | --- |
| `POST` | `/api/v1/users` | Register a user |
| `POST` | `/api/v1/auth/signup` | Register a user (also available at `/signup`) |
| `GET` | `/api/v1/users/me` | Return the authenticated user's profile |
| `PUT` | `/api/v1/users/me` | Replace the authenticated user's profile |
| `PATCH` | `/api/v1/users/me/password` | Change the authenticated user's password |
| `DELETE` | `/api/v1/users/me` | Delete the authenticated user's account |
| `GET` | `/api/v1/users/{id}` | Return a user (self or admin) |
| `PUT` | `/api/v1/users/{id}` | Replace a user's profile (self or admin) |
| `DELETE` | `/api/v1/users/{id}` | Delete a user (self or admin) |
| `GET` | `/api/v1/users?page=0&size=20` | List users (admin only) |
| `POST` | `/api/v1/auth/login` | Log in and issue access/refresh tokens |
| `POST` | `/api/v1/auth/refresh` | Rotate refresh token and issue a new access token |
| `POST` | `/api/v1/auth/logout` | Revoke the supplied refresh token |

The previous `/user` and `/login` paths remain as aliases. Signup accepts
`username`, optional `email`, `firstName`, `lastName`, and `password`; the server
always assigns non-admin access and stores only a BCrypt password hash. Profile
updates cannot change passwords or privileges. Registration returns `201` with
a `Location` header; duplicate usernames/emails return `409`, missing accounts
return `404`, and invalid credentials return `401`.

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
| `POST` | `/liked/{userId}/{prayerId}` | Like a prayer |
| `PUT` | `/liked/{userId}/{prayerId}` | Idempotently ensure a prayer is liked |
| `DELETE` | `/liked/{userId}/{prayerId}` | Remove a like |
| `GET` | `/liked/{userId}` | Return prayer IDs liked by a user |
| `GET` | `/liked/{userId}/prayers` | Return liked prayer summaries |
| `GET` | `/liked/top-liked` | Return the ten most-liked prayers with like counts |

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

- `application.properties` selects the active profile and defines shared defaults.
- `application-dev.properties` uses an in-memory H2 database and verbose logging.
- `application-prod.properties` uses MySQL and environment variables.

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
user-specific operations require a valid access token. Creating, updating, or
deleting prayers and listing users require an admin account.
