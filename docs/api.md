# REST API Documentation (`/api`)

All endpoints return JSON DTOs only (JPA entities are never serialized).
Authentication is supported via either an active HTTP session cookie (`FITNESS_JSESSIONID`) or HTTP `Authorization: Basic <base64(email:password)>`.

## Error Response Format

```json
{
  "status": 409,
  "error": "Conflict",
  "message": "Class is full. Please join the waitlist.",
  "timestamp": "2026-12-27T20:30:00Z"
}
```

---

## Endpoints

### 1. List Classes
`GET /api/classes?date=YYYY-MM-DD` (Public; `date` query parameter is optional)

- **200 OK**:
```json
[
  {
    "id": 1,
    "title": "Morning Vinyasa Flow",
    "description": "Energizing 60-minute flow focused on breath and core stability.",
    "instructorName": "Maya Lin",
    "roomName": "Studio A - Zenith",
    "startTime": "2026-12-27T09:00",
    "endTime": "2026-12-27T10:00",
    "capacity": 15,
    "confirmedCount": 1,
    "waitlistCount": 0,
    "spotsRemaining": 14
  }
]
```
- **400 Bad Request**: Invalid `date` format.

---

### 2. Book a Spot
`POST /api/classes/{id}/bookings` (Authenticated)

- **201 Created**:
```json
{
  "id": 12,
  "classId": 1,
  "classTitle": "Morning Vinyasa Flow",
  "memberId": 4,
  "memberName": "Alice Johnson",
  "status": "CONFIRMED",
  "bookedAt": "2026-12-27T20:31:10.123"
}
```
- **401 Unauthorized**: Missing or invalid credentials.
- **404 Not Found**: Class not found.
- **409 Conflict**: Class is full or member already has a confirmed booking.

---

### 3. Join Waitlist
`POST /api/classes/{id}/waitlist` (Authenticated)

- **201 Created**:
```json
{
  "id": 5,
  "classId": 2,
  "classTitle": "Express HIIT Burn",
  "memberId": 6,
  "memberName": "Claire Dubois",
  "joinedAt": "2026-12-27T20:32:00.456",
  "position": 1
}
```
- **401 Unauthorized**: Missing or invalid credentials.
- **404 Not Found**: Class not found.
- **409 Conflict**: Class still has open spots, member already booked, or member already on waitlist.

---

### 4. Cancel Booking (Triggers Waitlist Promotion)
`DELETE /api/bookings/{id}` (Authenticated: booking owner or `ADMIN`)

- **204 No Content**: Booking cancelled and earliest waitlisted member (if any) promoted atomically.
- **401 Unauthorized**: Missing or invalid credentials.
- **403 Forbidden**: Caller is neither the booking owner nor an `ADMIN`.
- **404 Not Found**: Booking not found.
- **409 Conflict**: Booking is already cancelled.

---

### 5. View Class Roster
`GET /api/classes/{id}/roster` (Authenticated: `ADMIN` or assigned `INSTRUCTOR`)

- **200 OK**:
```json
{
  "classId": 2,
  "classTitle": "Express HIIT Burn",
  "capacity": 2,
  "confirmedCount": 2,
  "confirmedMembers": [
    {
      "memberId": 4,
      "fullName": "Alice Johnson",
      "email": "alice@fitness.local",
      "timestamp": "2026-12-27T18:00:00",
      "position": null
    }
  ],
  "waitlist": [
    {
      "memberId": 6,
      "fullName": "Claire Dubois",
      "email": "claire@fitness.local",
      "timestamp": "2026-12-27T18:05:00",
      "position": 1
    }
  ]
}
```
- **401 Unauthorized**: Missing or invalid credentials.
- **403 Forbidden**: Caller is a `MEMBER` or an `INSTRUCTOR` not assigned to this class.
- **404 Not Found**: Class not found.
