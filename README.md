# Fitness Class Booking (PulseFit Studio)

A Jakarta EE 11 web application and JAX-RS REST API for scheduling fitness classes, managing studio capacity, booking spots, and handling automatic FIFO waitlist promotion. When a confirmed member cancels a booking for a full class, the earliest waitlisted member is atomically promoted to confirmed status within a single database transaction. The application enforces strict 3-layer separation (Web/REST -> Service -> Repository/JPA), session-based authentication with BCrypt password hashing, and server-side role and ownership authorization. Development and integration tests run against H2, while production targets PostgreSQL via a container-managed JTA datasource.

## Roles & Permissions

- **MEMBER**: Browse class schedule, book open spots, join waitlists for full classes, cancel own bookings, and view personal bookings and waitlist queue positions.
- **INSTRUCTOR**: View confirmed and waitlisted rosters for classes assigned to them.
- **ADMIN**: Manage fitness classes, instructors, and rooms; view all class rosters and runtime booking/promotion metrics; cancel any booking.

## Concurrency & Waitlist Promotion Design

`BookingService.cancelBooking(...)` executes inside a single `@Transactional` boundary:
1. Authorizes the actor (owner or `ADMIN`).
2. Acquires a **pessimistic write lock** (`LockModeType.PESSIMISTIC_WRITE`) on the `FitnessClass` row via `FitnessClassRepository.findByIdForUpdate(classId)`.
3. Marks the booking `CANCELLED`, checks remaining confirmed count against `capacity`, queries the earliest unpromoted `WaitlistEntry` ordered deterministically by `joinedAt ASC, id ASC`, marks it `promoted = true`, and persists a new `CONFIRMED` `Booking`.

**Why Pessimistic Locking (`PESSIMISTIC_WRITE`)?**
We chose `LockModeType.PESSIMISTIC_WRITE` on the `FitnessClass` row (in addition to `@Version` on `FitnessClass`) because concurrent cancellations at the exact same moment must serialize cleanly without double-promoting the same waitlisted member or skipping the head of the queue. Pessimistic row locking avoids retry storms under contention on popular classes and guarantees deterministic FIFO promotion in a single transaction.

## Bean Scopes Justification

- `@Stateless` (`BookingService`, `ClassService`, `AuthService`): Stateless EJB services are pooled, thread-safe, and provide clean JTA `@Transactional` boundaries without holding per-client state.
- `@SessionScoped` (`UserSession`): Holds the authenticated user's identity (`userId`, `email`, `fullName`, `role`) and session-bound CSRF token across HTTP requests for a single browser session.
- `@Singleton` + `@Startup` (`AppBootstrap`): Runs once at application startup to seed demo accounts/classes when the database is empty and maintains thread-safe `AtomicLong` counters for total bookings and waitlist promotions.
- `@ApplicationScoped` (Repositories): Stateless DAO/repository beans wrapping `@PersistenceContext(unitName = "fitnessPU") EntityManager` shared across the application.

## Running in Development (H2)

1. Ensure JDK 17+ and Maven 3.9+ are installed, plus **WildFly 36+** (or **Payara 7+**).
2. Build the WAR:
   ```bash
   mvn clean package
   ```
3. Deploy `target/fitness-class-booking.war` to WildFly (`standalone/deployments/`). WildFly's default `java:jboss/datasources/ExampleDS` (H2) is configured in `persistence.xml` (`fitnessPU`).
4. Open `http://localhost:8080/fitness-class-booking/login`.

## Running Tests

Run unit tests (Mockito), H2 JPQL integration tests (including the waitlist promotion sequence), and JAX-RS resource tests:
```bash
mvn test
```

## Production Deployment (PostgreSQL)

1. Create a PostgreSQL database (e.g., `fitness_db`) and a dedicated database user with least-privilege permissions.
2. Apply your schema migration / DDL to PostgreSQL (production uses `hibernate.hbm2ddl.auto=validate` and will not auto-alter tables).
3. Configure the PostgreSQL JDBC driver module and JTA datasource `java:jboss/datasources/FitnessPostgresDS` in WildFly/Payara using environment variables (`DB_URL`, `DB_USER`, `DB_PASSWORD`)—never hardcode credentials in `persistence.xml` or source files.
4. Select `fitnessPU-prod` in your deployment configuration (or swap the `unitName` / WildFly datasource mapping).
5. Build with `mvn clean package` and deploy `target/fitness-class-booking.war` behind HTTPS/TLS.

## Demo Accounts (Seeded on Empty DB)

| Role | Email | Password |
| :--- | :--- | :--- |
| ADMIN | `admin@fitness.local` | `Admin1234!` |
| INSTRUCTOR | `maya@fitness.local` | `Coach1234!` |
| INSTRUCTOR | `carlos@fitness.local` | `Coach1234!` |
| MEMBER | `alice@fitness.local` | `Member1234!` |
| MEMBER | `bob@fitness.local` | `Member1234!` |
| MEMBER | `claire@fitness.local` | `Member1234!` |

## REST API

Full endpoint contracts, JSON examples, and status codes are documented in [docs/api.md](docs/api.md). An executable HTTP request collection is provided in [api/requests.http](api/requests.http).

## Known Limitations

- No email/SMS notification delivery when a waitlisted member is promoted (status is reflected immediately in "My Bookings" and the REST API).
- Production schema DDL must be applied externally prior to deployment because `fitnessPU-prod` enforces `hibernate.hbm2ddl.auto=validate`.
