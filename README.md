# Campus Equipment Lending

Spring Boot Lab 02. A REST API for campus lending desks (`LendingDeskProfile`) and the individual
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
| GET | `/api/profiles` | `findAll` | 200 | |
| GET | `/api/profiles/{id}` | `findById` | 200 | 400, 404 |
| PUT | `/api/profiles/{id}` | `replace` | 200 | 400, 404, 409 |
| PATCH | `/api/profiles/{id}` | `patch` | 200 | 400, 404, 409 |
| GET | `/api/profiles/search?tag=` | `searchByTag` | 200 | 400 |
| POST | `/api/listings` | `create` | 201 | 400, 404 (owner) |
| GET | `/api/listings` | `findAll` | 200 | |
| GET | `/api/listings/{id}` | `findById` | 200 | 400, 404 |
| PUT | `/api/listings/{id}` | `replace` | 200 | 400, 404, 409 |
| PATCH | `/api/listings/{id}` | `patch` | 200 | 400, 404, 409 |
| GET | `/api/listings/search?tag=` | `searchByTag` | 200 | 400 |
| GET | `/api/listings/by-owner/{ownerId}` | `findByOwnerId` | 200 | 400, 404 |

A list or search with no matches returns `[]`. A create also returns a `Location` header.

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
| `name` | desk name | asset name | up to 100 characters |
| `email` | contact email | | valid email, up to 254 characters, unique ignoring case |
| `description` | equipment summary | description | up to 2000 characters |
| `tags` | supported categories | equipment categories | 1 to 20 tags, up to 50 characters each |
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
| `"field": value` | the value is validated and stored; `tags` replaces the whole list |
| `{}` | 200, nothing changes |

### Tags and emails

- Both are stored in lower case. `Media` is saved as `media`, and duplicates are dropped.
- Search matches a complete tag in any case: `MEDIA` finds `media`, but `med` does not.
- Email uniqueness is checked in the service and by a database constraint, so simultaneous requests
  cannot create duplicates.

### Errors

- Exceptions carry their status through `@ResponseStatus`, and Spring Boot's standard error body is used.
  The lab excludes a global error handler.
- Beyond the lab's 409 for a duplicate email, two requests changing the same record at the same moment
  can also produce a 409, so that neither silently overwrites the other. The client can retry.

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

### Results (24 December 2026)

| Check | Result |
|---|---|
| Automated tests on H2 | 66 of 66 passed |
| Automated tests on PostgreSQL 17.7 | 66 of 66 passed |
| Postman collection on PostgreSQL, run twice | 27 of 27 requests and 49 of 49 assertions passed, both times |
| Records after killing and restarting the application on PostgreSQL | identical |

| Lab requirement | Covered by |
|---|---|
| Create, list, retrieve, replace, patch, search | `walkthroughFromTheHandout`, `putReplacesEveryEditableFieldAndKeepsTheId` |
| GET responses contain DTO fields | `responsesContainExactlyTheDtoFields` |
| Records survive a restart | `RestartTests` |
| Patching one field preserves the rest | `patchChangesOneFieldAndPreservesTheRest` (every field) |
| Explicit null and invalid input | `missingAndNullFieldsAreRejected`, `invalidValuesAreRejectedByEveryWrite` |
| Mixed-case tag search, no results | `tagSearchIgnoresCase`, `emptyResultsAreEmptyArrays` |
| Missing record, unknown owner | `missingRecordsAndOwnersReturn404` |
| Duplicate email | `duplicateEmailIsAConflictInAnyCase`, `simultaneousCreatesWithOneEmailLeaveOneProfile` |
