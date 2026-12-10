# Perk Manager

Perk Manager helps people discover, share, and organize discounts associated with memberships and cards they already have, such as Air Miles, CAA, Visa, Costco, and Scene+.

**Live Application:** https://perkmanager-bmanbbccczdtcca4.mexicocentral-01.azurewebsites.net

---

## Features

### User Accounts and Profiles
- Register an account and log in or log out.
- View personal user profiles.
- Add and remove memberships from a personal profile.
- Browse registered users and their memberships.

### Membership Browsing
- Browse available memberships and their associated perks.
- Search memberships and their perks.
- Filter perks to show offers associated with your own memberships.
- Recognizable membership logos are shown with perks when available.

### Perk Creation and Management
- Authenticated users can create and post new perks.
- Associate each perk with an existing membership.
- Specify a title, description, and applicable product or service.
- Support multiple discount types:
  - Percentage discounts
  - Fixed-amount discounts
  - Free items
  - Points redemption
  - Other discount types
- Specify optional expiry dates.
- Specify optional geographic restrictions.
- Validate submissions and display useful error messages.

### Perk Discovery
- Search perks using keywords and product or service names.
- Filter perks by membership, geographic area, discount type, expiry window, and expiry date range.
- Browse active perks.
- Choose whether to include expired perks in search results.
- Sort results by relevance, newest, soonest expiry, or community vote score.
- View relevant perks associated with personal memberships.
- See popular and recently added perks on the home page.

### Community Voting
- Logged-in users can upvote and downvote perks.
- Users can update or remove their existing votes.
- Perks display their accumulated community vote scores.

### Contributor Reputation
- A user's reputation is the total of votes on the perks they posted: each upvote is +1 and each downvote is -1.
- Votes the author casts on their own perks are not counted.
- Perks with no recorded author (the seeded ones) count for nobody.
- The score updates as votes are added, changed or removed, and can be negative.
- It is shown on the user's own profile and on their public user page.

### Contributor Badges
Badges are earned from reputation. Only the highest badge earned is shown.
- Bronze contributor: reputation of 5 or more
- Silver contributor: reputation of 20 or more
- Gold contributor: reputation of 50 or more
- Below 5 there is no badge.
- The badge appears next to the reputation score on the user's profile and public user page.
- Contributor badges are separate from the administrator indicator.

### Contribution History
- A user's profile and public user page list the perks they have posted, newest first.
- Each entry shows the perk title, its membership and its vote score (the total of all votes on that perk).
- A user who has not posted any perks sees an empty message.

### Perk Reporting and Review
- Signed-in users can report a perk as misleading, no longer available, having incorrect discount details, inappropriate, or for another reason.
- A report can include an optional comment of up to 2,000 characters. A user can report a given perk once.
- Administrators see an open report queue, with report counts and the most recent report date for each perk.
- The report detail page groups open reports by reason from most to least frequent and shows every report comment, reporter, and submission date.
- Administrators can dismiss individual reports. Dismissed reports leave the open queue but remain visible in the report history with the reviewer and review date.

### Administrator Tools
- Administrator access is checked on the server for administrative pages and actions.
- Administrators can view user accounts and promote or demote users. The application prevents demoting the only administrator and prevents an administrator from demoting their own account.
- Administrators can add, edit, and remove memberships, and edit or remove perks. Membership removal also removes its associated perks and saved profile links.
- Administrator accounts are marked with an **Administrator** badge on their own and public user profiles.

### Interface
- Responsive navigation supports smaller screens, and a theme control switches between light and dark appearance while keeping the selection in the browser.

---
## Technology Stack

- **Backend:** Java 25, Spring Boot 4
- **Frontend:** Thymeleaf, HTML, CSS
- **Database:** PostgreSQL 17+
- **ORM:** Spring Data JPA / Hibernate
- **Database Migrations:** Flyway
- **Build Tool:** Maven
- **Deployment:** Microsoft Azure App Service
- **CI/CD:** GitHub Actions

---

# Local Development Setup

## Prerequisites

To run the application locally, you need:

- Java 25
- Maven compatible with Java 25
- PostgreSQL 17 or newer

Download PostgreSQL from the [official PostgreSQL downloads page](https://www.postgresql.org/download/).

**pgAdmin 4** is also recommended for managing your local database and troubleshooting SQL queries.

## 1. Create a Local PostgreSQL Database

Each developer should create their own local database for development and testing.

After installing PostgreSQL, open pgAdmin 4 and connect to your local PostgreSQL server.

1. Expand **Servers** in the left sidebar.
2. Expand your PostgreSQL server.
3. Right-click **Databases**.
4. Select **Create → Database**.
5. Set the database name to:

   `perkmanager`

6. Set the owner to `postgres`.
7. Click **Save**.

Flyway handles the creation and updating of database tables and initial data. You do not need to manually create the application's tables.

## 2. Configure the Database Connection

The application database connection is configured in:

`src/main/resources/application.properties`

The default configuration is:

```properties
spring.datasource.url=${DB_URL:jdbc:postgresql://localhost:5432/perkmanager}
spring.datasource.username=${DB_USERNAME:postgres}
spring.datasource.password=${DB_PASSWORD:WHATEVER_YOU_SET_YOUR_PW_TO}
```

Replace the placeholder password with the password you selected during PostgreSQL installation.

Alternatively, configure the following environment variables:

- `DB_URL`
- `DB_USERNAME`
- `DB_PASSWORD`

**Important:** Never commit personal database passwords or credentials to GitHub. Keep your local credentials private.

## 3. Run the Application

From the root project directory, run:

**Windows PowerShell:**

```powershell
mvn spring-boot:run
```

**macOS/Linux:**

```bash
mvn spring-boot:run
```

When the application starts, Flyway automatically checks and applies pending database migrations.

## 4. Access the Application

Once Spring Boot has started, open:

http://localhost:8080

The application will be available through your local browser.

---

# Building and Running the Executable JAR

Perk Manager can be packaged as an executable Spring Boot JAR. This allows the application to run without using the Maven development command.

## 1. Configure the Database

Before running the JAR, ensure that PostgreSQL is running and that the `perkmanager` database exists.

Configure the database connection using the environment variables:

- `DB_URL`
- `DB_USERNAME`
- `DB_PASSWORD`

The JAR requires access to a PostgreSQL database.

## 2. Build and Test the Application

From the project root directory, execute:

```bash
mvn clean verify
```

This command:

1. Cleans previous build artifacts.
2. Compiles the application.
3. Runs the automated tests.
4. Packages the application into an executable JAR.

## 3. Locate the Executable JAR

After a successful build, the executable JAR is generated in the `target` directory:

```text
target/perk-manager-0.0.1-SNAPSHOT.jar
```

## 4. Run the Executable JAR

Execute the following command from the project root directory:

```bash
java -jar target/perk-manager-0.0.1-SNAPSHOT.jar
```

The application will start using the configured database connection.

Flyway automatically applies any pending database migrations during startup.

## 5. Access the Application

Open the following URL in your browser:

http://localhost:8080

To stop the application, press `Ctrl+C` in the terminal running the JAR.

**Note:** The executable JAR includes the application and its runtime dependencies. PostgreSQL must still be installed and running separately.

---

### Generating the ORM Schema

Hibernate can generate a SQL representation of the database schema based on the JPA entity classes and their relationships.

To generate the ORM schema:

1. Open a PowerShell terminal in the project directory.
2. Activate the ORM export profile:

```powershell
$env:SPRING_PROFILES_ACTIVE="orm-export"
```

3. Run the application:

```powershell
mvn spring-boot:run
```

4. Hibernate generates the SQL schema at:

```text
docs/orm-schema.sql
```

The export configuration is located in `src/main/resources/application-orm-export.properties`.

This configuration generates SQL from the entity mappings without modifying the actual database.

### Returning to Normal Application Mode

After generating the schema, remove the ORM export profile from the current PowerShell session:

```powershell
Remove-Item Env:SPRING_PROFILES_ACTIVE
```

Then restart the application normally:

```powershell
mvn spring-boot:run
```

The application will return to its default configuration, where:

```properties
spring.jpa.hibernate.ddl-auto=validate
```

Hibernate validates the entity mappings against the existing database, while Flyway remains responsible for database migrations.

### Database Schema

The ORM-generated schema is maintained in `docs/orm-schema.sql`. The corresponding database schema diagram and SQL should be kept up to date whenever the entity mappings or database structure change.

The following SQL is generated from the current JPA entity mappings:

```sql
create table memberships (id bigint generated by default as identity, name varchar(100) not null unique, description TEXT, primary key (id));
create table perk_reports (id bigint generated by default as identity, perk_id bigint not null, reason varchar(50) not null check ((reason in ('MISLEADING','NO_LONGER_EXISTS','INCORRECT_NUMBERS','INAPPROPRIATE','OTHER'))), reported_at timestamp(6) with time zone not null, user_id bigint not null, comment TEXT, status varchar(20) not null check ((status in ('OPEN','DISMISSED'))), reviewed_by bigint, reviewed_at timestamp(6) with time zone, primary key (id), constraint uq_perk_reports_user_perk unique (user_id, perk_id), constraint chk_perk_reports_review_time check (((status='OPEN') and (reviewed_at is null)) or ((status='DISMISSED') and (reviewed_at is not null))));
create table perk_votes (vote_value smallint not null, perk_id bigint not null, user_id bigint not null, primary key (perk_id, user_id));
create table perks (discount_value numeric(10,2), expiry_date date, id bigint generated by default as identity, membership_id bigint not null, created_by bigint, discount_type varchar(100) not null check ((discount_type in ('PERCENTAGE','FIXED_AMOUNT','FREE_ITEM','POINTS_REDEMPTION','OTHER'))), geographic_area varchar(100), product_name varchar(100) not null, title varchar(100) not null, description TEXT, primary key (id));
create table user_memberships (membership_id bigint not null, user_id bigint not null, primary key (membership_id, user_id));
create table users (id bigint generated by default as identity, username varchar(100) not null unique, password_hash varchar(255) not null, is_admin boolean not null, primary key (id));
alter table if exists perk_votes add constraint FK7ewripptgcsi5cvb6yp38lwt7 foreign key (perk_id) references perks;
alter table if exists perk_votes add constraint FK4ad3nn5d62s70njblsawg551y foreign key (user_id) references users;
alter table if exists perk_reports add constraint fk_perk_reports_perk foreign key (perk_id) references perks;
alter table if exists perk_reports add constraint fk_perk_reports_user foreign key (user_id) references users;
alter table if exists perk_reports add constraint fk_perk_reports_reviewer foreign key (reviewed_by) references users;
alter table if exists perks add constraint FKinrw5rxk50hl3jb51xeyi36xd foreign key (membership_id) references memberships;
alter table if exists perks add constraint fk_perks_created_by foreign key (created_by) references users;
alter table if exists user_memberships add constraint FKd578eqokdbymythx3ihdde1n foreign key (membership_id) references memberships;
alter table if exists user_memberships add constraint FK3aftj3ypdb19itnsapcxykedv foreign key (user_id) references users;
create table memberships (id bigint generated by default as identity, name varchar(100) not null unique, description TEXT, primary key (id));
create table perk_reports (id bigint generated by default as identity, perk_id bigint not null, reported_at timestamp(6) with time zone not null, reviewed_at timestamp(6) with time zone, reviewed_by bigint, user_id bigint not null, status varchar(20) not null check ((status in ('OPEN','DISMISSED'))), reason varchar(50) not null check ((reason in ('MISLEADING','NO_LONGER_EXISTS','INCORRECT_NUMBERS','INAPPROPRIATE','OTHER'))), comment TEXT, primary key (id), constraint uq_perk_reports_user_perk unique (user_id, perk_id));
create table perk_votes (vote_value smallint not null, perk_id bigint not null, user_id bigint not null, primary key (perk_id, user_id));
create table perks (discount_value numeric(10,2), expiry_date date, created_by bigint, id bigint generated by default as identity, membership_id bigint not null, discount_type varchar(100) not null check ((discount_type in ('PERCENTAGE','FIXED_AMOUNT','FREE_ITEM','POINTS_REDEMPTION','OTHER'))), geographic_area varchar(100), product_name varchar(100) not null, title varchar(100) not null, description TEXT, primary key (id));
create table user_memberships (membership_id bigint not null, user_id bigint not null, primary key (membership_id, user_id));
create table users (is_admin boolean not null, id bigint generated by default as identity, username varchar(100) not null unique, password_hash varchar(255) not null, primary key (id));
alter table if exists perk_reports add constraint FKdsagxs4eusylm2r3doy6pvkp9 foreign key (perk_id) references perks;
alter table if exists perk_reports add constraint FKt1sh3dmtqf5icq5a3qi70bhuj foreign key (reviewed_by) references users;
alter table if exists perk_reports add constraint FKdap7grgeik579yp6bu1lt1b5t foreign key (user_id) references users;
alter table if exists perk_votes add constraint FK7ewripptgcsi5cvb6yp38lwt7 foreign key (perk_id) references perks;
alter table if exists perk_votes add constraint FK4ad3nn5d62s70njblsawg551y foreign key (user_id) references users;
alter table if exists perks add constraint FKar7g2ijvnasjd5hrht9d1karh foreign key (created_by) references users;
alter table if exists perks add constraint FKinrw5rxk50hl3jb51xeyi36xd foreign key (membership_id) references memberships;
alter table if exists perks add constraint fk_perks_created_by foreign key (created_by) references users;
alter table if exists user_memberships add constraint FKd578eqokdbymythx3ihdde1n foreign key (membership_id) references memberships;
alter table if exists user_memberships add constraint FK3aftj3ypdb19itnsapcxykedv foreign key (user_id) references users;


```
---

# Database Migrations (Flyway)

Database schema changes are managed using **Flyway migrations**.

Migration files are located in:

```text
src/main/resources/db/migration/
```

Migration filenames must follow this convention:

```text
V1__create_perks_and_memberships.sql
V2__insert_initial_data.sql
V3__add_perk_category.sql
```

Generally, the naming format is:

```text
Vn__description.sql
```

### Creating a New Migration

When database changes are required:

1. Create a new migration file using the next available version number.
2. Write the SQL statements for the required changes.
3. Commit the migration file to GitHub.
4. When other developers pull the changes and run the application, Flyway automatically applies the new migration to their local databases.

**Important:** Never modify migration files that have already been applied to a database. Always create a new migration for additional database changes.

Modifying an applied migration can cause Flyway validation errors and prevent the application from starting.

---

# Database Schema and ORM Generation

The database schema is managed using Flyway migrations, while Hibernate uses the JPA entity mappings to represent the application's database structure.

### Generating the ORM Schema

Hibernate can generate a SQL representation of the database schema based on the JPA entity classes and their relationships.

To generate the ORM schema:

1. Open a PowerShell terminal in the project directory.
2. Activate the ORM export profile:

```powershell
$env:SPRING_PROFILES_ACTIVE="orm-export"
```

3. Run the application:

```powershell
mvn spring-boot:run
```

4. Hibernate generates the SQL schema at:

```text
docs/orm-schema.sql
```

The export configuration is located in:

`src/main/resources/application-orm-export.properties`

This configuration generates SQL from the entity mappings without modifying the actual database.

### Returning to Normal Application Mode

After generating the schema, remove the ORM export profile from the current PowerShell session:

```powershell
Remove-Item Env:SPRING_PROFILES_ACTIVE
```

Then restart the application normally:

```powershell
mvn spring-boot:run
```

The default configuration uses:

```properties
spring.jpa.hibernate.ddl-auto=validate
```

Hibernate validates the entity mappings against the existing database, while Flyway remains responsible for database migrations.

### Database Schema Files

The ORM-generated schema is maintained in:

`docs/orm-schema.sql`

The corresponding database schema diagram and SQL should be kept up to date whenever the entity mappings or database structure change.

---

# UML Class Diagram

The following diagram illustrates the application's main classes, entities, and relationships.

![Perk Manager UML Class Diagram](docs/ModelsClassUML.png)

# ORM Diagram

The following diagram illustrates the application's main ORM schema diagram

![Perk Manager ORM Diagram](docs/ORMDiagram.png)

---

# Deployment

Perk Manager is deployed using **Microsoft Azure App Service** with an Azure Database for PostgreSQL Flexible Server.

**Live Application:** https://perkmanager-bmanbbccczdtcca4.mexicocentral-01.azurewebsites.net

### Continuous Integration and Deployment

The project uses GitHub Actions for automated building, testing, and deployment.

- Every push to `main` triggers the `main_perkmanager.yml` workflow.
- The deployment workflow builds the executable JAR and deploys it to Azure App Service.
- The Maven CI workflow runs automated tests against a PostgreSQL 17 database.
- Pull requests targeting `main` also trigger the Maven CI workflow.

### Environment Configuration

The deployed application reads its database settings from environment variables:

- `DB_URL`
- `DB_USERNAME`
- `DB_PASSWORD`

These variables are configured in Azure App Service settings and are never committed to the repository.

### Database Migrations in Production

Flyway also runs automatically when the application starts in Azure.

Database migrations must be versioned correctly. Never edit migrations that have already been applied to the production database. Create a new migration for any subsequent schema changes.

---

# Project Structure

```text
perk-manager/
│
├── docs/
│   ├── ModelsClassUML.png
│   └── orm-schema.sql
│
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── com/perkmanager/perk_manager/
│   │   │       ├── controller/
│   │   │       ├── model/
│   │   │       ├── repository/
│   │   │       └── services/
│   │   │
│   │   └── resources/
│   │       ├── db/migration/
│   │       ├── templates/
│   │       ├── static/
│   │       ├── application.properties
│   │       └── application-orm-export.properties
│   │
│   └── test/
│       └── java/
│
├── .github/
│   └── workflows/
│
├── pom.xml
└── README.md
```

---

## Contributing

1. Create a feature branch from the latest `main`.
2. Implement your changes.
3. Run the automated tests before submitting your changes.
4. Commit and push your feature branch.
5. Open a Pull Request targeting `main`.

All database schema changes must include the appropriate Flyway migration files.

## Kanban Project links

- Milestone 1: https://github.com/orgs/Sysc4806-Project-Group-13/projects/2
- Milestone 2: https://github.com/orgs/Sysc4806-Project-Group-13/projects/6
- Milestone 3: https://github.com/orgs/Sysc4806-Project-Group-13/projects/7

### Status of project per the Kanban
Per the latest kanban (Milestone 3), all features for milestone 3 have been completed with nothing left in the backlog, in progress, or in review.
For a more detailed look into the feature implemented, refer to the [Features](#features) section.

## Plan for Milestone 3

- Milestone 3 will focus on improving the user experience, introducing community features, and adding administrative tools to make Perk Manager more complete.

### 1. User Interface & Visual Improvements

- Homepage Redesign: Improve the landing page with a more polished layout, clearer navigation, and quick access to popular or recently added perks.

- Membership Branding: Add recognizable logos or images for memberships such as Costco, CAA, Air Miles, Visa, and Scene+.

- Perk Presentation: Improve how perks are displayed using more consistent styling, clearer discount information, and visual indicators for expiry dates and geographic restrictions.

- Responsive Design: Improve the layout for mobile devices and smaller screens.

### 2. User Reputation & Community Features

- User Reputation System: Introduce a reputation or karma system based on the upvotes received by perks a user has posted.

- Profile Flair / Badges: Award profile badges or titles when users reach certain reputation milestones. Example: Bronze Contributor, Silver Contributor, Gold Contributor.

- User Contribution History: Allow users to view perks they have posted and their voting performance.

- Perk Reporting: Allow users to report perks that are incorrect, expired, misleading, or inappropriate.

### 3. Administrative & Moderation Features

- Admin Accounts: Introduce an administrator role separate from regular user accounts.

- Admin Promotion: Provide a predefined initial administrator account, with the ability for existing administrators to promote other users to administrator status.

- Membership Management: Allow administrators to add, edit, and remove memberships from the platform.

- Perk Moderation: Allow administrators to remove inappropriate, misleading, or invalid perks posted by users.

- User Management: Allow administrators to view user accounts and manage administrative privileges.

- Report Management: Provide administrators with a way to review reported perks and take appropriate action.

### 4. Search & Perk Discovery Improvements

- Advanced Filtering: Allow users to filter perks by membership, product, discount type, geographic area, and expiry date.

- Expired Perk Handling: Clearly identify expired perks and consider hiding them by default while allowing users to view them if desired.

- Popular Perks: Provide a section for highly voted or trending perks.

- Recently Added Perks: Make it easier to discover newly posted perks.

- Improved Search Results: Improve search relevance and usability, including clearer sorting and filtering controls.

### 5. General Improvements & Quality

- Input Validation: Improve validation when creating accounts, memberships, and perks.

- Duplicate Prevention: Prevent duplicate or redundant perk and membership entries where appropriate.

- Error Handling: Improve error messages and feedback when users submit invalid information or encounter application errors.

- Security Review: Verify that administrative functionality is restricted to authorized users and that users cannot modify or remove other users' content without permission.

- Additional Testing: Expand unit and integration tests to cover new functionality and edge cases.

- Documentation: Keep the README, UML diagram, and database schema documentation up to date.

## Milestone 3 Features

Milestone 3 added profile reputation, contributor badges and posting history; community reports with administrator review and dismissal; server-side administrator authorization and tools for managing user roles, memberships, and perk moderation; and expanded search, sorting, and home-page discovery.

We also strengthened application reliability through additional automated testing, improved validation and error handling, and database migration verification. Documentation was updated to reflect the final application, including the UML class diagram, database schema, and project-specific verification procedures.

The implemented application behavior is described in the [Features](#features) section above. Project-specific verification procedures are included in the Quality Verification section below.

## Milestone 3 – Demo Data and Administrator Setup

### Representative Demo Data

The V9 Flyway migration adds demonstration perks covering percentage discounts, fixed amounts, free items, points redemption, and other offers. The examples include different geographic restrictions, future and expired dates, and offers with no expiry date.

For optional demonstration accounts and sample voting activity, enable the `demo-data` Spring profile and set `PERK_DEMO_PASSWORD` in the environment. This profile creates the `demo-contributor` and `demo-voter` accounts with a password hash. Do not commit the password or use this profile as a production seed mechanism.

Windows PowerShell:

```powershell
$env:PERK_DEMO_PASSWORD = "YOUR_PRIVATE_DEMO_PASSWORD"
$env:SPRING_PROFILES_ACTIVE = "demo-data"
.\mvnw.cmd spring-boot:run
```

Clear the profile after the demonstration:

```powershell
Remove-Item Env:SPRING_PROFILES_ACTIVE
Remove-Item Env:PERK_DEMO_PASSWORD
```

### Initial Administrator Provisioning

The old public `admin/admin` administrator and the public `username/password` sample account are disabled by the V11 migration. Their database rows and relationships are preserved, but their published passwords can no longer be used to log in. Configure an initial administrator with these environment variables:

- `APP_ADMIN_BOOTSTRAP_USERNAME`
- `APP_ADMIN_BOOTSTRAP_PASSWORD`

Set both values in the runtime environment (for local development, PowerShell; for Azure, App Service configuration). The application provisions the initial administrator only when no administrator exists. The password is stored using the application's PBKDF2 password hashing utility. No administrator password is included in plaintext in migrations or source control.

### Quality Verification

Run these checks on the fully integrated branch after feature pull requests have merged.

#### Fresh database

1. Create an empty PostgreSQL database named `perkmanager`.
2. Configure `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD`.
3. Start the application normally.
4. Confirm Flyway applies all migrations in order and Hibernate starts with `spring.jpa.hibernate.ddl-auto=validate`.
5. Confirm the representative V9 demo perks are present and no migration failed.

#### Existing database

1. Use a disposable copy of a database created by an earlier project version.
2. Start the latest application against that copy.
3. Confirm pending migrations apply without editing `flyway_schema_history` or changing migrations already applied to that database.
4. Confirm the legacy `admin` and `username` accounts can no longer authenticate after V11.
5. Confirm an administrator account can access `/admin`.

#### User workflow regression

- [ ] Register, log in, and log out.
- [ ] Add and remove memberships from a profile.
- [ ] View the perks associated with a user's memberships.
- [ ] Create perks using each supported discount type.
- [ ] Reject invalid titles, product names, descriptions, geographic areas, discount values, points, dates, and memberships.
- [ ] Search, filter, and sort perks; confirm choices persist after voting and reporting where supported.
- [ ] Upvote, downvote, change a vote, and remove a vote.
- [ ] Confirm contributor reputation, badges, and contribution history remain correct.
- [ ] Report a perk and verify an administrator can inspect the report, dismiss it, and see it retained in report history.
- [ ] Confirm a non-admin cannot open administrator pages or submit administrator actions.

#### Demo data

The optional `demo-data` profile creates `demo-contributor` and `demo-voter`. Set `PERK_DEMO_PASSWORD` outside source control and activate the profile with `SPRING_PROFILES_ACTIVE=demo-data`. The runner is idempotent for memberships and votes; it does not reset an existing user's password or overwrite an existing perk author. Do not use this profile as a production seed mechanism.

#### Administrator bootstrap

Set `APP_ADMIN_BOOTSTRAP_USERNAME` and `APP_ADMIN_BOOTSTRAP_PASSWORD` in the runtime environment. The bootstrap provisions an administrator only when the database has none and stores the password using PBKDF2. Do not commit these values to Git, CI configuration, or migration scripts.

#### Build, package, and run

The Maven wrapper is the recommended build command:

```powershell
.\mvnw.cmd clean verify
```

For macOS/Linux and GitHub Actions:

```bash
./mvnw --batch-mode clean verify
```

Run the packaged application against a configured PostgreSQL database:

```bash
java -jar target/perk-manager-0.0.1-SNAPSHOT.jar
```
