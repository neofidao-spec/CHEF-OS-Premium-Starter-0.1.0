# CHEF OS Premium
Professional Kitchen Management System for Android.

## Product direction
CHEF OS helps executive chefs and kitchen leaders manage food cost, recipes, inventory, purchasing, production, food safety, teams, waste, and operational reporting.

## Current milestone — 0.7.0
- **Overview**: petugas name, ingredient and recipe counts, theoretical food cost, actual stock value, stock warnings
- **Recipes**: standard recipes with yield, portions, cost per portion and food cost %
- **Inventory**: ingredients, opening stock, stock opname, FEFO/FIFO batches, suppliers, purchase orders and partial receiving
- **Tasks**: staff tasks, production with prep sheet, food safety checks with corrective actions, waste
- **Reports**: 30-day production and waste cost, below-par list, expiry warnings, CSV export, backup/restore, audit trail

### Not built yet
Login and role-based access, labour cost, shifts and training, sales/revenue and theoretical-vs-actual usage, waste approval, invoice variance, multiple storage locations, and an English string set.

## Build
Open this repository in the latest stable Android Studio. Use JDK 17 and Android SDK 35. Sync Gradle, then run the `app` configuration on an Android device or emulator.

### Install the APK from GitHub
Open the latest successful **Android CI** run under *Actions*, download `chef-os-debug-apk`, unzip it and install the APK on Android 8.0 or newer. It is a debug build signed with a temporary key, so installing a newer one requires uninstalling the old app first, which deletes its data. Use **Reports → Backup semua data** before that, then restore afterwards.

## Tests
`gradle :app:testDebugUnitTest` runs domain, repository, migration and navigation tests. `gradle :app:connectedDebugAndroidTest` runs the end-to-end form test on a device or emulator.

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
