# Data and Business Rules

These rules are mandatory for all future inventory and costing features.

## Inventory
- Never mutate on-hand quantity without recording a stock movement.
- Every movement has a timestamp, source, reference, quantity, unit, and responsible actor.
- Receipts, production consumption, waste, transfers, and adjustments must be atomic database transactions.
- Reject zero or negative quantities unless the operation is an explicitly signed adjustment.
- FEFO applies to dated perishables; FIFO is the fallback where expiry is not tracked.
- Prevent duplicate receiving of the same purchase-order line and validate over-receipt policy.

## Recipes and costing
- Store recipe ingredient quantities in normalized base units.
- Keep purchase unit, conversion factor, trim/yield, and edible portion yield explicit.
- Cost per portion = total recipe ingredient cost / sellable portions.
- Preserve historical cost snapshots for menu analysis; do not silently rewrite past reports when supplier prices change.
- Flag missing conversion factors rather than guessing.

## Audit and safety
- Use Room transactions for multi-step operations.
- Use database migrations; never destructively reset production data.
- Record who performed or approved sensitive operations.
- Store food-safety readings with timestamp, station, target range, result, and corrective action.
- Use immutable audit events for important changes.

## Local database protection
- Do not claim the live Room database is encrypted until SQLCipher integration is implemented and verified.
- Database encryption must use an app-generated random key protected by Android Keystore; never derive it from a user PIN or hardcode it.
- Plaintext-to-encrypted conversion must preserve the source until the encrypted copy is reopened and verified.
- Missing keys, corrupt databases, or interrupted migrations must fail closed; never silently create an empty replacement database.
- Follow [ADR-0001](ADR-0001-LOCAL-DATABASE-ENCRYPTION.md) for migration, recovery and test requirements.

## Backup and restore
- New exports must use authenticated AES-GCM encryption with a password-derived key.
- Require a strong backup password and never store it alongside the exported file.
- Limit backup imports to 32 MB and validate the full payload before changing database state.
- Restore must be transactional: malformed or incompatible input must leave existing data untouched.
- Legacy plaintext backups are accepted only to preserve recovery compatibility; new exports are always encrypted.

## Dashboard integrity
- Clearly distinguish actual, theoretical, and forecast values.
- Never show sample/demo metrics as live business data.
- Display the reporting period and last-updated timestamp.
