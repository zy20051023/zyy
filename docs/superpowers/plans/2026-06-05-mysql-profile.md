# MySQL Profile Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add a production-oriented MySQL profile while keeping H2 as the zero-setup local demo default.

**Architecture:** Default `application.properties` continues to use H2 and seed data. A new `application-mysql.properties` profile switches datasource, dialect, schema behavior, and SQL initialization for MySQL using environment-variable placeholders. Tests verify the profile file and Maven dependency exist without needing a real MySQL server.

**Tech Stack:** Spring Boot 2.7, Java 11, Maven, Spring Data JPA, H2, MySQL Connector/J.

---

## File Structure

- Modify `backend/pom.xml`: add MySQL Connector/J runtime dependency.
- Create `backend/src/main/resources/application-mysql.properties`: MySQL profile datasource and JPA settings.
- Create `backend/src/test/java/com/travelassistant/config/DatabaseProfileConfigurationTest.java`: configuration-level tests for H2 defaults, MySQL profile file, and POM dependency.
- Modify `README.md`: document how to keep H2 default and how to start with MySQL profile.
- Modify `docs/04-本地运行与开发约定.md`: record H2 default and MySQL opt-in mode.
- Modify `docs/05-阶段开发路线.md`: mark stage 5 first version complete and list next DB work.

## Tasks

### Task 1: Configuration Tests

**Files:**
- Create: `backend/src/test/java/com/travelassistant/config/DatabaseProfileConfigurationTest.java`

- [ ] **Step 1: Write failing tests**

Add tests that:
- Confirm default config still points to H2.
- Confirm `application-mysql.properties` exists and uses `com.mysql.cj.jdbc.Driver`.
- Confirm MySQL profile disables `data.sql` auto initialization.
- Confirm `pom.xml` contains the MySQL Connector/J dependency.

- [ ] **Step 2: Run tests and confirm RED**

Run: `mvn "-Dmaven.repo.local=.m2" -Dtest=DatabaseProfileConfigurationTest test`

Expected: failure because `application-mysql.properties` and the MySQL dependency do not exist.

### Task 2: MySQL Profile Implementation

**Files:**
- Modify: `backend/pom.xml`
- Create: `backend/src/main/resources/application-mysql.properties`

- [ ] **Step 1: Add MySQL dependency**

Add `com.mysql:mysql-connector-j` with runtime scope.

- [ ] **Step 2: Add MySQL profile properties**

Create `application-mysql.properties` with env placeholders:
- `MYSQL_HOST`
- `MYSQL_PORT`
- `MYSQL_DATABASE`
- `MYSQL_USERNAME`
- `MYSQL_PASSWORD`

Use `spring.jpa.hibernate.ddl-auto=update` and `spring.sql.init.mode=never`.

- [ ] **Step 3: Run config test and confirm GREEN**

Run: `mvn "-Dmaven.repo.local=.m2" -Dtest=DatabaseProfileConfigurationTest test`

Expected: tests pass.

### Task 3: Docs and Verification

**Files:**
- Modify: `README.md`
- Modify: `docs/04-本地运行与开发约定.md`
- Modify: `docs/05-阶段开发路线.md`

- [ ] **Step 1: Update docs**

Document MySQL opt-in run command:

```powershell
cd backend
$env:MYSQL_HOST='127.0.0.1'
$env:MYSQL_PORT='3306'
$env:MYSQL_DATABASE='travel_assistant'
$env:MYSQL_USERNAME='root'
$env:MYSQL_PASSWORD='your_password'
mvn "-Dmaven.repo.local=.m2" spring-boot:run "-Dspring-boot.run.profiles=mysql"
```

- [ ] **Step 2: Run backend tests**

Run: `mvn "-Dmaven.repo.local=.m2" test`

Expected: all tests pass.

- [ ] **Step 3: Run frontend build**

Run: `npm run build`

Expected: build succeeds.
