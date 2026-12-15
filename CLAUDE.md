# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project

Records Sample Webapp — a small Spring MVC + MyBatis CRUD example (forked from kodejava.org), packaged as a WAR and deployed to Tomcat. It manages `Record` entities (title, release date, artist, label) via a single registration form.

## Commands

- Build / run tests: `mvn test` (also runs during `mvn package`). Requires Maven 3.9+ and JDK 21 (checked by maven-enforcer-plugin)
- Package WAR: `mvn package` → produces `target/records.war`
- Run a single test: `mvn test -Dtest=RecordMapperTest`
- Docker build: `docker build -t cesardlentelgy/records-sample-webapp:latest .`
- Docker run: `docker run --name records-sample-webapp --network cesardl-bridge-network -p 8282:8080 -d cesardlentelgy/records-sample-webapp:latest`

### Test prerequisites

`RecordMapperTest` is an integration test with **no mocking** — it opens a real MyBatis `SqlSession` against a live MySQL database and performs actual insert/delete operations against the `record` table. Before running tests, a MySQL instance must be reachable at `jdbc:mysql://localhost:3310/records` with user `travis` / empty password (see `src/test/resources/org/kodejava/example/mybatis/Configuration.xml`). Create the schema with:

```sql
CREATE DATABASE IF NOT EXISTS records CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

The runtime (non-test) datasource config lives separately in `src/main/webapp/WEB-INF/jdbc.properties`, pointed at the same `localhost:3310/records` database by default.

## Architecture

Classic layered Spring MVC + MyBatis webapp, XML-configured (no Spring Boot, no Java-based `@Configuration`):

- **Two Spring contexts**, wired via `web.xml`:
  - Root context (`WEB-INF/applicationContext.xml`, loaded by `ContextLoaderListener`): datasource (c3p0 `ComboPooledDataSource`), `DataSourceTransactionManager`, MyBatis `SqlSessionFactoryBean`, and `MapperScannerConfigurer` (auto-wires `persistence.*` mapper interfaces as beans).
  - Web context (`WEB-INF/dispatcher-servlet.xml`, loaded by `DispatcherServlet` mapped to `/app/*`): `@Controller`/`@Component` scanning, `mvc:annotation-driven`, JSP `InternalResourceViewResolver` (views resolved from `WEB-INF/jsp/*.jsp`), and the i18n `messageSource` (`WEB-INF/messages.properties`).
- **MyBatis mapping**: `RecordMapper` (interface in `persistence/`) is matched to `RecordMapper.xml` (SQL, in `src/main/resources/org/kodejava/example/mybatis/persistence/`) purely by matching namespace/package — there is no mapper implementation class. MyBatis's own settings/environment/typeAlias config is in `WEB-INF/mybatis/Configuration.xml` (runtime) vs. `src/test/resources/.../Configuration.xml` (test-only, separate datasource block).
- **Request flow**: `RegistrationController` (`/registration`) handles GET (list + blank form) and POST `/add`, `/update`, `/delete`, each re-rendering the same `registration.jsp` view with the full record list plus a fresh blank `Record` (id pre-generated via `UUID.randomUUID().hashCode()`, not DB-assigned). `RegistrationValidator` (Spring `Validator`) is invoked manually inside each controller method before any mutation.
- **Domain object** (`domain/Record`) is a plain mutable bean; `@DateTimeFormat(pattern = "dd/MM/yyyy")` on date fields drives JSP form binding/display.
- Logging is Log4j2 (`log4j2.xml`), not java.util.logging or Logback.
