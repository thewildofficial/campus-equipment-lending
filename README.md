# Campus Equipment Lending

Spring Boot Lab 03. A REST API for campus lending desks (`LendingDeskProfile`) and the individual
equipment units each desk manages (`EquipmentItem`), stored in PostgreSQL through JPA.

**Stack:** Java 17+, Spring Boot 4.1.4, Spring Data JPA (Hibernate), PostgreSQL, Maven wrapper.

## Setup

You need JDK 17 or newer and a running PostgreSQL server.

**1. Create the database.** Run this in `psql` as a superuser:

```sql
CREATE USER campus_lending WITH PASSWORD 'choose-a-local-password';
CREATE DATABASE campus_equipment_lending OWNER campus_lending;
```

**2. Start the application.** It creates its tables on first start and keeps existing rows after that
(`spring.jpa.hibernate.ddl-auto=update`).

```bash
export DB_PASSWORD='choose-a-local-password'
./mvnw spring-boot:run
```

| Variable | Default |
|---|---|
| `DB_PASSWORD` | none, must be set; no password is committed |
| `DB_USERNAME` | `campus_lending` |
| `DB_URL` | `jdbc:postgresql://localhost:5432/campus_equipment_lending` |
| `SERVER_PORT` | `8080` |

## Endpoints

| HTTP | Path | Java method | Success | Errors |
|---|---|---|---|---|
| POST | `/api/profiles` | `create` | 201 | 400, 409 |
| GET | `/api/profiles` | `findAll` | 200 | 400 |
| GET | `/api/profiles/{id}` | `findById` | 200 | 400, 404 |
| PUT | `/api/profiles/{id}` | `replace` | 200 | 400, 404, 409 |
| PATCH | `/api/profiles/{id}` | `patch` | 200 | 400, 404, 409 |
| GET | `/api/profiles/search?tag=` | `searchByTag` | 200 | 400 |
| POST | `/api/listings` | `create` | 201 | 400, 404 (owner) |
| GET | `/api/listings` | `findAll` | 200 | 400 |
| GET | `/api/listings/{id}` | `findById` | 200 | 400, 404 |
| PUT | `/api/listings/{id}` | `replace` | 200 | 400, 404, 409 |
| PATCH | `/api/listings/{id}` | `patch` | 200 | 400, 404, 409 |
| GET | `/api/listings/search?tag=` | `searchByTag` | 200 | 400 |
| GET | `/api/listings/by-owner/{ownerId}` | `findByOwnerId` | 200 | 400, 404 |

POST returns a `Location` header. All five collection routes accept `page` (zero-based, default 0)
and `size` (1 to 100, default 10). Search requires a nonblank tag of at most 40 characters after
trimming. IDs must be positive. An unknown owner returns 404.

The database filters by tag or owner, sorts by ascending ID and returns one page.
For example, `GET /api/listings/search?tag=camera&page=1&size=2` with one matching item returns

```json
{"content":[],"page":1,"size":2,"totalElements":1,"totalPages":1,"first":false,"last":true}
```

With no matches, both totals are zero and both flags are true.

### Example: the lab walkthrough

```bash
curl -X POST localhost:8080/api/profiles -H 'Content-Type: application/json' -d '{
  "name": "Media Lab Lending Desk", "email": "media-desk@example.test",
  "description": "Camera and audio equipment", "tags": ["media"]}'
# 201 {"id":1,"name":"Media Lab Lending Desk","email":"media-desk@example.test",
#      "description":"Camera and audio equipment","tags":["media"]}

# Use the id returned above as ownerId
curl -X POST localhost:8080/api/listings -H 'Content-Type: application/json' -d '{
  "name": "Camera CAM-014", "description": "Mirrorless camera kit with battery and bag",
  "tags": ["camera"], "ownerId": 1}'
# 201 {"id":1,"name":"Camera CAM-014","description":"Mirrorless camera kit with battery and bag",
#      "tags":["camera"],"ownerId":1}

curl 'localhost:8080/api/profiles/search?tag=MEDIA'     # 200, the desk
curl 'localhost:8080/api/listings/search?tag=camera'    # 200, the camera
curl localhost:8080/api/listings/by-owner/1             # 200, the camera

# Changes the name only
curl -X PATCH localhost:8080/api/profiles/1 -H 'Content-Type: application/json' -d '{"name": "Media Desk"}'
```

## Design decisions

### Fields

| Field | `LendingDeskProfile` | `EquipmentItem` | Rules |
|---|---|---|---|
| `name` | desk name | asset name | 2 to 100 characters after trimming |
| `email` | contact email | | valid email, up to 254 characters, unique ignoring case |
| `description` | equipment summary | description | 5 to 1000 characters after trimming |
| `tags` | supported categories | equipment categories | 0 to 10 tags, each 1 to 40 characters after trimming |
| `ownerId` | | owning desk | must be an existing profile |

Every field is required. Both entities call their categories `tags`, matching the `searchByTag` endpoints.

### DTOs

Each entity has four DTOs. Entities never leave the service layer.

- **`CreateRequest`**: all editable fields. There is no `id`; one sent by the client is ignored.
- **`ReplaceRequest`** (PUT): the full editable state, so a missing field is a 400.
- **`PatchRequest`** (PATCH): every field is optional.
- **`Response`**: the fields above plus `id`. An item shows its owner as `ownerId` only.

### How PATCH handles null

| Body | Result |
|---|---|
| field omitted | the stored value is kept |
| `"field": null` | **400**, nothing changes, because every field is required |
| `"field": value` | the value is validated and stored; `tags` replaces the whole list and `[]` clears it |
| `{}` | 200, nothing changes |

### Tags and emails

- Both are stored in lower case. `Media` is saved as `media`, and duplicates are dropped.
- Search matches a complete tag in any case: `MEDIA` finds `media`, but `med` does not.
- Email uniqueness is checked in the service and by a database constraint, so simultaneous requests
  cannot create duplicates.

### Errors

Validation and malformed requests return 400. Missing records return 404. Duplicate emails
and concurrent updates return 409. The global handler preserves framework statuses such as
405 and 415. Unexpected exceptions are logged and return 500 with `Internal server error`.
Field and parameter errors are keyed by name. Other errors use an empty object.

```json
{"status":400,"message":"Validation failed","path":"/api/listings","errors":{"size":"must be greater than or equal to 1"}}
```

## Verification

```bash
./mvnw test    # in-memory H2, no database setup needed
```

The tests send real HTTP requests to the running application. To run them on PostgreSQL, use a separate
**empty** database, because they delete all data:

```bash
TEST_DB_URL=jdbc:postgresql://localhost:5432/campus_equipment_lending_test \
TEST_DB_USERNAME=campus_lending TEST_DB_PASSWORD='choose-a-local-password' ./mvnw test
```

The Postman collection is `postman/Campus-Equipment-Lending.postman_collection.json`. Import it and run the
whole collection in order, or use `npx newman run postman/*.json`. It can be repeated on the same database.

The HTTP tests cover both modules, all five paginated routes, case-insensitive tag searches,
invalid and partial writes, missing owners, duplicate emails and concurrent requests.
`RestartTests` uses a temporary on-disk H2 database in both runs.
`GlobalExceptionHandlerTests` simulates an unexpected failure and checks the safe response.
