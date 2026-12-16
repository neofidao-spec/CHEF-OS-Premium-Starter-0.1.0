# Release notes

## 0.1.0 — Foundation
- Created a clean native Android project.
- Added premium dark theme and champagne accent palette.
- Added dashboard overview with performance metrics, attention list, and kitchen pulse.
- Added navigation shell for Overview, Recipes, Inventory, Tasks, and Reports.
- Added initial product and data-integrity specifications.
- Added a pure recipe costing domain calculator.
- Added Android CI workflow to build a debug APK on pushes and pull requests.

### Important
Dashboard figures are illustrative UI placeholders, not live business data. The next milestone connects real local data and replaces every sample figure with explicitly labelled empty states or computed values.

## 0.2.0 — Ingredient master data
- Added Room database and ingredient entity/DAO.
- Added offline ingredient creation, search, list, and deletion.
- Added purchase-unit/base-unit conversion and par-level fields.
- Added ingredient validation and unit-cost calculation tests.
- Connected the dashboard ingredient count to local data.
- Removed illustrative financial metrics so the dashboard does not imply demo numbers are real.
