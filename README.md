# CHEF OS Premium

**Professional Kitchen Management System for Android** — an offline-first workspace for executive chefs and kitchen teams.

## Current release — 1.1.0

Professional polish: numeric input that cannot misread a quantity, native date pickers, Material icons, a dark splash/launcher theme, Indonesian screens with translated domain labels, non-alarmist dashboard metrics, and release builds in CI.

### What changed in 1.1.0

- Input no longer guesses: "12.500" is flagged instead of becoming 12500; use "12,5" or "12500".
- Date fields use the Material date picker and show readable Indonesian dates.
- Navigation uses real Material icons instead of text glyphs; the launcher has a monochrome layer for themed icons.
- Dashboard shortcuts open recipes, stock and reports; cards report facts instead of always looking good.
- Domain codes are translated in the UI (order, waste, movement and category labels).
- Forms block duplicate submits and show domain validation messages; schemas are committed and release builds are minified.

CHEF OS brings daily kitchen operations into one local-first application:

- **Overview:** kitchen activity, stock warnings and operational shortcuts.
- **Recipes & costing:** standard recipes, yields, portions, cost per portion and food-cost percentage.
- **Inventory:** ingredients, suppliers, purchase orders, receiving, batch stock, FEFO/FIFO, stock counts and multiple storage locations.
- **Production:** prep planning, production records and stock consumption.
- **Food safety:** checks, readings and corrective actions.
- **Waste:** waste records with approval workflow.
- **Team:** local accounts, Admin/Chef/Staff roles, PIN sign-in, shifts, labour records and training.
- **Sales & performance:** sales records, theoretical-versus-actual usage, food cost, labour cost and menu margin.
- **Reports & data portability:** operational reports, CSV export, audit trail and password-encrypted JSON backup/restore.

### Important product boundaries

- The app is offline-first; data is stored in the device's local Room database.
- Local PIN/role access controls in-app workflows. The Room database on the device is **not encrypted** and this is not a server-backed identity system.
- Android Auto Backup is disabled. Admins can export AES-256-GCM encrypted backups using a password of at least 12 characters. Keep that password separately: it cannot be recovered if lost.
- Backup import is limited to 32 MB. Legacy unencrypted v2/v3 JSON backups remain importable for migration; export always creates an encrypted backup.
- Dashboard and reports must distinguish actual, theoretical and forecast figures. Empty data must never be presented as live performance.
- Cloud sync, encrypted database storage and multi-device collaboration are not part of this release.

## Build and run

Open the project in Android Studio with **JDK 17** and **Android SDK 35**. The CI workflow uses Gradle **8.13** and runs:

```bash
./gradlew :app:testDebugUnitTest --no-daemon
./gradlew :app:assembleDebug --no-daemon
./gradlew :app:assembleRelease --no-daemon   # signed with CI secrets when configured
./gradlew :app:connectedDebugAndroidTest --no-daemon
```

The emulator test requires an Android emulator. CI runs it on API 34.

## Install a CI APK

1. Open the repository's **Actions** tab.
2. Select the latest successful **Android CI** run.
3. Download and unzip the `chef-os-debug-apk` artifact.
4. Install `app-debug.apk` on Android 8.0 or newer.

The CI APK is a debug build, not a production-signed release. Back up local data before uninstalling or replacing an installation whose signing key differs.

## Architecture

- **UI:** Jetpack Compose and Material 3. Screens render state and forward user actions.
- **Domain:** explicit validation, costing, stock allocation, food-safety and permission rules.
- **Data:** Room entities/DAOs and repositories. Multi-step operational writes use database transactions and audit events.
- **Storage:** local-first Room database with explicit migrations and JSON backup/restore.

## Development

Read [docs/DEVELOPMENT_WORKFLOW.md](docs/DEVELOPMENT_WORKFLOW.md) before starting a change. It defines the branch, implementation, review and CI gates.

Product scope: [docs/PRODUCT_PLAN.md](docs/PRODUCT_PLAN.md)  
Data integrity rules: [docs/DATA_RULES.md](docs/DATA_RULES.md)  
Release history: [docs/RELEASE_NOTES.md](docs/RELEASE_NOTES.md)  
Production release gate: [docs/PRODUCTION_RELEASE_CHECKLIST.md](docs/PRODUCTION_RELEASE_CHECKLIST.md)  
Database encryption design: [docs/ADR-0001-LOCAL-DATABASE-ENCRYPTION.md](docs/ADR-0001-LOCAL-DATABASE-ENCRYPTION.md)

## Roadmap after 1.1.0

1. **1.2 — Executive insight:** validate dashboard KPIs against realistic kitchen scenarios; add reporting-period controls and clear calculation definitions.
3. **1.3 — Operational UX:** accessibility and touch-target review, localization-ready resources, faster receiving/stock-count/prep/waste flows, and improved filtering.
2. **2.0 — Release readiness:** production signing, repeatable versioning, device upgrade/recovery verification, privacy review and real-kitchen user acceptance testing.

### Release limitations

CI builds a minified release APK. It is signed with the repository key when the secrets KEYSTORE_BASE64, KEYSTORE_PASSWORD, KEY_ALIAS and KEY_PASSWORD are configured; without them the artifact is debug-signed for smoke testing only and must not be distributed. The local Room database is not encrypted; AES-256-GCM protects exported backups only. Cloud sync and multi-device collaboration are not available.
