# Security Architecture Note

1. **Password Hashing (`AuthService.java`)**:
   - Uses `org.mindrot:jbcrypt:0.4` (`BCrypt.gensalt(12)` — cost factor 12 >= 10).
   - Plaintext passwords are never persisted or logged; `User.passwordHash` is never included in REST DTOs.

2. **Session Management (`LoginServlet.java`, `LogoutServlet.java`, `web.xml`)**:
   - `web.xml` configures `<http-only>true</http-only>` session cookies (`FITNESS_JSESSIONID`) and `COOKIE` tracking mode.
   - `LoginServlet` invalidates any pre-existing session before creating a fresh `HttpSession` (`req.getSession(true)`) to prevent session fixation.
   - `LogoutServlet` clears `UserSession` and calls `session.invalidate()`.

3. **Authentication & Role Checks (`AuthenticationFilter.java`, `ApiAuthFilter.java`, `ClassService.java`)**:
   - Web routes under `/app/*` are guarded by `AuthenticationFilter` using `req.getSession(false)`. `/app/admin` requires `ADMIN`; `/app/roster` requires `ADMIN` or `INSTRUCTOR`.
   - REST endpoints under `/api/*` are guarded by `ApiAuthFilter` (session cookie or HTTP Basic auth), returning `401` if unauthenticated.
   - `ClassService.getRoster(...)` enforces that `INSTRUCTOR` users can only access rosters for classes where `fitnessClass.instructor.user.id` matches their own user ID.

4. **Ownership Checks (`BookingService.java`)**:
   - `BookingService.cancelBooking(...)` verifies that the caller is either `ADMIN` or the `Booking.member.id` owner, throwing `BusinessException.forbidden(...)` (`403`) otherwise.

5. **CSRF Protection (`CsrfSupport.java`, Servlets, JSPs)**:
   - Every state-changing HTML form includes a hidden `csrfToken` bound to the user's `HttpSession`.
   - All `POST` handlers validate the submitted token with constant-time `MessageDigest.isEqual(...)` and reject mismatches with `403`.

6. **XSS Escaping & Error Handling (`JSPs`, `SecurityHeadersFilter.java`, `web.xml`, `ExceptionMapper`s)**:
   - JSPs contain zero `<% %>` scriptlets and render dynamic values with JSTL `<c:out value="..." />` (HTML-escaped by default).
   - `SecurityHeadersFilter` sets `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`, `Referrer-Policy`, and `Content-Security-Policy`.
   - `web.xml` maps `403`, `404`, `500`, and `Throwable` to custom JSP error pages; JAX-RS `BusinessExceptionMapper` and `FallbackExceptionMapper` return clean JSON without stack traces.
