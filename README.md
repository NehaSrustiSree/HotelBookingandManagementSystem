# Aurelia Hotel Booking and Management System

A Java 21 / Spring Boot REST API and responsive React frontend for hotel room discovery, reservations, simulated payment, guest profiles, check-in/out, invoices, housekeeping, reviews, and admin metrics.

## Stack

- Java 21, Spring Boot 3.4, Spring Security JWT, Spring Data JPA
- MySQL 8 and Flyway schema migrations
- React 19, Vite, Tailwind CSS
- OpenAPI/Swagger UI, PDFBox invoices, JUnit 5 and Mockito
- Docker Compose for local services

## Start with Docker Compose

1. Copy `.env.example` to `.env`.
2. Replace all password/secret placeholders. `JWT_SECRET` must have at least 32 UTF-8 bytes; the bootstrap admin password must have at least 12 characters.
3. Run `docker compose up --build`.
4. Open the frontend at <http://localhost:5173>. Swagger UI is at <http://localhost:8080/swagger-ui/index.html>.

The database schema and sample room inventory are installed automatically. Set `APP_ADMIN_EMAIL` and `APP_ADMIN_PASSWORD` in `.env` to provision the initial administrator on first startup. The admin account is created only if that email is not already registered; changing the environment password does not reset an existing account. Password reset email requires SMTP settings (`SPRING_MAIL_HOST`, `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD`); the endpoint reports an explicit service-unavailable error when mail is not configured.

## Run locally

Requirements: Java 21, Maven 3.9+, Node.js 20+, and MySQL 8.

Set `DB_URL`, `DB_USER`, `DB_PASSWORD`, and `JWT_SECRET` in the environment. `JWT_SECRET` must contain at least 32 bytes. Optionally set `APP_ADMIN_EMAIL`, `APP_ADMIN_PASSWORD`, and `APP_ADMIN_NAME`. Start the API with `mvn spring-boot:run`, then run `npm install` and `npm run dev` from `frontend/`.

The Vite development server proxies `/api` to `http://localhost:8080`. Adjust `CORS_ALLOWED_ORIGINS` if serving the frontend from a different origin.

## Main API routes

| Area | Routes |
|---|---|
| Auth | `POST /api/auth/register`, `POST /api/auth/login`, `POST /api/auth/forgot-password`, `POST /api/auth/reset-password` |
| Rooms | `GET /api/rooms`, `GET /api/rooms/available`, `GET /api/rooms/{id}` |
| Room administration | `POST`, `PUT`, `DELETE /api/rooms[/{id}]` (ADMIN) |
| Bookings | `POST /api/bookings`, `GET /api/bookings/my-bookings`, `GET /api/bookings/{reference}`, `PATCH /api/bookings/{reference}/cancel` |
| Reception | `POST /api/reception/bookings` (front-desk booking), `GET /api/bookings`, `PATCH /api/reception/bookings/{id}/check-in`, `PATCH /api/reception/bookings/{id}/check-out` |
| Payments | `POST /api/payments`, `GET /api/payments/{id}`, `POST /api/payments/{id}/refund` (ADMIN) |
| Invoices | `GET /api/invoices/{bookingReference}/download` |
| Reviews | `GET /api/reviews`, `POST /api/reviews/{bookingReference}` |
| Profiles | `GET`, `PUT /api/users/me` |
| Notifications | `GET /api/notifications`, `PATCH /api/notifications/{id}/read` |
| Housekeeping | `GET /api/reception/bookings/housekeeping`, `PUT /api/reception/bookings/housekeeping/{id}` |
| Admin | `GET /api/admin/dashboard`, `/api/admin/revenue`, `/api/admin/occupancy`, `/api/admin/rooms`, `/api/admin/customers`, `/api/admin/employees`, `/api/admin/payments`; `POST /api/admin/employees` |

Bookings use a room row lock and overlap checks in a transaction. A reservation starts as pending payment with a configurable 15-minute window; a scheduled job expires unpaid reservations. Payments are simulated and do not process or store real card information. Room booking amounts are calculated from the stored nightly price and number of nights.

The admin dashboard includes room and booking counts, today's confirmed arrivals and in-house departures, net payment revenue, occupancy, a 12-month revenue series, and recent reservations. Access to operations and reports is enforced with JWT role claims (`CUSTOMER`, `ADMIN`, `RECEPTIONIST`).

## API examples

Register:

```json
{
  "fullName": "Taylor Guest",
  "email": "taylor@example.com",
  "password": "choose-a-long-password",
  "phone": "+1 555 0100"
}
```

Create a reservation using the returned bearer token:

```json
{
  "roomId": 2,
  "checkIn": "2030-07-14",
  "checkOut": "2030-07-17",
  "guestCount": 2
}
```

Then call `POST /api/payments` with the returned booking reference and a simulated method:

```json
{
  "bookingReference": "BOOKING_REFERENCE",
  "method": "CARD"
}
```

## Tests and build

Run backend tests with `mvn test`. Build the frontend with `cd frontend && npm install && npm run build`.

Database credentials and JWT signing keys are environment-only; never commit a populated `.env` file. The `.gitignore` excludes local environment files, build output, and dependency directories.
