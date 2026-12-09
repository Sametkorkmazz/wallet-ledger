# ADR 0003: Balance rules, account locking and database enforcement

Status: Proposed · Date: 2026-12-02

## Context

A balance is not stored. It is the sum of an account's `journal_lines` (ADR 1). Posting an entry is "read the
balance, decide, insert lines", and under PostgreSQL's default `READ COMMITTED` two transactions can run that
sequence at the same time. Example: a user holds 100.00 EUR and sends two transfers of 80.00 EUR in parallel. Both
read 100.00, both pass a funds check, both insert, and the balance ends at −60.00 EUR.

Three gaps exist today:

1. **No overdraft rule.** Nothing stops a user account from going below zero. House FX and external accounts must be
   allowed to go negative: ADR 4 routes cross-currency transfers through house accounts, and external accounts are
   where top-ups come from.
2. **No lock.** `PostingService.createTransfer` reads accounts with a plain `SELECT`, so a funds check added there
   would still race.
3. **The database trusts the application.** `LedgerEntry` rejects unbalanced entries, but a bug, a manual `psql`
   session or a future code path can insert an unbalanced entry, or `UPDATE`/`DELETE` posted lines. Nothing in the
   schema stops it.

`lock_timeout` is already 5 s for the whole pool (ADR 2). Other timeouts are defaults: `statement_timeout` 0 (none),
Hikari `connection-timeout` 30 s.

## Decision

1. **Overdraft rule:** an entry is rejected if it would take any **user** account (`user_id IS NOT NULL`) below zero.
   House and external accounts may go negative. A rejected entry gets `422` (`LEDGER-422-030`, "Insufficient
   funds") and rolls back with its idempotency key, so a retry after a top-up can succeed (ADR 2, rule 7).
2. **Pessimistic row locks:** inside the posting transaction, the service locks the `accounts` rows of every user
   account in the entry with `SELECT ... FOR UPDATE`, **sorted by `id`**, in one query. The lock is taken after the
   idempotency insert, so replays and in-progress duplicates never touch account rows.
3. **Balance read under the lock:** after the lock, the balance is read with a **separate** `SUM(amount)` query.
   Under `READ COMMITTED` each statement sees the latest committed data, so it includes the lines of the transaction
   that held the lock before us. The posting method pins `isolation = READ_COMMITTED`, because the pattern breaks
   under `REPEATABLE READ` (the snapshot would be taken before the lock).
4. **House and external accounts are not locked.** They have no rule to protect, and every FX transfer and top-up
   touches them, so locking them would put every request in one queue.
5. **Database enforcement**, added in a new migration:
    - **Append-only:** a `BEFORE UPDATE OR DELETE` trigger on `journal_entries` and `journal_lines` raises an error,
      plus a `BEFORE TRUNCATE` trigger. Corrections are reversal entries (`entry_type = 'REVERSAL'`, V5).
    - **Balanced:** a deferred constraint trigger (`DEFERRABLE INITIALLY DEFERRED`) on inserts into `journal_lines`
      checks at commit that the entry has at least two lines and that its lines sum to zero per currency. It runs
      at commit because lines are inserted one by one, and the entry is only balanced after the last one.
    - **Overdraft is not enforced in the database.** It would need a stored balance or a `SUM` per inserted line.
      The application check under the lock, plus the concurrency test, covers it.
    - Later, at the AWS deploy: the app connects with a role that has no `UPDATE`/`DELETE`/`TRUNCATE` on ledger
      tables. Flyway and the nightly demo reset use the owner role.
6. **Timeouts** (all in `application.yml`):

    | Setting | Value | Why |
    |---|---|---|
    | `lock_timeout` | 5 s (exists) | A request waiting longer is better failed and retried |
    | `statement_timeout` | 15 s | Stops runaway queries; must stay above `lock_timeout`. A migration that needs longer sets `SET LOCAL statement_timeout` itself |
    | `idle_in_transaction_session_timeout` | 30 s | A stuck transaction can't hold account locks forever |
    | Hikari `connection-timeout` | 3 s | Fail fast when the pool is exhausted instead of hanging the request for 30 s |
    | Hikari `maximum-pool-size` | 10 (default) | Enough for one instance; revisit with load tests |

7. **Lock failures:** an account lock that waits past `lock_timeout` returns `503` with `Retry-After: 1`
   (`LEDGER-503-001`). A detected deadlock (`40P01`, should not happen with sorted locks) gets the same answer. Both
   roll back the idempotency key, so the client retries with the same key.

## Consequences

**Gains**

- Two parallel debits of one account run one after the other. The second sees the first's lines, so the overdraft
  check can't be raced.
- Sorted locks mean two transfers in opposite directions (A→B, B→A) can't deadlock.
- An unbalanced or edited ledger is impossible even for code that bypasses `LedgerEntry`, including manual SQL.
- Every wait has an upper bound, so a stuck request can't freeze the pool.

**Costs**

- Debits of the same user account are serialized. Fine for a wallet, where one user rarely sends many payments at
  once.
- The balance is a `SUM` over all of an account's lines on every debit. Indexed by `account_id`, fine for now; a
  stored running balance or snapshots is the fix if it gets slow.
- Every posting path (transfer, top-up, reversal) must lock. Missing it in one path brings the race back; the
  concurrency test must cover each path that debits a user account.
- The deferred trigger runs a query per inserted line at commit. Cheap for two-line entries.
- Fixing a wrong entry by hand is no longer possible; it needs a reversal entry.
- `statement_timeout` is global, like `lock_timeout`.

## Alternatives considered

- **Optimistic locking** (`@Version` on `accounts`, bumped on every posting): no waiting, but under contention most
  requests fail and must retry, and the version column has to be updated by hand because posting only inserts
  lines. It suits rows users edit, not hot money paths.
- **`SERIALIZABLE` isolation:** PostgreSQL detects the race and aborts one transaction (`40001`). Correct with no
  explicit locks, but every posting needs a retry loop, aborts grow with load, and the guarantee depends on every
  transaction touching these tables running `SERIALIZABLE`.
- **Stored `balance` column with a `CHECK (balance >= 0)`:** the database enforces the overdraft rule and an
  `UPDATE ... SET balance = balance - x` takes the row lock itself. Rejected for now: the balance becomes a second
  source of truth that must match the lines, and house accounts need the check switched off. Revisit if `SUM` gets
  slow.
- **`FOR NO KEY UPDATE` instead of `FOR UPDATE`:** a weaker lock that doesn't block foreign-key checks on the
  account row. Every writer to these rows takes our lock anyway, and Spring Data's `PESSIMISTIC_WRITE` gives
  `FOR UPDATE` without native SQL, so the simpler option wins.
- **Advisory locks** (`pg_advisory_xact_lock` on the account id): same effect without touching the row, but the lock
  isn't tied to the data and every code path must remember the key scheme.
- **Lock only the debited accounts:** fewer locks, same overdraft safety. Rejected for now to keep one simple rule
  ("lock every user account in the entry"); revisit if credits to a popular account become a bottleneck.
- **Role without `UPDATE`/`DELETE` only, no triggers:** stops the app, but not the owner role or a manual session,
  and doesn't help with "balanced". Kept as an extra layer, not the only one.
