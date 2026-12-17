# CHEF OS — Product Plan

## Product goal
A reliable kitchen operating system for independent restaurants, hotels, and central kitchens. The product should help a chef make decisions from accurate operational data, not simply store information.

## Primary users
- Executive chef / head chef: performance, cost, purchasing approval, team accountability
- Sous chef / chef de partie: prep, production, stock, handover
- Storekeeper / purchasing: receiving, stock counts, supplier records
- Owner / operations manager: profitability and trend reports

## Core modules
1. Executive dashboard — food cost, labour cost, revenue, waste, critical alerts
2. Recipe & costing — ingredient quantities, yield, portions, unit conversion, cost per portion
3. Inventory — locations, stock ledger, batches, FIFO/FEFO, stock counts, adjustments
4. Purchasing — suppliers, purchase orders, receiving, invoice variance
5. Production — daily forecast, prep sheets, batch production, par levels
6. Food safety — temperature, cleaning, receiving quality, corrective actions
7. Workforce — roles, shifts, task assignment, completion and training
8. Waste — reason codes, quantity, cost, approval and trend
9. Reports — margin, theoretical vs actual usage, stock valuation, waste and productivity

## Release sequence
- 0.1 Foundation — complete
- 0.2 Master data: ingredients, units, categories — complete (suppliers delivered with 0.5)
- 0.3 Recipes and costing — complete
- 0.4 Inventory ledger and stock count — complete (single location)
- 0.5 Purchasing and receiving — complete (no invoice variance yet)
- 0.6 Production, food safety and waste — complete (no waste approval or daily forecast yet)
- 0.7 Workforce and analytics — partial: tasks and operational reports only

## Non-functional requirements
Offline-first, auditable, safe database transactions, backup/restore, role-based access, Indonesian Rupiah formatting, and Indonesian/English-ready strings.
