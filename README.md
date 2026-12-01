# Retail Store & Promotional Campaign API

Spring Boot REST API for retail categories, customers, promotions, and orders.

## Run locally

1. Copy `.env.example` to `.env` and set unique database passwords.
2. Set `JWT_SECRET` to a random Base64-encoded secret containing at least 32 bytes.
3. Optionally set unique passwords for the admin, manager, and cashier seed users, then set `SEED_USERS_ENABLED=true`.
4. Start MariaDB with `docker compose up -d`.
5. Run the application with `.\mvnw.cmd spring-boot:run`.

The `.env` file is loaded by the application and Compose, and is excluded from Git. Never reuse the example values or commit secrets.

## Authentication

- `POST /api/v1/auth/register` creates a `CASHIER` account; the requested role cannot be selected by the caller.
- `POST /api/v1/auth/login` returns a bearer access token and its lifetime in seconds.
- Send the token as `Authorization: Bearer <accessToken>` to access protected endpoints.
- Initial `ADMIN`, `MANAGER`, and `CASHIER` users are created only when `SEED_USERS_ENABLED=true` and all three seed passwords are configured. Their email addresses and passwords are the values in `.env`.
- Category creation and updates require `MANAGER` or `ADMIN`; category deletion requires `ADMIN`.

Swagger UI is available at `/swagger-ui.html`.

## Tests

Run `.\mvnw.cmd test`. Integration tests use an in-memory H2 database and do not require Docker.
