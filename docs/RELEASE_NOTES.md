## 1.1.0 — Professional polish and numeric safety

- Fixed a parsing bug where a single dot in a quantity could be read as a thousands separator ("12.500" became 12500). Input now rejects ambiguous numbers and shows a hint instead of guessing.
- Replaced the text-glyph navigation icons with Material icons and added a monochrome launcher icon for themed icons on Android 13+.
- Dates in forms use the system date picker and display as "17 Des 2026" instead of raw yyyy-mm-dd text.
- Stored domain codes (orders, waste, stock movements, ingredient categories) are translated in the UI; screens now use Indonesian titles consistently.
- Dashboard cards no longer paint every value as green or warning; neutral metrics carry an accent colour only for genuine warnings. Dashboard shortcuts open recipes, stock and reports.
- Forms show a busy state while saving and keep the user from double submitting; constraint and validation errors now come from the domain rules.
- Numbers in forms reject input like "12.500" before it can silently change the quantity; unit conversion defaults are suggested when purchase and base units are chosen.
- The launcher theme is dark from the first frame with a matching splash screen, and edge-to-edge rendering uses light system-bar icons on Android 15+.
- Room schemas are committed, the release build is minified, and CI builds a release APK alongside the debug APK.
- Release is version 1.1.0 (versionCode 6); CI artifacts remain debug builds unless repository secrets provide a stable release key.

# Release notes

## 1.0.1 — Reliability and security hardening

- Made PIN login attempt accounting transactional to prevent concurrent attempts from overwriting the failure counter.
- Re-checks account status, lockout state and PIN credential version inside the login transaction.
- Clears temporary PIN character material after PBKDF2 derivation.
- Rejects non-finite food-safety readings and limits.
- Disables Android Auto Backup; users continue to use the app's explicit, permission-gated backup and restore flow.
- Adds password-based AES-256-GCM encryption for new backup exports, with a 32 MB import limit and legacy backup restore compatibility.
- Adds wrong-password, tamper-detection, restore rollback, role-permission and version 2 → 3 migration coverage.
## 1.0.0 — Team access and kitchen performance

- Added first-run Admin account creation and local PIN sign-in.
- Added Admin, Chef and Staff roles with permission-based workflows.
- Added salted PBKDF2 PIN hashing and temporary lockout after repeated failures.
- Added team management, account activation, PIN reset, shifts and training records.
- Added multiple storage locations and location-aware stock batches/movements.
- Added waste approval and decision audit details.
- Added sales recording, theoretical usage, actual-versus-theoretical analysis, labour cost and menu margin views.
- Added database migration 2 → 3 while retaining existing kitchen records.
- Added compatibility for version 2 JSON backups and version 3 backups.
- Expanded emulator end-to-end coverage from first Admin setup through kitchen operations, sales, performance and sign-in.

### Security boundary

Accounts and role checks are local to the device. PIN hashing does not encrypt the Room database. Device-level protection and secure backup handling remain important.

## 0.7.0 — Kitchen operations

- Recipes and costing with yield and food cost percentage.
- Stock ledger with batches, FEFO/FIFO, opening stock and stock opname.
- Suppliers, purchase orders and partial receiving with over-receipt protection.
- Production with cost snapshot and prep sheet, waste, staff tasks and food safety logs.
- Reports, CSV export, backup/restore and audit trail.
- Database migration 1 → 2 keeps existing ingredients.
- CI runs unit tests, builds a downloadable debug APK and runs an emulator end-to-end test.

## 0.2.0 — Ingredient master data

- Added Room database and ingredient entity/DAO.
- Added offline ingredient creation, search, list and deletion.
- Added purchase-unit/base-unit conversion and par-level fields.
- Added ingredient validation and unit-cost calculation tests.
- Removed illustrative financial metrics from the dashboard.

## 0.1.0 — Foundation

- Created a clean native Android project.
- Added premium dark theme and champagne accent palette.
- Added dashboard overview and navigation shell.
- Added initial product and data-integrity specifications.
- Added a pure recipe costing domain calculator.
- Added Android CI workflow to build a debug APK on pushes and pull requests.
