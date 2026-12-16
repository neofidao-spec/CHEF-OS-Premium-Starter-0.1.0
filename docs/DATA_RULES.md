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

## Dashboard integrity
- Clearly distinguish actual, theoretical, and forecast values.
- Never show sample/demo metrics as live business data.
- Display the reporting period and last-updated timestamp.
