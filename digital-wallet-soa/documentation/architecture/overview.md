# Architecture overview

## Service boundaries

| Service | Owns | Development port |
|---|---|---:|
| API Gateway | routing, CORS, JWT validation, request filters | 8080 |
| Authentication | credentials, roles, JWT lifecycle | 8081 |
| User | customer profile and status | 8082 |
| Wallet | wallet identity and lifecycle | 8083 |
| Transaction | orchestration, transaction state, immutable ledger, idempotency | 8084 default (8086 in this workspace) |
| Payment | simulated deposit/withdrawal provider adapter | 8085 |
| Notification | in-app delivery and notification history | 8087 |
| Reporting | read-oriented analytics and reports | 8088 |

Each service owns its schema. Cross-service data is obtained through REST contracts, never cross-schema queries. The API Gateway is the single browser entry point, routes each API prefix, applies CORS, and validates JWTs for customer routes. The transaction service coordinates a Saga: debit and credit operations are idempotent, with compensating entries on failure. Row-level locking protects each wallet's available balance. The ledger is append-only; corrections use reversal entries. API requests carry an `Idempotency-Key` for financial commands.

## Context and request flow

```mermaid
flowchart LR
  C[Browser dashboard] -->|JSON via local proxy| G[API Gateway]
  G --> A[Authentication]
  G --> U[User]
  G --> W[Wallet]
  G --> T[Transaction]
  G --> P[Payment]
  G --> N[Notification]
  G --> R[Reporting]
  T <-->|REST contracts| W
  T <-->|REST contracts| P
  T -->|REST event/command| N
  R -->|customer JWT REST calls| W
  R -->|customer JWT REST calls| T
  A --- DA[(auth schema)]
  U --- DU[(user schema)]
  W --- DW[(wallet schema)]
  T --- DT[(transaction schema)]
  P --- DP[(payment schema)]
  N --- DN[(notification schema)]
  R --- DR[(reporting schema)]
```

## Transfer orchestration

```mermaid
sequenceDiagram
  actor Customer
  participant Gateway
  participant Transaction
  participant Wallet
  participant Notification
  Customer->>Gateway: POST transfer + Idempotency-Key
  Gateway->>Transaction: authenticated request
  Transaction->>Transaction: validate key and persist PENDING saga
  Transaction->>Wallet: reserve/debit source (idempotent)
  Transaction->>Wallet: credit recipient (idempotent)
  alt both operations succeed
    Transaction->>Transaction: append balanced ledger entries; COMPLETED
    Transaction->>Notification: send completion notification
  else downstream failure
    Transaction->>Wallet: compensate prior operation
    Transaction->>Transaction: append reversal; FAILED/REVERSED
  end
  Transaction-->>Customer: transaction receipt
```

## Initial deployment

```mermaid
flowchart TB
  Browser --> Gateway
  Gateway --> Services[Independent Spring Boot services]
  Services --> MySQL[(MySQL 8 development instance\nservice-owned schemas)]
```

The local Compose file provisions MySQL only. Service containers and runtime wiring are added in integration milestones.

## Authentication and customer profile contracts

- `POST /api/auth/register` creates BCrypt-hashed credentials and asks the User service to create a profile. If profile creation fails, registration compensates by deleting the newly created credential record. Request fields: `email`, `password` (12–72 characters and at most 72 UTF-8 bytes), `firstName`, `lastName`, optional E.164 `phoneE164`.
- `POST /api/auth/login` accepts `email` and `password`; failures return a generic 401 message.
- Successful register/login responses include a signed HS256 Bearer token, `expiresInSeconds`, user ID, email, and role.
- `GET /api/users/me` and `PUT /api/users/me` require a Bearer token and use its subject as the profile owner. The body for updates contains `firstName`, `lastName`, and optional `phoneE164`.
- `POST /api/wallets`, `GET /api/wallets`, `GET /api/wallets/{walletId}`, `GET /api/wallets/{walletId}/balance`, and `PATCH /api/wallets/{walletId}/status` require a Bearer token. Wallet ownership is always taken from the token subject. Customers can freeze/unfreeze their own active wallets; closed wallets cannot be reopened.
- Wallet service internal operations create an idempotent primary wallet during registration and apply signed operation intents using a unique operation key. They use row locks, a version check, integer minor units, and append a wallet operation record within one database transaction. Debits/reservations reject insufficient balance. The Transaction service invokes these internal contracts to compose transfers.
- `POST /api/transactions/transfer` requires a Bearer token and an `Idempotency-Key` header. Request fields: `sourceWalletId`, `recipientWalletId`, positive `amountMinor`, optional `description`. The transaction service checks both wallet owners/statuses through Wallet's internal contract, debits and credits with stable operation keys, and writes a balanced pair of append-only ledger entries only after both wallet actions succeed. Known recipient rejection triggers a compensating source release and a reversal pair. Uncertain downstream outcomes stay `PROCESSING` for later reconciliation instead of guessing at the money state.
- `GET /api/transactions` and `GET /api/transactions/{reference}` return only records where the token subject is sender or recipient. History supports bounded `limit` and `offset` pagination.
- `GET /api/transactions/search` adds an optional `type`, `status`, and `q` (reference/description) filter, allowlisted `sortBy` (`createdAt` or `amountMinor`) and `direction` (`ASC` or `DESC`), plus total count for pagination. Requests remain scoped to the authenticated customer.
- `POST /api/payments/deposit` and `POST /api/payments/withdraw` require a Bearer token and `Idempotency-Key`. Request fields: `walletId`, positive `amountMinor`, `paymentMethod` (`SIMULATED_SUCCESS` or `SIMULATED_DECLINE`), and optional `description`. The payment adapter is only reachable by the transaction service. Deposits credit a wallet only after simulated payment success; withdrawals debit first and refund on a known simulated decline. Uncertain downstream results remain `PROCESSING` for reconciliation. The immutable ledger pairs each completed wallet entry with the external simulated clearing account.
- `GET /api/notifications?limit=50&offset=0` lists notifications for the authenticated user. `PATCH /api/notifications/{id}/read` marks only that user's notification as read. Transaction service creates notification events through the internal service-token-protected `POST /api/notifications/internal`; deterministic event keys make retries idempotent.
- `GET /api/reports/summary` returns the authenticated customer's combined wallet balance, completed money received and sent, current-month volume/count, last six months of received/sent totals, and recent transactions. Reporting forwards the customer's JWT to Wallet and Transaction APIs and aggregates their responses; it does not query their databases.
- Transfer and withdrawal requests may include a `category`: `GROCERIES`, `BILLS`, `TRANSPORT`, `SHOPPING`, `FOOD`, `HEALTH`, `EDUCATION`, `ENTERTAINMENT`, or `OTHER`. Deposits are categorized as `INCOME`. `GET /api/reports/summary` includes `categoryStats`, which sums completed outgoing transfers and withdrawals by category for the current month. Existing transactions are assigned `OTHER` by migration.
- `GET /api/reports/admin/overview` provides platform transaction counts and completed volume by status and type, daily completed volume for the last 30 days, and the latest transaction references. Both Reporting and Transaction validate that the JWT includes the `ADMIN` role. Admin accounts are granted by a trusted operator in Authentication's database; public registration always creates `CUSTOMER` accounts.
- Authentication calls the User and Wallet services' internal endpoints with `X-Service-Token`; both are protected from customer routes. All participating services must use the same `JWT_SECRET` and `INTERNAL_SERVICE_TOKEN`, each with at least 32 random bytes.
