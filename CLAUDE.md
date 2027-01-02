# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project

Records Sample Webapp — a small Spring MVC + MyBatis CRUD example (forked from kodejava.org), packaged as a WAR and deployed to Tomcat. It manages `Record` entities (title, release date, artist, label) via a single registration form.

Stack: Spring Framework 7.1 (plain, **no Spring Boot** — the enforcer bans `org.springframework.boot`), MyBatis 3.5 + mybatis-spring 4.x, c3p0 pool, MySQL Connector/J, JSP + JSTL, Log4j2, Tomcat 11 (Servlet 6.1 / Jakarta EE 11), Java 21. Spring module versions come from `spring-framework-bom` (property `spring-framework.version`).

## Commands

- Build / run tests: `mvn test` (also runs during `mvn package`). They need `APP_JDBC_PASSWORD` in the environment; `README.md` has the line that loads it from `.env`. Requires Maven 3.9+ and JDK 21 (checked by maven-enforcer-plugin, which also checks dependency convergence)
- Full check: `mvn clean verify`
- Package WAR: `mvn package` → produces `target/records.war`
- Run a single test: `mvn test -Dtest=RecordMapperTest`
- Docker build (image tag = Maven project version): `docker build -t cesardlentelgy/records-sample-webapp:2.0 -t cesardlentelgy/records-sample-webapp:latest .`
- Docker run: `docker run --name records-sample-webapp --env-file .env -p 127.0.0.1:8285:8080 -d cesardlentelgy/records-sample-webapp:2.0` → https://records.lab.cesardl.dev from any device on the Tailscale network, or http://localhost:8285/ on this computer only. HTTPS is handled by the Nginx gateway, kept outside this repository; if the port changes, change it there too

- SonarQube analysis: `mvn sonar:sonar` after `verify` (needs `SONAR_TOKEN`; local server: add `-Dsonar.host.url=http://localhost:9000 -Dsonar.token=...`)

When bumping the version, change `pom.xml` `<version>` and the Docker tag in the docs together (Sonar takes its version from the pom).

### CI and code analysis

- `.github/workflows/build.yml` (push to `master`, pull requests, manual): job **build** runs a `mysql:9.7.4.1` service published on **3314** (the port the test config uses), seeds it with the `records` user (throwaway password) and `record.sql`, then `mvn -B -ntp clean verify` and `mvn -B -ntp sonar:sonar`. The Sonar step runs only when the `SONAR_TOKEN` secret is set (`if: env.SONAR_TOKEN != ''`, token at job level), so fork and Dependabot PRs still build and test. Job **dependency-graph** (pushes only) submits the Maven dependency tree for Dependabot.
- Analysis uses the SonarScanner for Maven (`sonar-maven-plugin`, pinned in `<pluginManagement>`), not the standalone CLI. Settings are in `pom.xml` `<properties>`: SonarQube Cloud, organization `cesardl-github`, project key `org.kodejava.example.mybatis.records`, plus `sonar.exclusions` for JSP/HTML/CSS. There is no `sonar-project.properties` (the Maven scanner ignores it).
- Coverage comes from the JaCoCo plugin (`prepare-agent` + `report` during `verify`) at the default `target/site/jacoco/jacoco.xml`.
- Actions are pinned to commit SHAs (tag in a comment). Keep the CI MySQL image on the same version as the local `mysql-v9` container (currently 9.7.4.1). Automatic Analysis must stay off in SonarQube Cloud, or CI analysis is rejected.

### Test prerequisites

`RecordMapperTest` is an integration test with **no mocking** — it opens a real MyBatis `SqlSession` against a live MySQL database and performs actual insert/delete operations against the `record` table, and expects the seeded record with id 231. Before running tests, MySQL 9 must be reachable at `jdbc:mysql://localhost:3314/records` (the `mysql-v9` container's published port; CI publishes its service on the same port) with user `records` and the password from the `APP_JDBC_PASSWORD` environment variable (see `src/test/resources/org/kodejava/example/mybatis/Configuration.xml`; the test passes the environment to MyBatis, which fills in `${APP_JDBC_PASSWORD}`). `RegistrationValidatorTest` and `RegistrationControllerTest` (MockMvc with a fake mapper) need no database. Create the schema and the account as root with:

```sql
CREATE DATABASE IF NOT EXISTS records CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'records'@'%' IDENTIFIED BY '<password>' REQUIRE SSL;
GRANT ALL PRIVILEGES ON records.* TO 'records'@'%';
```

The password goes in `.env` (copy `.env.example`; git ignores `.env`). Never write it in a committed file.

Sample schema/data: `src/test/resources/data/record.sql`.

The runtime (non-test) datasource config lives separately in `src/main/webapp/WEB-INF/jdbc.properties`. It points at `localhost:3314` (the `mysql-v9` container's published port) for running Tomcat locally. Spring resolves its placeholders against environment variables first, so `APP_JDBC_URL` and `APP_JDBC_PASSWORD` win over the file. The Docker image sets `APP_JDBC_URL` to `host.docker.internal:3314` (`localhost` inside the app container is the container itself).

## Architecture

Classic layered Spring MVC + MyBatis webapp, XML-configured (no Spring Boot, no Java-based `@Configuration`):

- **Two Spring contexts**, wired via `web.xml`:
  - Root context (`WEB-INF/applicationContext.xml`, loaded by `ContextLoaderListener`): datasource (c3p0 `ComboPooledDataSource`; `c3p0.properties` enforces the by-name instantiation whitelist), `DataSourceTransactionManager`, MyBatis `SqlSessionFactoryBean`, and `MapperScannerConfigurer` (auto-wires `persistence.*` mapper interfaces as beans).
  - Web context (`WEB-INF/dispatcher-servlet.xml`, loaded by `DispatcherServlet` mapped to `/app/*`): `@Controller`/`@Component` scanning, `mvc:annotation-driven` (deprecated namespace in Spring 7, still supported), JSP `InternalResourceViewResolver` (views resolved from `WEB-INF/jsp/*.jsp`), and the i18n `messageSource` (basename `/WEB-INF/messages` → `WEB-INF/messages.properties`).
- **MyBatis mapping**: `RecordMapper` (interface in `persistence/`) is matched to `RecordMapper.xml` (SQL, in `src/main/resources/org/kodejava/example/mybatis/persistence/`) purely by matching namespace/package — there is no mapper implementation class. MyBatis's own settings/environment/typeAlias config is in `WEB-INF/mybatis/Configuration.xml` (runtime) vs. `src/test/resources/.../Configuration.xml` (test-only, separate datasource block).
- **Context path**: the app runs at the root (`/`); the Docker image deploys the WAR as `ROOT.war`. `index.jsp` forwards `/` to the form. Build links with `<c:url>`, never with a fixed prefix.
- **Request flow**: `RegistrationController` (`/registration`) handles GET (list + blank form) and POST `/add`, `/update`, `/delete`, each redirecting to the GET after a successful write (so a refresh does not repeat it). When validation fails, `/add` and `/update` re-render `registration.jsp` with the submitted record and its errors. The JSP posts to `/update` when the record has an id and to `/add` otherwise. `/delete` needs only the id. Ids are assigned by MySQL `AUTO_INCREMENT` (the insert uses `useGeneratedKeys`). `RegistrationValidator` (Spring `Validator`) is invoked manually in `/add` and `/update` before any mutation; its rules mirror the table (title ≤ 255 characters, artist/label ids 1..2147483647), with HTML5 attributes in the JSP as the browser-side layer.
- **Domain object** (`domain/Record`) is a plain mutable bean. Its dates are `LocalDate` on `DATE` columns, so no time zone conversion applies; `@DateTimeFormat(pattern = "dd/MM/yyyy")` drives form binding and display (the table uses `spring:eval`), and the date picker in the JSP repeats the format. The form's default dates are "today" in the JVM's zone, which the Dockerfile sets with `TZ=America/Lima`.
- **Front end**: Bootstrap 3 + bootstrap-datepicker from CDNs; `resources/registration.js` fills the form from a clicked table row.
- Logging is Log4j2 (`log4j2.xml`, root at `debug`, `com.mchange` at `info`), not java.util.logging or Logback. Spring 7 logs through commons-logging 1.3, which routes to Log4j2.
