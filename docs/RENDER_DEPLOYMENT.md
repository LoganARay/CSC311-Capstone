# Arcade API deployment

## Run the arcade

Install JDK 25 and Maven, connect to the internet, and run these commands from the repository root.

```sh
git switch master
git pull origin master
mvn clean javafx:run
```

JavaFX connects over HTTPS to the hosted Spring Boot backend, which uses Azure SQL. Players do not need Azure credentials, a Render account, a local Spring Boot process, or an API URL override. The desktop defaults to the [Arcade API on Render](https://csc311-arcade-api.onrender.com). For local backend development, set `ARCADE_API_URL=http://localhost:8080` before starting JavaFX. Guest play and local run recovery work when the remote service is unavailable. Sign in again after an expired session or a Render restart.

## Database setup

Use the existing `CSC311-Arcade` Azure SQL database. Inspect its actual `dbo.player` and `dbo.game_results` schema before issuing any schema changes. The service expects the columns in [migration 001](database/migrations/001_arcade_history.sql) plus the credentials column and index in [migration 002](database/migrations/002_arcade_authentication.sql). Apply only approved changes with a database-owner connection. The backend does not apply migrations on startup.

The original `passW` column holds 20 characters. New accounts write a BCrypt hash to `password_bcrypt`. A successful legacy login writes the BCrypt hash to the new column and clears the old value in one statement. Existing account IDs and leaderboard rows are preserved. Before applying migration 002, resolve any duplicate username groups with the database owner. The migration stops if it finds duplicates.

Use a database-scoped service user with `SELECT` and `INSERT` on `dbo.player` and `dbo.game_results`, and column-level `UPDATE` on `dbo.player` for the supported score columns, `passW`, and `password_bcrypt`. Keep database ownership and schema changes with a separate account.

## Render

Use the existing `csc311-arcade-api` Docker web service in the ArcadeFrenzy project's Production environment. Use Virginia and the Starter compute plan at $7 per month. The root directory is `backend`, Docker context is `.`, and the build uses `./Dockerfile`. Keep the existing Docker command. On Commit auto-deploy tracks `master`, so applicable backend changes trigger a deployment. The repository settings are in [render.yaml](../render.yaml).

Keep the existing environment variables and values on the production service. These are the required settings for the backend:

| Variable | Value |
| --- | --- |
| `AZURE_SQL_URL` | `jdbc:sqlserver://csc311.database.windows.net:1433;databaseName=CSC311-Arcade;encrypt=true;trustServerCertificate=false;loginTimeout=30;` |
| `AZURE_SQL_USERNAME` | Restricted service login |
| `AZURE_SQL_PASSWORD` | Restricted service password |
| `CSC311_DEVELOPER_PLAYER_ID` | Verified numeric ID of the existing `JaskaranBhogal` account |

Opaque session tokens expire after 12 hours. The server stores only token digests in memory, revokes sessions on logout, and issues new sessions after a service restart. No signing secret is required.

Open **Connect → Outbound** on the Render service and use the listed ranges for Azure SQL. Add inclusive start/end rules scoped to the arcade database where possible. This service lists the shared Virginia ranges `74.220.49.0/24` and `74.220.57.0/24`. Use the current dashboard values when checking connectivity. SQL credentials and TLS still govern access.

Render probes `/actuator/health`. HTTP 200 and `UP` mean the API reached the expected Azure tables and could read the required columns. A failing probe includes sanitized SQL state and vendor code in the service logs. Check credentials, permissions, firewall rules, and missing migrations before redeploying.

## Local checks

```sh
mvn clean test
mvn -f backend/pom.xml clean verify
docker build -t csc311-arcade-api backend
```

The backend can also run locally with `mvn -f backend/pom.xml spring-boot:run` once its database environment variables are available. Supply database credentials to the backend process only.

The API binds account reads and submissions to the bearer session and rejects abandoned, ineligible, and unknown-mode results. The shipped desktop marks developer-assisted runs and excludes sandbox modes. Since gameplay runs on the desktop, the server cannot independently attest that scores reported by a modified client came from ordinary gameplay.
