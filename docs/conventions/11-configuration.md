# Configuration and environments

## Files: one base, thin overrides
```
application.yml          ← every key, with safe defaults
application-local.yml    ← developer machine: text logs, DEBUG, SQL logging
application-<env>.yml    ← only what differs in that environment
```
- Precedence: environment variables → `application-<profile>.yml` → `application.yml`.
- The active profile comes from the platform (`SPRING_PROFILES_ACTIVE`), never from a YAML file.

## What goes where
| Value | Where |
|---|---|
| Same everywhere (Jackson, paging limits, batch size, DB and pool timeouts) | `application.yml` |
| Differs per environment, not secret (log level, flags, timeouts) | `application-<env>.yml` |
| Hosts, URLs | Environment variable: `${DB_HOST}` |
| **Secrets** | **Secret store only** (e.g. AWS Secrets Manager) → environment variable |
| Developer-only | `application-local.yml`, or a git-ignored `.env` |

A default after the colon (`${POSTGRES_PASSWORD:wallet}`) is only for local development; production must set the variable.

## Database and pool timeouts
Every wait has an upper bound ([ADR 3](../adr/0003-balance-rules-and-locking.md)). Postgres settings go in `spring.datasource.hikari.data-source-properties.options` (`-c name=value`), so they apply to every pooled connection and survive `@ServiceConnection` in tests.

| Setting | Value | Why |
|---|---|---|
| `lock_timeout` | 5s | A request waiting on a row lock fails and is retried |
| `statement_timeout` | 15s | Stops runaway queries; must stay above `lock_timeout`. A long migration sets `SET LOCAL statement_timeout` itself |
| `idle_in_transaction_session_timeout` | 30s | A stalled transaction can't hold account locks |
| Hikari `connection-timeout` | 3000 ms | Pool exhausted → fail fast (load shedding) instead of piling up request threads |
| Hikari `maximum-pool-size` | 10 | Enough for one instance; revisit with load tests |

These values are global: every statement gets them, not only the one you were thinking of. `ConfigTest` checks each one.

## Typed and validated
- Every custom key is bound to a record: `@ConfigurationProperties(prefix = "wallet.idempotency") @Validated`. No `@Value` scattered in the code.
- A bad value stops the app at startup, not at the first request.
- Add `spring-boot-configuration-processor` so the IDE autocompletes and documents the keys.

## Kept in sync by a test
A plain unit test checks on every PR that:
- every key in an environment file also exists in `application.yml` (catches typos and missing defaults);
- secret-looking keys (`password`, `secret`, `token`, `key`) are always `${ENV_VAR}` placeholders;
- every profile binds and validates the `@ConfigurationProperties` records.

## Secrets
- Nothing secret in Git: not in YAML, tests, Postman environments or history. Leaked? **Rotate first**, then clean history.
- `.env.example` lists the variables with dummy values; `.env` is git-ignored.
- A secret scanner (Gitleaks) runs in CI.

## Feature flags
- Risky changes ship switched off (`wallet.feature.<name>: false`), are turned on per environment, and roll back by flipping the flag.
- Remove the flag and the old code path within two releases.

## Checklist for a new key
- [ ] In `application.yml` with a safe default
- [ ] Bound to a validated `@ConfigurationProperties` record
- [ ] Environment overrides added where needed; the config test is green
- [ ] Mentioned in the PR under *Notes*
