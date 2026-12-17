# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

Spring Boot 4.1 REST API (Java 21, Gradle wrapper) for CRUD on students, backed by PostgreSQL. Git workflow rules live in `.claude/rules/git-workflow.md`.

## Commands

```bash
./gradlew bootRun                     # run the app on :8080 (needs DB_URL)
./gradlew build                       # compile + test; must pass before committing
./gradlew test                        # all tests
./gradlew test --tests 'com.studentmanagement.StudentManagementApplicationTests'   # one class
./gradlew test --tests '*StudentManagementApplicationTests.contextLoads'          # one method
./gradlew bootJar                     # build/libs/StudentManagement-0.0.1-SNAPSHOT.jar
```

There is no linter or formatter configured.

## Configuration and environment

- The only required setting is `DB_URL`, a full PostgreSQL JDBC URL that includes the user and password (`application.yaml` maps it to `spring.datasource.url`).
- `.env` is loaded by `EnvConfig.load()`, which is called from `main()` **before** Spring starts. It copies `.env` entries into system properties unless an env var or system property with that name already exists.
- Because the `.env` loading happens in `main()`, `@SpringBootTest` tests do **not** pick up `.env`. Export `DB_URL` in the shell (and have PostgreSQL running) or the context will fail to load.
- `spring.jpa.hibernate.ddl-auto: create-drop`: the schema is rebuilt on each start and all data is dropped on shutdown. There are no migrations.

## Architecture

Single package root `com.studentmanagement`, layered as controller → service (interface + `*Impl`) → Spring Data repository, with MapStruct between entities and DTOs.

- **DTOs are records.** `StudentRequest` carries the Jakarta validation constraints, enforced by `@Valid` in the controller. `StudentResponse` intentionally omits `password`; never return entities from controllers.
- **Mapping** goes through `StudentMapper`, a MapStruct interface with `componentModel = SPRING`. The implementation is generated at compile time (the annotation processors are Lombok and MapStruct), so changing entity or DTO fields can break compilation of the generated mapper. Updates mutate the managed entity in place with `updateEntity(request, @MappingTarget student)` and rely on JPA dirty checking rather than calling `save`.
- **Transactions:** `StudentServiceImpl` is annotated `@Transactional(readOnly = true)` at class level. Any method that writes must carry its own `@Transactional`, otherwise it inherits the read-only transaction.
- **Errors:** services throw domain exceptions (`ResourceNotFoundException` → 404, `DuplicateEmailException` → 409, `APIException` → 400, `ResourceInUseException` → 409), and `DataIntegrityViolationException` (e.g. two concurrent writes with the same email) maps to 409. `MyGlobalExceptionHandler` (`@RestControllerAdvice`) turns them, plus validation, type-mismatch and unreadable-body errors, into `ApiResponse(message, errors)`. `errors` is a field→message map that is only filled for validation failures. New error cases should get a handler there so the response shape stays the same.
- **Email uniqueness** is checked in the service with `existsByEmail` on create and `existsByEmailAndIdNot` on update, in addition to the DB unique constraint.
- **Service checks:** writes normalize the request (strip name and email, lowercase email) before checking or mapping it, and `findStudent` rejects non-positive ids with `APIException`.
- `Address` belongs to a `Student` (one-to-one; `Student` owns `address_id` with cascade ALL and `orphanRemoval`). Student and address each have their own separate CRUD: `StudentController` (`/api/v1/students`) and `AddressController` (`/api/v1/addresses`), each with its own service and repository. Deleting an address that a student still uses fails with `ResourceInUseException` → 409. No endpoint links the two yet (neither request DTO carries the other side), so that path can't be reached until one is added.

## Known gaps (from README)

- Passwords are stored in plain text; there is no `PasswordEncoder` and no Spring Security, so every endpoint is public.
- Don't log request bodies or passwords.
