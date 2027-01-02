# Aurelia Hotel Booking and Management System

A Java 25 / Spring Boot REST API and responsive React frontend for hotel room discovery, reservations, simulated payment, guest profiles, check-in/out, invoices, housekeeping, reviews, and admin metrics.

## Stack

- Java 25, Spring Boot 3.5, Spring Security JWT, Spring Data JPA
- MySQL 8 for local development and Flyway migrations; PostgreSQL for the hosted deployment profile
- React 19, Vite, Tailwind CSS
- OpenAPI/Swagger UI, PDFBox invoices, JUnit 5 and Mockito
- Docker Compose for local services

## Start with Docker Compose

1. Copy `.env.example` to `.env`.
2. Replace all password/secret placeholders. `JWT_SECRET` must have at least 32 UTF-8 bytes; the bootstrap admin password must have at least 12 characters.
3. Run `docker compose up --build`.
4. Open the frontend at <http://localhost:5173>. Swagger UI is at <http://localhost:8080/swagger-ui/index.html>.

The frontend and API ports are bound to localhost and are not exposed to other machines on the network by default.

The database schema and sample room inventory are installed automatically. Set `APP_ADMIN_EMAIL` and `APP_ADMIN_PASSWORD` in `.env` to provision the initial administrator on first startup. The admin account is created only if that email is not already registered; changing the environment password does not reset an existing account. Password reset email requires SMTP settings (`SPRING_MAIL_HOST`, `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD`); the endpoint reports an explicit service-unavailable error when mail is not configured.

The sample database includes six room categories and twelve available rooms. Prices and bookings are denominated in INR and displayed with the Indian rupee symbol. Migration V5 converts existing USD-denominated room, booking, payment, and invoice amounts at ₹83 per USD, then records existing bookings and payments as INR. Administrators can add or update inventory through the Admin > Rooms page, guests can search exact date availability and estimated nightly totals, and reception staff can find currently available rooms for front-desk reservations and complete check-in/check-out actions.

## Deploy with Docker and Kubernetes

The local Kubernetes resources are in [`k8s/deployment.yaml`](./k8s/deployment.yaml). The deployment uses locally built Docker images, a persistent MySQL volume, and Kubernetes probes. The frontend stays inside the cluster and is accessed with a localhost-only port-forward.

1. Ensure Docker Desktop Kubernetes is enabled and `kubectl config current-context` points to the intended cluster.
2. Ensure `.env` contains non-placeholder values for `DB_PASSWORD`, `MYSQL_ROOT_PASSWORD`, `JWT_SECRET`, `APP_ADMIN_EMAIL`, and `APP_ADMIN_PASSWORD`. Keep `.env` private; it is git-ignored.
3. Create the namespace and Kubernetes secret without writing secret values into the manifest:

   ```powershell
   kubectl create namespace hotel-booking --dry-run=client -o yaml | kubectl apply -f -
   kubectl create secret generic hotel-secrets --from-env-file=.env -n hotel-booking --dry-run=client -o yaml | kubectl apply -f -
   ```

4. Build the images with Docker and apply the Kubernetes resources:

   ```powershell
   docker build -t hotel-booking-backend:local -f Dockerfile .
   docker build -t hotel-booking-frontend:local -f frontend/Dockerfile frontend
   kubectl apply -f k8s/deployment.yaml
   kubectl rollout status deployment/mysql -n hotel-booking
   kubectl rollout status deployment/backend -n hotel-booking
   kubectl rollout status deployment/frontend -n hotel-booking
   kubectl port-forward -n hotel-booking service/frontend 5174:80
   ```

Open <http://localhost:5174> after starting the port-forward. The MySQL data is stored in the `mysql-data` persistent volume claim. Back up the database before deleting that claim. For clusters other than Docker Desktop, push the built images to a registry and update the image names in the manifest.

## Managed deployment (Vercel, Render, and PostgreSQL)

Live Vercel frontend: https://frontend-steel-nine-67.vercel.app

Deployment configuration is included for a Vercel static frontend and a Docker-based Spring Boot service on Render. The hosted backend uses the `postgresql` Spring profile and separate PostgreSQL Flyway migrations; local Docker Compose and Kubernetes continue to use MySQL. Aiven currently lists a $0/month PostgreSQL plan with 1 GB of storage; check its current plan limits and availability before creating a service. Render's free web service can sleep when idle.

1. Provision a PostgreSQL database on a confirmed $0 plan and note its hostname, port, database name, username, and password. Set `DB_URL` to `jdbc:postgresql://HOST:PORT/DATABASE?sslmode=require`; keep credentials only in provider environment settings.
2. Import this repository into Render and select `render.yaml`. Set `DB_URL`, `DB_USER`, `DB_PASSWORD`, `JWT_SECRET` (at least 32 random UTF-8 bytes), `APP_ADMIN_EMAIL`, and `APP_ADMIN_PASSWORD` (at least 12 characters). The blueprint activates the `postgresql` profile and disables automatic deploys. The Render service uses its assigned `PORT` and exposes `/actuator/health` for health checks.
3. Deploy the backend and copy its HTTPS origin. `CORS_ALLOWED_ORIGINS` must be the exact Vercel origin (for example `https://your-site.vercel.app`, without a trailing slash), and `FRONTEND_URL` must be that same origin.
4. Import the repository into Vercel with the project root set to `frontend`. Set `VITE_API_BASE_URL` to the Render HTTPS origin (without `/api`), then deploy. Vercel builds with `frontend/vercel.json`; API calls are sent directly to Render.
5. Configure SMTP environment variables on Render to enable password reset emails. Without SMTP, password reset requests return an explicit service-unavailable error.

The PostgreSQL migrations create a fresh schema and seed the room inventory; they do not copy existing users, bookings, or payments from a MySQL database. The MySQL database remains the local development database. An Aiven PostgreSQL service is provisioned on its Free tier; the account also displays trial credits, but no billing details or paid upgrade were added. The Render backend has not yet been provisioned. Do not upgrade or add billing without separate approval, and keep all database credentials in provider settings rather than this repository.

## Run locally

Requirements: Java 25, Maven 3.9+, Node.js 20+, and Docker (which supplies MySQL 8 for the local Compose setup).

Set `DB_URL`, `DB_USER`, `DB_PASSWORD`, and `JWT_SECRET` in the environment. `JWT_SECRET` must contain at least 32 bytes. Optionally set `APP_ADMIN_EMAIL`, `APP_ADMIN_PASSWORD`, and `APP_ADMIN_NAME`. Start the API with `mvn spring-boot:run`, then run `npm install` and `npm run dev` from `frontend/`.

The Vite development server proxies `/api` to `http://localhost:8080`. Adjust `CORS_ALLOWED_ORIGINS` if serving the frontend from a different origin.

## Site navigation

The desktop navigation includes The hotel, Rooms & suites, and My stays. My stays opens the login dialog for signed-out visitors. Log in and Sign up are available in the header and mobile menu. Experiences and Guest stories link to their sections on the home page; Admin and Reception appear only for users with the corresponding roles.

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
