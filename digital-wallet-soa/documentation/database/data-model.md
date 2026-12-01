# Database design (Milestone 2)

## Ownership and integrity boundaries

Each persistence-owning service has its own schema and Flyway history. Foreign keys are limited to tables within that schema. Identifiers such as `auth_user_id`, `owner_user_id`, `wallet_id`, and `transaction_id` in another service's schema are contract references; services resolve them through REST contracts instead of cross-schema joins.

| Schema | Owner | Main records |
|---|---|---|
| `wallet_auth` | Authentication | `auth_user`, `password_reset_token` |
| `wallet_users` | User | `user_profile`, `audit_log` |
| `wallet_wallets` | Wallet | `wallet`, `wallet_operation` |
| `wallet_transactions` | Transaction | `financial_transaction` (including category), `ledger_entry`, `idempotency_record`, `transaction_audit_log` |
| `wallet_payments` | Payment | `payment` |
| `wallet_notifications` | Notification | `notification` |
| `wallet_reporting` | Reporting | `transaction_daily_summary` |

## Entity relationship overview

```mermaid
erDiagram
  AUTH_USER ||--o| USER_PROFILE : identifies
  AUTH_USER ||--o{ WALLET : owns
  WALLET ||--o{ WALLET_OPERATION : records
  FINANCIAL_TRANSACTION ||--o{ LEDGER_ENTRY : posts
  LEDGER_ENTRY o|--o| LEDGER_ENTRY : reverses
  AUTH_USER ||--o{ IDEMPOTENCY_RECORD : submits
  FINANCIAL_TRANSACTION o|--o| PAYMENT : settles
  AUTH_USER ||--o{ NOTIFICATION : receives
  AUTH_USER ||--o{ AUDIT_LOG : acts
```

The diagram shows logical associations across schemas. Only associations within a schema are enforced by SQL foreign keys; remote associations are validated using service contracts.

## Financial data rules

- Money is stored as signed 64-bit integer minor units (`BIGINT`); KES is represented in cents. The browser converts decimal KES input to integer cents, and transaction APIs validate positive amounts.
- Wallet writes are serialized through versioned wallet rows and idempotent `wallet_operation` records. The wallet service is the authority for available balance; transaction service records the append-only double-entry ledger and workflow state.
- Every successful movement must produce balanced debit and credit ledger entries. Reversals add new entries that reference the original entry; completed entries are never edited or deleted.
- `idempotency_record` binds a customer/key pair to a request hash and original response. Reusing a key with a different payload must be rejected by the application.
- Transactions store a category for reporting: deposits use `INCOME`; withdrawals and transfers accept a validated expense category. Migration V4 assigns `OTHER` to historical transactions.
- Transaction and wallet IDs are UUID strings to keep identifiers portable across service boundaries.
- Personally identifying values are minimized. National ID is represented only by a hash; the application must hash with a keyed, environment-managed secret before persistence.
- Audit and ledger records are retained. Data retention, privacy, and legal deletion behavior require an explicit production policy.

## Migration map

Flyway migrations are located under each owning module at `src/main/resources/db/migration/V*.sql`. They run automatically when that service starts against its configured schema. The Compose init script creates empty schemas only; schema evolution belongs to Flyway.

The local application datasource defaults to localhost port 3307 and uses `DB_USERNAME` and `DB_PASSWORD`. Root credentials are convenient for local development only. Before shared or production deployment, provision a separate least-privilege database user per service, scoped to that service schema, and store its credentials in a secret manager.
