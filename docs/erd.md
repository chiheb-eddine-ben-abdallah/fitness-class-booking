# Entity Relationship Diagram

```mermaid
erDiagram
    USERS {
        BIGINT id PK
        VARCHAR email UK
        VARCHAR password_hash
        VARCHAR full_name
        VARCHAR role
    }
    INSTRUCTORS {
        BIGINT id PK
        VARCHAR name
        VARCHAR bio
        VARCHAR specialty
        BIGINT user_id FK
    }
    ROOMS {
        BIGINT id PK
        VARCHAR name UK
        INT default_capacity
    }
    FITNESS_CLASSES {
        BIGINT id PK
        VARCHAR title
        VARCHAR description
        BIGINT instructor_id FK
        BIGINT room_id FK
        TIMESTAMP start_time
        TIMESTAMP end_time
        INT capacity
        BIGINT version
    }
    BOOKINGS {
        BIGINT id PK
        BIGINT fitness_class_id FK
        BIGINT member_id FK
        VARCHAR status
        TIMESTAMP booked_at
    }
    WAITLIST_ENTRIES {
        BIGINT id PK
        BIGINT fitness_class_id FK
        BIGINT member_id FK
        TIMESTAMP joined_at
        BOOLEAN promoted
    }

    USERS ||--o| INSTRUCTORS : "optional login link"
    INSTRUCTORS ||--o{ FITNESS_CLASSES : "teaches"
    ROOMS ||--o{ FITNESS_CLASSES : "hosts"
    FITNESS_CLASSES ||--o{ BOOKINGS : "has"
    USERS ||--o{ BOOKINGS : "books"
    FITNESS_CLASSES ||--o{ WAITLIST_ENTRIES : "queues"
    USERS ||--o{ WAITLIST_ENTRIES : "joins"
```

## Relationship Notes

- `FitnessClass` <-> `Booking`: Bidirectional `@OneToMany` / `@ManyToOne`. Confirmed bookings are counted via JPQL `COUNT(b)` where `status = CONFIRMED`.
- `FitnessClass` <-> `WaitlistEntry`: Bidirectional `@OneToMany` / `@ManyToOne`. Unpromoted entries (`promoted = false`) are ordered by `joinedAt ASC, id ASC`.
- `Instructor` <-> `User`: Optional `@OneToOne` link allowing an instructor account to log in and view rosters for their assigned classes.
- `FitnessClass.version`: `@Version` column for optimistic locking alongside `LockModeType.PESSIMISTIC_WRITE` during booking/cancellation transactions.
