# CHEF OS — Product Plan

## Product goal

A dependable kitchen operating system for independent restaurants, hotels and central kitchens. CHEF OS should help kitchen leaders make decisions from accurate operational data, not merely store information.

## Primary users

- **Executive Chef / Head Chef:** performance, food cost, purchasing oversight and team accountability.
- **Sous Chef / Chef de Partie:** prep, production, stock, handover and food safety.
- **Storekeeper / Purchasing:** receiving, stock counts, supplier records and invoice checks.
- **Owner / Operations Manager:** revenue, margin, labour and operational trends.

## Product principles

1. Offline-first: essential kitchen workflows remain available without internet.
2. One source of truth: inventory, sales, production and waste records feed reports.
3. Auditable operations: sensitive actions record actor, time and reference.
4. Safe writes: multi-step operations use Room transactions.
5. Honest analytics: actual, theoretical and forecast values are labelled separately.
6. Role-aware UX: show actions and information according to user permissions.
7. Kitchen-ready UX: fast forms, readable status, clear validation and usable empty states.

## Core modules

1. Executive overview — activity, critical alerts and operational summaries.
2. Recipe & costing — ingredients, normalized units, yield, portions and cost per portion.
3. Inventory — storage locations, stock ledger, batches, FEFO/FIFO, stock counts and adjustments.
4. Purchasing — suppliers, purchase orders, receiving and invoice variance.
5. Production — prep sheets, production records and stock consumption.
6. Food safety — checks, readings, target ranges and corrective actions.
7. Workforce — Admin/Chef/Staff roles, shifts, tasks and training.
8. Waste — reason codes, quantity, cost, approval and trend.
9. Sales & performance — revenue, theoretical usage, actual usage, food cost, labour and margin.
10. Reports & portability — operational summaries, CSV, audit trail and JSON backup/restore.

## Release status

- **0.1–0.2 Foundation and master data:** delivered.
- **0.3 Recipes and costing:** delivered.
- **0.4 Inventory ledger and stock count:** delivered.
- **0.5 Purchasing and receiving:** delivered; receiving and invoice variance have a basic operational implementation.
- **0.6 Production, food safety and waste:** delivered; waste approval added in 1.0.0.
- **0.7 Workforce and operational reports:** delivered as an initial task/report foundation.
- **1.0.0 Operations expansion:** local PIN accounts, role permissions, multiple locations, waste approval, sales, shifts, training and performance reporting added.

Release labels describe implementation milestones, not a claim that every production-hardening requirement is complete.

## Next milestones

### 1.0.1 — Reliability and security hardening (implemented)

- Transactional PIN login accounting, credential-version re-checks and temporary lockout.
- Repository-level authorization re-checks persisted account status and role for kitchen writes, user management and backup/restore.
- AES-256-GCM encryption for new backup exports, authenticated tamper detection, import size limits and transactional restore.
- Version 2 → 3 database migration and legacy backup compatibility tests.
- Reporting-period boundaries and future-shift validation.
- Explicit loading state during first-run account discovery.
- Unit tests, debug APK build and Android API 34 emulator end-to-end workflow pass on the current integration branch.

Known limitations remain: the on-device Room database is not encrypted, identity is local to one device, and CI produces a debug APK rather than a production-signed release. The accepted encryption design and mandatory migration/test gates are documented in [ADR-0001](ADR-0001-LOCAL-DATABASE-ENCRYPTION.md).
### 1.1 — Executive insight
- Validate dashboard KPIs against realistic kitchen scenarios.
- Add reporting-period controls and transparent calculation definitions.
- Improve forecast and theoretical-versus-actual variance explanations.
- Add clear no-data, loading and error states.

### 1.2 — UX and operational maturity
- Accessibility and touch-target review.
- Consistent Indonesian copy and localization-ready resources.
- Faster entry flows for receiving, stock count, prep and waste.
- Improve filtering, search and large-list performance.

### 2.0 — Release readiness
- Signed release builds and repeatable versioning.
- Device backup, restore and upgrade verification.
- Privacy, security and data-retention review.
- User acceptance testing in a real kitchen environment.

## Out of scope until separately designed

Cloud synchronization, multi-device collaboration, remote identity, encrypted database storage and English localization must not be implied as available until implemented and tested.
