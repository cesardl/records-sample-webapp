# Records Sample Webapp

Records is an example fork from `kodejava.org` which I have refactored and configured with maven and changing the ORM to mybatis.

It is a small CRUD webapp for music records (title, release date, artist, label) built on plain **Spring Framework 7.1 MVC** (XML configuration, no Spring Boot), **MyBatis**, **JSP** views and **MySQL**, packaged as a WAR for **Tomcat 11**.

## Requirements

- JDK 21
- Maven 3.9+ (the build enforces both)
- MySQL 9 (the app) and a reachable MySQL for the tests (see below)
- Docker, for the standalone deployment

## For database

```sql
CREATE DATABASE IF NOT EXISTS records CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'records'@'%' IDENTIFIED BY '<password>' REQUIRE SSL;
GRANT ALL PRIVILEGES ON records.* TO 'records'@'%';
```

Run it as root. Sample schema and data: `src/test/resources/data/record.sql`.

A `record` table created before the dates became `DATE` columns needs this once. Back it up first: it drops the time of day.

```sql
SET time_zone = 'America/Lima'; -- the zone the dates were saved in
ALTER TABLE record MODIFY release_date DATE, MODIFY created DATE, MODIFY modified DATE;
```

The app has its own account, `records`. Choose a password (`openssl rand -hex 24`) and put the same value in `.env` (copy `.env.example`), which git ignores. The app and the tests read it from the `APP_JDBC_PASSWORD` environment variable. `REQUIRE SSL` makes the server refuse the account without encryption. The host is `'%'` rather than `'localhost'` because connections into the MySQL container arrive from Docker's network.

The runtime connection is in `src/main/webapp/WEB-INF/jdbc.properties`. By default it points at the `mysql-v9` container's published port (`localhost:3314`), for a local Tomcat outside Docker. The Docker image overrides the address with the `APP_JDBC_URL` environment variable, so nothing has to change before packaging.

## Build and test

The tests need `APP_JDBC_PASSWORD`. Load it from `.env` first:

```
set -a; . ./.env; set +a      # Git Bash
$env:APP_JDBC_PASSWORD = (Get-Content .env) -match '^APP_JDBC_PASSWORD=' -replace '^APP_JDBC_PASSWORD='   # PowerShell
```

In IntelliJ, add it to the environment variables of the run configuration.

```
mvn clean verify
```

`RecordMapperTest` is an integration test against a live MySQL 9 at `localhost:3314/records` (the `mysql-v9` container's published port; see `src/test/resources/org/kodejava/example/mybatis/Configuration.xml`), seeded with `src/test/resources/data/record.sql`.

## CI and code analysis

GitHub Actions (`.github/workflows/build.yml`) runs on every push to `master`, on pull requests and on demand:

- **build**: starts a MySQL 9.7.4.1 service on port 3314, seeds it (database, `records` user, `record.sql`), runs `mvn clean verify` (enforcer rules, tests, JaCoCo coverage) and then `mvn sonar:sonar`, which sends the analysis and coverage to [SonarQube Cloud](https://sonarcloud.io/project/overview?id=org.kodejava.example.mybatis.records). The analysis step is skipped when the `SONAR_TOKEN` secret is not available (fork and Dependabot pull requests), so those still build and test.
- **dependency-graph** (pushes only): submits the full Maven dependency tree so Dependabot also covers transitive dependencies.

Sonar settings (`sonar.host.url`, `sonar.organization`, `sonar.projectKey`, exclusions) live in the `pom.xml` `<properties>`; the SonarScanner for Maven derives name, version, sources, test reports and the JaCoCo XML report on its own.

Run an analysis from your machine (after `mvn clean verify`, with a token in the `SONAR_TOKEN` environment variable):

```
mvn sonar:sonar
```

Against a local SonarQube server instead:

```
mvn sonar:sonar -Dsonar.host.url=http://localhost:9000 -Dsonar.token=<your-local-token>
```

## Dockeryzing

The image version matches the Maven project version (`2.0`).

```
mvn clean package
```

```
docker build -t cesardlentelgy/records-sample-webapp:2.0 -t cesardlentelgy/records-sample-webapp:latest .
```

```
docker run --name records-sample-webapp --env-file .env -p 127.0.0.1:8285:8080 -d cesardlentelgy/records-sample-webapp:2.0
```

The app is then at http://localhost:8285/records/ on this computer, or at https://records.lab.cesardl.dev on any device in the Tailscale network. HTTPS comes from the Nginx gateway, kept outside this repository, which expects the app on port 8285.
