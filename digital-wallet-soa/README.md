# Digital Wallet SOA

Digital Wallet SOA is a locally runnable digital wallet platform built from independently organized Spring Boot services and a browser dashboard. The existing ClipWave project in the parent directory is left untouched.

## Architecture

The browser dashboard calls the API Gateway through a small local development proxy. The Gateway routes requests and validates JWTs; each service owns its business rules and persistence schema. Services exchange JSON over HTTP and do not read each other's databases. The transaction service coordinates money movement as a saga and owns the immutable ledger. All amounts use integer Kenyan cents.

See [architecture/overview.md](documentation/architecture/overview.md) for service boundaries and diagrams.

See [database/data-model.md](documentation/database/data-model.md) for schema ownership, entity relationships, and financial data rules.

## Development start

Requirements: Java 21, Maven 3.9+, Node.js 20+, and MySQL or MariaDB. Docker Compose is optional if a compatible local database is already running.

1. Copy `.env.example` to `.env` and set local secrets.
2. Start infrastructure: `docker compose -f infrastructure/docker-compose.yml up -d`.
3. Start the backend services and the API Gateway using the commands below.
4. Start the dashboard with `npm run dev` from `frontend/` (no package install is needed).

Set `JWT_SECRET` and `INTERNAL_SERVICE_TOKEN` to separate randomly generated values of at least 32 bytes. Keep these out of source control. Authentication registration also requires the User and Wallet services (default `http://localhost:8082` and `http://localhost:8083`). For an existing local database, set `AUTH_DB_URL`, `USER_DB_URL`, `WALLET_DB_URL`, and `TRANSACTION_DB_URL` to the service schemas, with `DB_USERNAME` and `DB_PASSWORD` for that database account.

### Run the implemented backend services (PowerShell)

1. Start Docker Desktop for the bundled MySQL, or use a compatible local MySQL/MariaDB instance and set the database URLs in `.env`.
2. Copy `.env.example` to `.env`. Replace the sample database password and both secret values with private random values.
3. In a PowerShell terminal from this project directory, start MySQL: `docker compose -f infrastructure/docker-compose.yml up -d`.
4. Open a separate PowerShell terminal for each backend service. In each terminal, run one command from the project directory: `. .\scripts\run-service.ps1 user-service`, `. .\scripts\run-service.ps1 authentication-service`, `. .\scripts\run-service.ps1 wallet-service`, `. .\scripts\run-service.ps1 transaction-service`, `. .\scripts\run-service.ps1 payment-service`, `. .\scripts\run-service.ps1 notification-service`, `. .\scripts\run-service.ps1 reporting-service`, and `. .\scripts\run-service.ps1 api-gateway`.
5. Use `http://localhost:8080` as the single backend entry point for auth, users, wallets, transactions, payments, notifications, and reports. Customer routes require a Bearer token.

The sample `.env.example` uses transaction port 8086 because port 8084 may already be occupied on this machine. Keep `TRANSACTION_SERVER_PORT` and `TRANSACTION_SERVICE_URL` set to the same port. The dashboard development server reads `API_GATEWAY_URL` and proxies `/api` requests through the Gateway.

Implemented: authentication, customer profiles, wallet lifecycle, categorized transfers and withdrawals, simulated deposits and withdrawals with an immutable double-entry ledger, in-app transaction notifications, customer financial summaries, searchable/sortable transaction history, monthly spending by category, administrator transaction reports, API Gateway routing with JWT validation and CORS, and dashboards for these flows. The simulated payment adapter is internal to the transaction workflow. Planned work includes customer management.

Admin accounts are not created through public registration. Register an account, then have a trusted local database operator grant the role in the `wallet_auth` schema. From CMD, connect with `mysql -h 127.0.0.1 -P 3306 -u root -p wallet_auth` (use your configured DB username and port if different), then run `UPDATE auth_user SET role='ADMIN' WHERE email='your-admin@example.com';`. Sign out and back in to receive an admin token. The admin dashboard and `/api/reports/admin/overview` require that role.

Start the wallet dashboard from CMD with `cd /d "frontend"` followed by `npm run dev`, then open `http://localhost:5173`. The UI server uses only Node's built-in modules; no `npm install` is required. It proxies browser API calls to the Gateway at `http://localhost:8080`. Keep the backend services and Gateway running in their own terminals or background processes.

You can run any implemented backend service with `powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\run-service.ps1 <service-name>` from CMD after the environment and database are ready.

The project is being built in milestones. Database schemas, customer APIs, reporting, the API Gateway, and the wallet dashboard are established; administrative features are added incrementally.

## Modules

Backend modules are separate Maven projects under `backend/`; frontend is a dependency-free browser application served by Node. Each backend service has its own configuration and service-owned database schema.
