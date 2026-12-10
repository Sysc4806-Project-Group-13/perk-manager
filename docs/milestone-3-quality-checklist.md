# Milestone 3 – Quality and Release Verification

Use this checklist on the fully integrated branch, after the feature PRs have merged.

## Fresh database verification

1. Create an empty PostgreSQL database named `perkmanager`.
2. Configure `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD`.
3. Start the application normally.
4. Confirm Flyway applies the migrations in order and Hibernate starts with `spring.jpa.hibernate.ddl-auto=validate`.
5. Confirm the representative V9 demo perks exist and that no migration is reported as failed.

## Existing database verification

1. Use a disposable copy of a database that has already applied V1–V8.
2. Start the latest application against that copy.
3. Confirm V9 and V10 apply without manually editing `flyway_schema_history` or modifying earlier migration files.
4. Confirm the legacy `admin` account no longer has administrator privileges after V10.
5. Confirm a configured bootstrap account can access `/admin`.

## User workflow regression

- [ ] Register, log in, and log out.
- [ ] Add and remove memberships from a profile.
- [ ] View the perks that belong to a user's memberships.
- [ ] Create a perk with each supported discount type.
- [ ] Reject invalid titles, product names, descriptions, geographic areas, discount values, points, dates, and memberships.
- [ ] Search, filter, and sort perks; confirm choices persist after voting and reporting where supported.
- [ ] Upvote, downvote, change a vote, and remove a vote.
- [ ] Confirm the contributor reputation, badges, and contribution history remain correct.
- [ ] Report a perk and verify an administrator can inspect the report.
- [ ] Confirm a non-admin cannot open or submit administrator actions.

## Demo-data profile

The extra sample users are created only with the explicit `demo-data` Spring profile. Set `PERK_DEMO_PASSWORD` outside source control, then start with `SPRING_PROFILES_ACTIVE=demo-data`. The usernames are `demo-contributor` and `demo-voter`. The runner is idempotent for memberships and votes; it does not reset an existing user's password or overwrite an existing perk author.

## Administrator bootstrap

The initial administrator is provisioned using `APP_ADMIN_BOOTSTRAP_USERNAME` and `APP_ADMIN_BOOTSTRAP_PASSWORD`. Set both values in the runtime environment. The bootstrap runs only when the database has no administrator. It hashes the password with the existing PBKDF2 implementation. Do not add these values to Git, README examples with real secrets, CI YAML, or migration scripts.

## Build and package

Windows PowerShell:

```powershell
.\mvnw.cmd clean verify
```

macOS/Linux and GitHub Actions:

```bash
./mvnw --batch-mode clean verify
```

Run the packaged application against a configured PostgreSQL database:

```bash
java -jar target/perk-manager-0.0.1-SNAPSHOT.jar
```

## Evidence to record

- Link the GitHub Actions run showing the Maven verification result.
- Record whether the fresh and existing database checks succeeded.
- Record the JAR build and local startup result.
- Record any remaining known limitations as separate issues rather than silently marking them complete.
