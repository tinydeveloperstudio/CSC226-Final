# Contributing to the Hospital System

This guide describes how project team members should work on this final project.

## Before Starting

1. Read [README.md](README.md) for the project overview and [SETUP.md](SETUP.md) for environment setup.
2. Use Java Version 17.0.12 and run commands from the directory containing `pom.xml`.
3. Create a branch for a specific feature or bug before making changes.
4. Check open issues or team assignments before starting overlapping work.

## Development Workflow

Use the following branch naming conventions:
- `feature/` for new functionality
- `fix/` for bug fixes
- `test/` for test-only changes
- `docs/` for documentation changes
- `refactor/` for behavior-preserving code cleanup

Keep branches small and focused. Commit only changes that belong to the same task.

## Project Structure

Place code in the package and directory that matches its responsibility:
- `src/main/java/model/` - patient, person, staff, seniority, and treatment models
- `src/main/java/service/` - registry, waiting-room, roster, and treatment-history operations
- `src/main/java/structures/` - linked queue, linked stack, graph, and related data structures
- `src/main/java/persistence/` - application entry point and persistence integration
- `src/main/java/` - additional packages when the source package is clearly separate
- `src/test/java/` - JUnit 5 tests mirroring the main package structure
- `src/data/` - CSV and other project data files

Package declarations must match the source directory. Do not commit generated build output from `target/`.

## Coding Standards

- Write clear Java code with descriptive class and method names.
- Keep classes focused on one responsibility.
- Use existing model and service patterns before introducing a new design.
- Handle invalid, missing, and duplicate values explicitly.
- Do not leave TODO comments in completed code.
- Avoid hard-coded paths; resolve project data files consistently from the project root.
- Preserve data types and package names used by the existing tests.
- Add brief comments only when the reasoning is not self-explanatory.

The following error-handling convention should be used unless a test or existing API requires otherwise:
- Throw `IllegalArgumentException` for invalid arguments.
- Throw `NoSuchElementException` for a missing required collection item.
- Do not silently return a success result for an invalid operation.

## Testing

Compile and run tests before opening a pull request:
./mvnw clean compile
./mvnw test

JUnit 5 tests belong in `src/test/java/`. Tests should:
- Cover normal behavior and relevant error cases.
- Use descriptive test method names.
- Create and clean up test data without depending on shared state.
- Match `pom.xml` Java and JUnit configuration.
- Pass on a fresh clone and in CI where available.

If a starter test intentionally fails because functionality is incomplete, document that limitation in the pull request.

## Persistence Changes

When changing CSV or persistence behavior:
- Preserve stable patient and staff identifiers.
- Validate missing files, malformed rows, duplicate IDs, and invalid required values.
- Keep test data separate from production data.
- Update [README.md](README.md) and [SETUP.md](SETUP.md) if setup or storage paths change.
- Add tests for loading, saving, and error behavior.

Do not commit real or sensitive patient information. Sample data must be fictional.

## Pull Requests

Before requesting review:
1. Rebase or merge the latest `main` branch into the feature branch.
2. Run a clean build and the complete test suite.
3. Review the diff for unrelated changes and generated files.
4. Update directly affected documentation.
5. Push the branch and open a pull request.

A pull request description should include:
- The problem or feature being implemented
- A summary of changed files or behavior
- The test commands run and their results
- Any known limitations or follow-up work
- Screenshots only when a visual component is added

At least one teammate should review code that changes public APIs, shared services, persistence formats, or core data structures.

## Commit Messages

Use a short imperative subject, for example:
Add emergency waiting-room queue
Fix duplicate patient registration
Add linked-stack undo tests
Update final-project setup guide

Keep commits focused and explain any non-obvious implementation decision in the commit body or pull request description.