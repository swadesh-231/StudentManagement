# Student Management

A small REST API for managing students, built with Spring Boot 4, Spring Data JPA, and PostgreSQL.

## Tech Stack

- Java 21
- Spring Boot 4.1.2 (Web MVC, Data JPA, Validation)
- PostgreSQL (runtime driver)
- MapStruct 1.6.3 for DTO/entity mapping
- Lombok
- java-dotenv for loading `.env` files
- Gradle (wrapper included)

## Prerequisites

- JDK 21
- A running PostgreSQL instance and a database for the app to use
- No local Gradle install is needed; use the included wrapper

## Configuration

The application reads its configuration from environment variables. You can set them directly in your shell or put them in a `.env` file in the project root. `.env` is git-ignored, so your credentials stay out of version control.

| Variable | Required | Description |
| --- | --- | --- |
| `DB_URL` | Yes | JDBC URL for PostgreSQL, for example `jdbc:postgresql://localhost:5432/studentdb?user=postgres&password=secret` |

Values already set in the environment take precedence over values in `.env`.

Example `.env`:

```env
DB_URL=jdbc:postgresql://localhost:5432/studentdb?user=postgres&password=your_password
```

## Running the Application

```bash
# macOS / Linux
./gradlew bootRun

# Windows
gradlew.bat bootRun
```

The API starts on the default Spring Boot port, `http://localhost:8080`.

To build a runnable jar:

```bash
./gradlew bootJar
java -jar build/libs/StudentManagement-0.0.1-SNAPSHOT.jar
```

Make sure `DB_URL` is available in the environment or in `.env` when running the jar.

## Running Tests

```bash
./gradlew test
```

Tests run on an in-memory H2 database (profile `test`, `src/test/resources/application-test.yml`), so neither PostgreSQL nor `DB_URL` is needed.

## API Reference

Everything lives under `/api/v1/students`; a student's address is a sub-resource.

### Students

| Method | Path | Description | Success Response |
| --- | --- | --- | --- |
| `GET` | `/api/v1/students` | List all students | `200` with an array of students |
| `GET` | `/api/v1/students/{id}` | Get a student by ID | `200` with a student |
| `POST` | `/api/v1/students` | Create a student | `201` with the created student |
| `PUT` | `/api/v1/students/{id}` | Update a student | `200` with the updated student |
| `DELETE` | `/api/v1/students/{id}` | Delete a student | `200` with no body |

#### Request Body (POST and PUT)

```json
{
  "name": "Jane Doe",
  "email": "jane.doe@example.com",
  "password": "supersecret",
  "address": { "street": "1 Main St", "city": "Pune", "state": "MH", "zipcode": "411001", "country": "India" }
}
```

Validation rules:

| Field | Rules |
| --- | --- |
| `name` | Required, at most 100 characters (surrounding spaces are trimmed) |
| `email` | Required, valid email format, at most 150 characters, must be unique (case-insensitive, stored in lowercase) |
| `password` | Required, 8 to 64 characters |
| `address` | Optional on create; if present, validated as in the address section |

#### Response Body

Responses never include the password.

```json
{
  "id": 1,
  "name": "Jane Doe",
  "email": "jane.doe@example.com",
  "address": null
}
```

#### Example Requests

```bash
# Create a student
curl -X POST http://localhost:8080/api/v1/students \
  -H "Content-Type: application/json" \
  -d '{"name":"Jane Doe","email":"jane.doe@example.com","password":"supersecret"}'

# List students
curl http://localhost:8080/api/v1/students

# Update student 1
curl -X PUT http://localhost:8080/api/v1/students/1 \
  -H "Content-Type: application/json" \
  -d '{"name":"Jane Smith","email":"jane.smith@example.com","password":"newsecret1"}'

# Delete student 1
curl -X DELETE http://localhost:8080/api/v1/students/1
```

### Student address

| Method | Path | Description | Success Response |
| --- | --- | --- | --- |
| `GET` | `/api/v1/students/{id}/address` | Get a student's address | `200` with an address (`404` if the student has none) |
| `PUT` | `/api/v1/students/{id}/address` | Set or update a student's address | `200` with the address |

Address body (also accepted as the optional `address` object when creating a student, and returned as `address` in student responses, `null` when absent):

```json
{
  "street": "1 Main St",
  "city": "Pune",
  "state": "MH",
  "zipcode": "411001",
  "country": "India"
}
```

Validation rules: all five fields are required (surrounding spaces are trimmed); `street` at most 255 characters; `city`, `state` and `country` at most 100; `zipcode` 3 to 10 characters, letters, digits, spaces and hyphens only. `PUT /api/v1/students/{id}` ignores `address`; use the address endpoint to change it.

### Error Responses

Errors use a common shape. The `errors` field appears only for validation failures.

```json
{
  "message": "Validation failed",
  "errors": {
    "email": "Email must be valid"
  }
}
```

| Status | When |
| --- | --- |
| `400 Bad Request` | Validation fails, the request body is missing or malformed, a path parameter has the wrong type, or the id is not positive |
| `404 Not Found` | No student exists with the given ID, or the student has no address |
| `409 Conflict` | The email is already used by another student, or the request violates a database constraint |

## Project Structure

```
src/main/java/com/studentmanagement/
├── StudentManagementApplication.java   # Entry point; loads .env before starting Spring
├── config/          EnvConfig.java      # .env loading via java-dotenv
├── controller/      StudentController.java
├── service/         StudentService.java
├── repository/      StudentRepository.java
├── entity/          Student.java, Address.java
├── dto/             StudentRequest/Response, AddressRequest/Response, ApiResponse
├── mapper/          StudentMapper, AddressMapper  (MapStruct)
└── exception/       Custom exceptions and MyGlobalExceptionHandler
```

## Data Model

- **Student** (`students` table): `id`, `name`, `email` (unique), `password`, `created_at`, `updated_at`, and an optional one-to-one link to an `Address`.
- **Address** (`addresses` table): `id`, `street`, `city`, `state`, `zipcode`, `country`, and the inverse side of the one-to-one link to a `Student` (no column of its own).

Addresses are managed only through their student (cascade ALL, orphan removal), so deleting a student deletes its address.

## Important Notes

- **Schema is recreated on every start and dropped on shutdown.** `spring.jpa.hibernate.ddl-auto` is set to `create-drop`. All data is lost when the application stops. Change this to `update` or use a migration tool before using the app with data you need to keep.
- **Passwords are stored as plain text.** The service does not hash passwords yet. Add a `PasswordEncoder` (for example BCrypt from Spring Security) before using this in any real setting.
- **No authentication or authorization.** All endpoints are public.
- Logging of request bodies or passwords should be avoided in any future changes.

## Help

- `HELP.md` contains the Spring Initializr reference links generated with the project.
