# Records Sample Webapp

Records is an example fork from `kodejava.org` which I have refactored and configured with maven and changing the ORM to mybatis.

It is a small CRUD webapp for music records (title, release date, artist, label) built on plain **Spring Framework 7.1 MVC** (XML configuration, no Spring Boot), **MyBatis**, **JSP** views and **MySQL**, packaged as a WAR for **Tomcat 11**.

## Requirements

- JDK 21
- Maven 3.9+ (the build enforces both)
- MySQL 8 (the app) and a reachable MySQL for the tests (see below)
- Docker, for the standalone deployment

## For database

```sql
CREATE DATABASE IF NOT EXISTS records CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

Sample schema and data: `src/test/resources/data/record.sql`. The app connects as user `travis` with an empty password.

The runtime connection is in `src/main/webapp/WEB-INF/jdbc.properties`. By default it points at the `mysql-v8` container over the Docker network (`mysql-v8:3306`); for a local Tomcat outside Docker, switch to the commented `localhost:3312` URL.

## Build and test

```
mvn clean verify
```

`RecordMapperTest` is an integration test against a live MySQL at `localhost:3310/records` (see `src/test/resources/org/kodejava/example/mybatis/Configuration.xml`).

## Dockeryzing

The image version matches the Maven project version (`2.0`).

```
mvn clean package
```

```
docker build -t cesardlentelgy/records-sample-webapp:2.0 -t cesardlentelgy/records-sample-webapp:latest .
```

```
docker run --name records-sample-webapp --network cesardl-bridge-network -p 8282:8080 -d cesardlentelgy/records-sample-webapp:2.0
```

The app is then at http://localhost:8282/records/
