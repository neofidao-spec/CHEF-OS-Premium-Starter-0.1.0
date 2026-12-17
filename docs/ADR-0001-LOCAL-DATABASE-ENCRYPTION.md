# ADR-0001 — Encrypt the local Room database

- **Status:** Accepted for implementation planning; not yet implemented.
- **Date:** 2026-12-17
- **Scope:** Android local database at rest.

## Context

CHEF OS currently stores its operational data in a plaintext Room database named `chef-os.db`. Local PIN and role checks protect application workflows, but they do not encrypt the database file. Android Auto Backup is disabled and exported backups are encrypted, but neither control encrypts the live database at rest.

The database is already at schema version 3 and contains operationally important records: recipes, ingredient and supplier masters, stock batches and movements, purchase orders and receipts, production, food-safety logs, waste, users, sales, shifts, training and audit events. A failed encryption migration must never silently delete or strand this data.

## Decision

Use **SQLCipher for Android** as the database encryption engine, integrated with the existing Room database API. Prefer the maintained `net.zetetic:sqlcipher-android` library over the legacy `net.zetetic:android-database-sqlcipher` artifact. Keep the current Room 2.7.x SupportSQLite integration for the first implementation unless a separately tested Room 3 migration is approved.

The SQLCipher project documents Room 2 integration through its `SupportOpenHelperFactory`, and also documents a Room 3 driver path. The native SQLCipher library must be loaded before database use. Pin the stable `net.zetetic:sqlcipher-android:4.22.0@aar` release for the first Room 2 integration; do not use a dynamic version or the SQLCipher 5 release candidates. Keep `androidx.sqlite:sqlite` aligned with the version required by the selected SQLCipher AAR and Room 2.7.2, then verify the resolved dependency graph in CI.

Official integration reference: https://github.com/sqlcipher/sqlcipher-android

## Key management

1. Generate a cryptographically random database passphrase on first launch.
2. Wrap the passphrase using a non-exportable AES key held by Android Keystore (AES-GCM).
3. Persist only the wrapped passphrase and required nonce/metadata in app-private, no-backup storage.
4. Never hardcode the passphrase, store it in source control, log it, or derive it from the user's PIN.
5. Fail closed if key material is missing, invalid, or cannot be unwrapped. Never create a fresh empty database over an existing encrypted or legacy database.
6. Do not promise recovery of the live database after app-data removal or device loss. The supported recovery path is the user's separately stored encrypted backup.

The key wrapper must be tested on supported Android API levels and on devices without usable hardware-backed Keystore support; software-backed Android Keystore may be used where the platform provides it, without claiming hardware backing.

## Existing-install migration — mandatory before enabling encryption

A plaintext SQLite file cannot simply be opened with an SQLCipher key. The migration must be a one-time, restart-safe conversion performed before Room opens the database:

1. Acquire an exclusive process/database migration lock and ensure no Room instance or other process has the file open.
2. Detect the database format without modifying the source. Distinguish a valid plaintext SQLite database, a valid SQLCipher database, a missing database and an unknown/corrupt file.
3. For a plaintext database, create a verified encrypted temporary database using SQLCipher's documented plaintext-to-encrypted export mechanism. Do not copy the plaintext file over the encrypted destination.
4. Validate the encrypted temporary file by reopening it with the candidate key, running integrity checks, checking the Room schema version and verifying critical table/row counts.
5. Preserve the original plaintext database until the encrypted copy has passed all checks. Promote the encrypted file atomically where the filesystem permits; keep a recoverable rollback copy until the first successful Room open.
6. On any failure, leave the original database untouched, retain a clear recoverable error state and do not initialize an empty database.
7. After successful promotion, open Room through SQLCipher and apply the existing explicit Room migrations. Never use destructive migration fallback.
8. Remove temporary plaintext copies only after successful verification and a confirmed successful encrypted Room open. Ensure temporary files are private and cleanup is best-effort even after process death.

Reference for plaintext-to-SQLCipher conversion: SQLCipher documentation for `sqlcipher_export(...)` and migration guidance. See https://www.zetetic.net/sqlcipher/sqlcipher-api/

## Implementation progress

- [x] Add an Android Keystore AES-GCM key wrapper for a random 256-bit database passphrase.
- [x] Fail closed when database key metadata is missing, incomplete, corrupted, or cannot be unwrapped; do not silently replace an existing database key.
- [x] Require explicit confirmation that an existing database is verified plaintext before creating a new key for its migration.
- [x] Add Android instrumentation coverage for key persistence, stable retrieval, existing-database protection and missing-metadata recovery behavior.
- [ ] Add SQLCipher dependency and Room `SupportOpenHelperFactory` integration.
- [ ] Implement plaintext-to-encrypted migration and startup gating before Room opens.
- [ ] Run populated database migration, interruption/retry, wrong-key and backup/restore instrumentation tests.

The key wrapper is a preparatory component only. The live Room database remains plaintext until the remaining items pass and the encrypted open path is activated.

## Required test gates

### Unit / JVM tests
- Wrapped key creation, retrieval, corruption and missing-key behavior.
- Random key generation and no PIN-derived key material.
- Format detection for plaintext, encrypted, absent and invalid database files.
- Migration state-machine behavior and idempotent retry semantics.

### Android instrumentation tests
- Open a new encrypted database and persist/reopen representative CHEF OS records.
- Migrate a populated schema-v3 plaintext database and verify every table's records and relationships.
- Verify the resulting database cannot be opened as ordinary plaintext SQLite.
- Verify SQLCipher opens with the correct key and rejects an incorrect key.
- Simulate interruption/failure before export, during export, after verification and before/after atomic promotion.
- Verify retry never overwrites the only valid copy.
- Verify Room migration and CRUD behavior after encryption.
- Verify encrypted backup export/restore still works with the encrypted live database.
- Verify app restart, process death and device reboot key retrieval.
- Run on API 26 and a current Android API, plus the CI API 34 emulator.

### Release gates
- Test upgrade from the actual previous production-signed APK, not only a clean install.
- Test a realistic database with representative row counts and attachment/file sizes.
- Confirm startup-time and database-size impact on a low/mid-range Android device.
- Review SQLCipher licensing, native ABI coverage, dependency provenance and vulnerability notices.
- Document the one-time migration, backup requirement and recovery limitations in release notes.

## Consequences

- Live database pages are encrypted at rest once this implementation is complete.
- The app must load native SQLCipher code and handle key lifecycle before Room opens.
- Database inspection tools that only understand ordinary SQLite will no longer read the live database directly.
- App-data loss can also remove the wrapped database key; encrypted backups remain the recovery mechanism.
- The current release remains explicitly **unencrypted at rest** until implementation and all migration tests pass.

## Non-goals

- This decision does not add cloud sync, remote identity, multi-device collaboration, or server-side key escrow.
- This decision does not encrypt CSV exports or arbitrary files outside the database.
- This decision does not make a rooted or fully compromised device safe from an attacker who can execute code inside the app process.
