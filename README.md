# CHEF OS Premium
Professional Kitchen Management System for Android.

## Product direction
CHEF OS helps executive chefs and kitchen leaders manage food cost, recipes, inventory, purchasing, production, food safety, teams, waste, and operational reporting.

## Current milestone — 0.2.0 Master data
- Native Android app using Kotlin, Jetpack Compose, and Material 3
- Premium dark visual system with champagne-gold accents
- Executive dashboard shell and bottom navigation
- Room database for local ingredient master data
- Ingredient create, search, list, and delete flows
- Purchase unit to base unit conversion and input validation
- Live ingredient count on dashboard; financial KPIs stay blank until real data exists
- Clean project structure prepared for offline-first data modules

## Build
Open this repository in the latest stable Android Studio. Use JDK 17 and Android SDK 35. Sync Gradle, then run the `app` configuration on an Android device or emulator.

## Architecture principles
- Offline-first; local data remains available without internet
- Explicit domain rules; UI must not own business logic
- Inventory changes must be transactional and auditable
- Costing uses normalized units, yields, and portion quantities
- Food safety logs retain timestamps and responsible users

## Roadmap
1. Foundation and dashboard
2. Ingredients, units, suppliers, and recipe costing
3. Inventory ledger, batches, FIFO/FEFO, and stock counts
4. Purchasing and goods receiving
5. Production planning, prep lists, and waste
6. Food safety, staff tasks, analytics, and export/backup

See [docs/PRODUCT_PLAN.md](docs/PRODUCT_PLAN.md) and [docs/DATA_RULES.md](docs/DATA_RULES.md).
