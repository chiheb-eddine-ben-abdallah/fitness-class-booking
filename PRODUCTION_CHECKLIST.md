# Production Deployment Checklist

- [x] **No hardcoded production credentials**: `fitnessPU-prod` in `src/main/resources/META-INF/persistence.xml` delegates connection details to the container JTA datasource `java:jboss/datasources/FitnessPostgresDS` (configured via environment variables on WildFly/Payara).
- [x] **PostgreSQL configured for production**: `fitnessPU-prod` specifies `org.hibernate.dialect.PostgreSQLDialect` and `org.postgresql:postgresql` dependency.
- [x] **Safe schema validation**: `fitnessPU-prod` sets `hibernate.hbm2ddl.auto` to `validate` (never `update` or `create-drop`).
- [x] **HttpOnly session cookies**: `src/main/webapp/WEB-INF/web.xml` sets `<http-only>true</http-only>` and `<tracking-mode>COOKIE</tracking-mode>`.
- [x] **Session fixation & logout invalidation**: `LoginServlet` invalidates the prior session before creating a new one; `LogoutServlet` calls `session.invalidate()`.
- [x] **BCrypt cost >= 10**: `AuthService` uses `BCrypt.gensalt(12)`.
- [x] **No stack traces exposed**: `web.xml` maps `403`, `404`, `500`, and `Throwable` to custom error JSPs; JAX-RS `FallbackExceptionMapper` returns generic JSON on 500.
- [x] **CSRF & XSS protections**: Session-bound CSRF tokens validated on all POST forms; JSTL `<c:out>` escaping with zero scriptlets; `SecurityHeadersFilter` active.

## Backup & Restore Steps (PostgreSQL)

- **Backup**:
  ```bash
  pg_dump -h "$DB_HOST" -U "$DB_USER" -F c -f "fitness_backup_$(date +%F).dump" "$DB_NAME"
  ```
- **Restore**:
  ```bash
  pg_restore -h "$DB_HOST" -U "$DB_USER" -d "$DB_NAME" --clean --if-exists fitness_backup_YYYY-MM-DD.dump
  ```
