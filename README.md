# Intelligent Power Theft Detection System

A Spring Boot and MySQL application for managing electricity consumers, recording meter readings, identifying consumption patterns that warrant human review, and visualizing those readings in a browser dashboard. Suspicious activity is only an indicator for investigation; this software cannot determine whether actual theft has occurred.

## Development plan

1. Inspect the existing workspace and check the Java, Maven, and MySQL setup without changing other projects.
2. Create this isolated Spring Boot project and document safe database configuration.
3. Implement authenticated users, roles, consumer records, readings, alerts, and detection history.
4. Add validated REST APIs, configurable anomaly detection, reports, and simulated readings.
5. Build a browser dashboard that calls the real APIs.
6. Run automated tests and a Maven package build; document anything that depends on local setup.

## Project layout

- `src/main/java/com/example/powertheft/PowerTheftApplication.java` starts the Spring Boot application.
- `config/` contains role-based access rules, signed login tokens, and optional administrator setup.
- `controller/` exposes the REST API; `service/` contains application and detection logic.
- `entity/` and `repository/` map and query users, consumers, readings, alerts, and detection history.
- `dto/` defines validated API requests and explicit response shapes.
- `src/main/resources/application.properties` reads the MySQL connection details from environment variables.
- `src/main/resources/static/` contains the HTML, CSS, and JavaScript dashboard served by Spring Boot.
- `src/test/` tests detection behavior and the application against an embedded H2 database.
- `pom.xml` declares Java, Spring Boot, and database/test dependencies.

## Requirements and setup

This project targets Java 25 and includes its own Maven wrapper. Standalone `mvn` and `mysql` commands are not on PATH.

1. Install MySQL 8 and Java 25 or newer. Create an empty database named `power_theft_detection` using your preferred MySQL client.
2. In PowerShell, set the connection environment variables using credentials for your own MySQL installation. Do not commit credentials:

   ```powershell
   $env:DB_URL = "jdbc:mysql://localhost:3306/power_theft_detection"
   $env:DB_USERNAME = "root"
   $env:DB_PASSWORD = "your-local-mysql-password"
   $env:JWT_SECRET = "replace-this-with-a-random-secret-at-least-32-characters"
   ```

3. To enable the first administrator, set both bootstrap variables before starting the application. This account is created only when the email is not already registered:

   ```powershell
   $env:BOOTSTRAP_ADMIN_EMAIL = "admin@example.com"
   $env:BOOTSTRAP_ADMIN_PASSWORD = "use-a-unique-strong-password"
   ```

   Once you have logged in and confirmed that the account exists, remove the bootstrap variables from your environment. Public registration always creates a `USER`; it cannot grant administrator access.

4. From this project directory, start the application with the database-independent dev profile:

   ```powershell
   .\mvnw.cmd -Pdev spring-boot:run "-Dspring-boot.run.profiles=dev"
   ```

5. Open <http://localhost:8080/> and log in using the administrator credentials or register a user account.
6. Run the tests and create the executable JAR:

   ```powershell
   .\mvnw.cmd test
   .\mvnw.cmd package
   ```

The Maven `dev` profile adds H2 to the runtime classpath only for development; the Spring `dev` profile uses an in-memory database that is discarded when the application stops. To use MySQL instead, start without the Maven or Spring `dev` profiles after configuring the database environment variables above. Tests use H2 automatically.

`JWT_SECRET` must be a high-entropy secret of at least 32 characters. `spring.jpa.hibernate.ddl-auto=update` is convenient for local learning, but use reviewed schema migrations for a production deployment. Do not expose this development application or its simulated readings as an operational utility theft-detection service.

## Detection logic

For each new reading, the system compares consumption (in kWh) with the mean of up to the five most recent readings for that consumer. It skips detection when it has no prior readings or the baseline is below the configurable `DETECTION_MINIMUM_BASELINE_KWH`. Otherwise it records a potentially suspicious high or low variation when the percentage difference reaches `DETECTION_VARIATION_PERCENT` (80% by default).

Every ingested reading receives a detection-history record, including readings with insufficient baseline data. A suspicious result creates an administrator-reviewable alert. This simple configurable rule is a demonstration, not a validated theft classifier: it does not account for meter faults, weather, occupancy, tariffs, or other real-world explanations.

## API overview

All `/api/**` endpoints other than registration and login require the bearer token returned by login. Add it as `Authorization: Bearer <token>`. Administrator-only endpoints require an `ADMIN` role.

| Method and path | Access | Purpose |
|---|---|---|
| `POST /api/auth/register` | Public | Register a user; public requests cannot choose their role. |
| `POST /api/auth/login` | Public | Return a signed bearer token. |
| `GET, POST /api/consumers` | Admin | List or create consumers. |
| `GET, PUT, DELETE /api/consumers/{id}` | Admin | Read, update, or delete a consumer without readings. |
| `GET, POST /api/readings` | Admin | List readings or create a manual meter reading. |
| `POST /api/readings/simulate` | Admin | Create clearly labelled simulated IoT readings. |
| `GET /api/detection/history` | Admin | Read normal and suspicious detection results with their explanations. |
| `GET /api/alerts` | Admin | List suspicious-activity alerts. |
| `PATCH /api/alerts/{id}/review` | Admin | Mark an alert as reviewed. |
| `GET /api/dashboard` | Authenticated | Read totals, normal/suspicious counts, alerts, and a seven-day chart. |
| `GET /api/reports/daily?date=YYYY-MM-DD` | Authenticated | Read one day's consumer totals and suspicious readings. |
| `GET /api/reports/monthly?year=YYYY&month=M` | Authenticated | Read one month's consumer totals and suspicious readings. |

Meter readings must have a positive consumer ID and a non-negative kWh value. Omit `recordedAt` to use the current time. Normal manual requests are stored as `MANUAL`; incoming readings can specify `SMART_METER`. Simulation requests are always stored as `SIMULATED`. There is no unauthenticated or anonymous meter-ingestion endpoint.

Example requests (replace `<token>`):

```http
POST /api/consumers
Authorization: Bearer <token>
Content-Type: application/json

{"name":"Sample Consumer","address":"10 Main Street","meterNumber":"MTR-1001"}
```

```http
POST /api/readings/simulate
Authorization: Bearer <token>
Content-Type: application/json

{"consumerId":1,"count":3,"includeAnomaly":true}
```

The optional `includeAnomaly` option intentionally inserts an anomalous simulated reading so the alert workflow can be demonstrated. It is not evidence of actual theft.

## Testing

`.\mvnw.cmd test` runs JUnit unit tests for normal, high, low, and unavailable-baseline detection and Spring MVC integration tests against H2. It does not depend on MySQL or modify the MySQL database. `.\mvnw.cmd package` additionally verifies that the application can be packaged. Real MySQL startup requires your own `DB_PASSWORD` and an existing `power_theft_detection` database.
