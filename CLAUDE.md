# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project

Records Sample Webapp — a small Spring MVC + MyBatis CRUD example (forked from kodejava.org), packaged as a WAR and deployed to Tomcat. It manages `Record` entities (title, release date, artist, label) via a single registration form.

Stack: Spring Framework 7.1 (plain, **no Spring Boot** — the enforcer bans `org.springframework.boot`), MyBatis 3.5 + mybatis-spring 4.x, c3p0 pool, MySQL Connector/J, JSP + JSTL, Log4j2, Tomcat 11 (Servlet 6.1 / Jakarta EE 11), Java 21. Spring module versions come from `spring-framework-bom` (property `spring-framework.version`).

## Commands

- Build / run tests: `mvn test` (also runs during `mvn package`). Requires Maven 3.9+ and JDK 21 (checked by maven-enforcer-plugin, which also checks dependency convergence)
- Full check: `mvn clean verify`
- Package WAR: `mvn package` → produces `target/records.war`
- Run a single test: `mvn test -Dtest=RecordMapperTest`
- Docker build (image tag = Maven project version): `docker build -t cesardlentelgy/records-sample-webapp:2.0 -t cesardlentelgy/records-sample-webapp:latest .`
- Docker run: `docker run --name records-sample-webapp --network cesardl-bridge-network -p 8282:8080 -d cesardlentelgy/records-sample-webapp:2.0` → http://localhost:8282/records/

When bumping the version, keep `pom.xml` `<version>`, `sonar-project.properties` `sonar.projectVersion` and the Docker tag in the docs aligned.

### Test prerequisites

`RecordMapperTest` is an integration test with **no mocking** — it opens a real MyBatis `SqlSession` against a live MySQL database and performs actual insert/delete operations against the `record` table. Before running tests, a MySQL instance must be reachable at `jdbc:mysql://localhost:3310/records` with user `travis` / empty password (see `src/test/resources/org/kodejava/example/mybatis/Configuration.xml`). `RegistrationValidatorTest` is a plain unit test. Create the schema with:

```sql
CREATE DATABASE IF NOT EXISTS records CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

Sample schema/data: `src/test/resources/data/record.sql`.

The runtime (non-test) datasource config lives separately in `src/main/webapp/WEB-INF/jdbc.properties`. It points at `mysql-v8:3306` (the MySQL 8 container on `cesardl-bridge-network`) for the Docker deployment; the commented `localhost:3312` URL is for running Tomcat locally.

## Architecture

Classic layered Spring MVC + MyBatis webapp, XML-configured (no Spring Boot, no Java-based `@Configuration`):

- **Two Spring contexts**, wired via `web.xml`:
  - Root context (`WEB-INF/applicationContext.xml`, loaded by `ContextLoaderListener`): datasource (c3p0 `ComboPooledDataSource`; `c3p0.properties` enforces the by-name instantiation whitelist), `DataSourceTransactionManager`, MyBatis `SqlSessionFactoryBean`, and `MapperScannerConfigurer` (auto-wires `persistence.*` mapper interfaces as beans).
  - Web context (`WEB-INF/dispatcher-servlet.xml`, loaded by `DispatcherServlet` mapped to `/app/*`): `@Controller`/`@Component` scanning, `mvc:annotation-driven` (deprecated namespace in Spring 7, still supported), JSP `InternalResourceViewResolver` (views resolved from `WEB-INF/jsp/*.jsp`), and the i18n `messageSource` (basename `/WEB-INF/messages` → `WEB-INF/messages.properties`).
- **MyBatis mapping**: `RecordMapper` (interface in `persistence/`) is matched to `RecordMapper.xml` (SQL, in `src/main/resources/org/kodejava/example/mybatis/persistence/`) purely by matching namespace/package — there is no mapper implementation class. MyBatis's own settings/environment/typeAlias config is in `WEB-INF/mybatis/Configuration.xml` (runtime) vs. `src/test/resources/.../Configuration.xml` (test-only, separate datasource block).
- **Request flow**: `RegistrationController` (`/registration`) handles GET (list + blank form) and POST `/add`, `/update`, `/delete`, each re-rendering the same `registration.jsp` view with the full record list plus a fresh blank `Record`. Ids are assigned by MySQL `AUTO_INCREMENT` (the insert uses `useGeneratedKeys`). `RegistrationValidator` (Spring `Validator`) is invoked manually inside each controller method before any mutation; its rules mirror the table (title ≤ 255 characters, artist/label ids 1..2147483647), with HTML5 attributes in the JSP as the browser-side layer.
- **Domain object** (`domain/Record`) is a plain mutable bean; `@DateTimeFormat(pattern = "dd/MM/yyyy")` on date fields drives JSP form binding/display.
- **Front end**: Bootstrap 3 + bootstrap-datepicker from CDNs; `resources/registration.js` fills the form from a clicked table row.
- Logging is Log4j2 (`log4j2.xml`, root at `debug`, `com.mchange` at `info`), not java.util.logging or Logback. Spring 7 logs through commons-logging 1.3, which routes to Log4j2.
