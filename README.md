# DevConnect Lab 01 GROUP A

DevConnect is a Spring Boot API for developer profiles and projects. Controllers accept and return DTOs, services validate and map requests, and Spring Data JPA persists data in PostgreSQL.

## Run locally

Install JDK 17 or later and PostgreSQL. The Maven wrapper downloads the build tools.

1. Create a PostgreSQL database called `devconnect`. Use a database role that can create tables in it.
2. Set the connection details in your terminal. Set the password through an environment variable or your IDE's run configuration.

   ```sh
   export DEVCONNECT_DB_URL=jdbc:postgresql://localhost:5432/devconnect
   export DEVCONNECT_DB_USER=your_database_user
   read -rs DEVCONNECT_DB_PASSWORD
   export DEVCONNECT_DB_PASSWORD
   ./mvnw spring-boot:run
   ```

3. Check `http://localhost:8080/health`. Hibernate creates or updates the schema on startup by default. Set `DEVCONNECT_DDL_AUTO=validate` if your database schema is managed separately.

On Windows, use `mvnw.cmd` and set the same environment variables in your shell.

### Add a skill for local API calls

Run this in the application database after the first startup. Use the returned ID as a request's `skillIds` or `techStackIds` entry and as the Postman `skillId` variable.

```sql
INSERT INTO skills (name, category)
SELECT 'Java', 'Programming Language'
WHERE NOT EXISTS (SELECT 1 FROM skills WHERE lower(name) = 'java');

SELECT skill_id FROM skills WHERE lower(name) = 'java' ORDER BY skill_id;
```

## Endpoints

| Method | Path | Success |
| --- | --- | --- |
| POST | `/api/v1/developers` | `201 Created` with a `Location` header and developer DTO |
| GET | `/api/v1/developers` | `200 OK` with a list |
| GET | `/api/v1/developers/{id}` | `200 OK` with a developer DTO |
| PUT | `/api/v1/developers/{id}` | `200 OK` with the replaced developer |
| PATCH | `/api/v1/developers/{id}` | `200 OK` with the updated developer |
| GET | `/api/v1/developers/search?skill=Java&name=Ava&count=10` | `200 OK` with matches |
| POST | `/api/v1/projects` | `201 Created` with a `Location` header and project DTO |
| GET | `/api/v1/projects` | `200 OK` with a list |
| GET | `/api/v1/projects/{id}` | `200 OK` with a project DTO |
| PUT | `/api/v1/projects/{id}` | `200 OK` with the replaced project |
| PATCH | `/api/v1/projects/{id}` | `200 OK` with the updated project |
| GET | `/api/v1/projects/search?skill=Java` | `200 OK` with matches |
| GET | `/api/v1/projects/developers/{id}` | `200 OK` with projects owned or joined by the developer |
| GET | `/health` and `/api/v1/status` | `200 OK` with application status |

Skill search matches the whole skill name case-insensitively. Developer search also supports a case-insensitive `name` substring and a positive `count` limit that defaults to 10. Lists and searches sort by ID and return `[]` when empty. Projects-by-developer uses both the project owner and `project_members` links and includes each project once.

Missing path IDs return `404`. Malformed bodies, invalid fields, and missing owner or skill references in a body return `400`. Developer emails are stored in lowercase and checked case-insensitively for duplicates. A duplicate developer email, developer phone number, or project title for the same owner returns `409`. Project titles are trimmed and compared case-sensitively.

## DTO fields

### Developer

| Request field | Type | POST and PUT |
| --- | --- | --- |
| `name` | String | Required, 2–100 characters |
| `email` | String | Required, valid email, up to 255 characters |
| `phoneNumber` | String | Required, E.164 format |
| `bio` | String | Required, up to 2,000 characters |
| `yearsOfExperience` | Number | Required, 0–60 inclusive |
| `githubUrl`, `linkedInUrl` | String or null | Optional URLs, up to 255 characters |
| `skillIds` | Array of positive integer IDs | Optional, IDs of existing skills |

The response contains `id`, `name`, `email`, `phoneNumber`, `bio`, `yearsOfExperience`, `githubUrl`, `linkedinUrl`, `skills` (skill names), `activeProjectCount` (owned projects), `createdAt`, and `updatedAt`.

### Project

| Request field | Type | POST and PUT |
| --- | --- | --- |
| `projectTitle` | String | Required, up to 255 characters |
| `description` | String | Required, up to 2,000 characters |
| `ownerId` | Positive integer ID | Required, ID of an existing developer |
| `githubUrl` | String or null | Optional URL, up to 255 characters |
| `techStackIds` | Array of positive integer IDs | Optional, IDs of existing skills |

The response contains `projectId`, `projectTitle`, `description`, `ownerId`, `techStack` (skill names), `githubUrl`, and `createdAt`.

### PUT and PATCH

- PUT requires all required fields. Omitted or null URLs are cleared, and omitted or null skill lists become empty. IDs, creation timestamps, and existing project memberships are preserved. The server manages the developer update timestamp.
- PATCH leaves omitted fields as they are. An explicit `null` clears an optional URL. Use `[]` to clear a skill list. A null skill list or a null value for a required field returns `400`.
- When a skill list is supplied, it replaces the previous list. Repeated skill IDs within the same request are accepted once.

For example, `PATCH /api/v1/developers/1` with `{"bio":"Maintains DevConnect","githubUrl":null}` changes the bio and clears the GitHub URL while preserving the other fields.

## Run the tests

Create a separate, disposable PostgreSQL database called `devconnect_test`. The suite creates and drops its tables and resets its data between tests.

```sh
export DEVCONNECT_TEST_DB_URL=jdbc:postgresql://localhost:5432/devconnect_test
export DEVCONNECT_TEST_DB_USER=your_database_user
read -rs DEVCONNECT_TEST_DB_PASSWORD
export DEVCONNECT_TEST_DB_PASSWORD
./mvnw clean verify
```

### Verification

- PostgreSQL 17 and JDK 17. All 15 integration tests passed. The tests cover both CRUD-style APIs, skill searches, owned and joined projects, replacement, partial updates, explicit nulls, duplicates, invalid references, missing IDs, fractional relationship IDs, and whitespace-only PATCH fields.
- The packaged app started against a separate PostgreSQL database. Newman ran all 20 Postman requests and passed all 31 assertions against the running app.
- Fresh Maven wrapper downloads passed using the ZIP with `unzip` and the tarball fallback without it.

Import [the Postman collection](postman/DevConnect-Lab-01.postman_collection.json), set `baseUrl`, `skillId`, and `skillName` in the collection variables, and run the folders in order. The create requests capture IDs for the subsequent requests.
# SpringBoot
