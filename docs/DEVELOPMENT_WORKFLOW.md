# CHEF OS — Development Workflow

This document is the single operating checklist for every change. Keep work small, reviewable and reversible.

## 1. Work sequence

```text
SELECT ISSUE
   ↓
INSPECT CURRENT CODE + DATA RULES
   ↓
DEFINE ACCEPTANCE CRITERIA
   ↓
CREATE FEATURE BRANCH
   ↓
IMPLEMENT DOMAIN → DATA → UI
   ↓
ADD / UPDATE TESTS
   ↓
RUN LOCAL QUALITY GATES
   ↓
OPEN PULL REQUEST
   ↓
WAIT FOR ALL CI JOBS
   ↓
REVIEW DIFF + MIGRATIONS + PERMISSIONS
   ↓
MERGE TO MAIN
   ↓
VERIFY MAIN CI + APK ARTIFACT
   ↓
UPDATE RELEASE NOTES
```

## 2. Before coding

- Read this workflow, `docs/PRODUCT_PLAN.md` and `docs/DATA_RULES.md`.
- Inspect the existing implementation before creating a new abstraction or duplicate screen.
- Identify affected modules, database entities, migrations, permissions and reports.
- Write observable acceptance criteria and list regression risks.
- Never overwrite user data or use destructive Room migration fallbacks.

## 3. Branch and commit conventions

- Stable integration branch: `main`.
- Feature branches: `feature/<short-name>`.
- Bug fixes: `fix/<short-name>`.
- Documentation: `docs/<short-name>`.
- Keep one logical change per pull request.
- Use imperative commit subjects, for example:
  - `feat(inventory): add location transfer validation`
  - `fix(auth): enforce inactive account lockout`
  - `test(data): cover backup restore compatibility`
  - `docs: update release workflow`

Do not force-push shared branches. Rebase or merge the latest main branch before final review.

## 4. Implementation order

For a feature that touches multiple layers, work in this order:

1. **Domain:** define rules, validation and deterministic calculations.
2. **Data:** implement entities/DAO/repository and transactional writes.
3. **Migration:** add an explicit migration and migration test for schema changes.
4. **Authorization:** enforce permissions in repositories, not only by hiding UI controls.
5. **UI:** compose screens from reusable components and observable state.
6. **Tests:** cover valid, invalid, boundary, permission and rollback cases.
7. **Docs:** update product plan, data rules or release notes when behavior changes.

## 5. UI/UX review checklist

- One clear primary action per screen.
- Consistent spacing, typography, color, cards and navigation.
- Forms have labels, validation and actionable error messages.
- Loading, empty, success and failure states are explicit.
- Destructive actions require confirmation.
- Financial values are permission-gated.
- Actual, theoretical and forecast metrics are clearly distinguished.
- Touch targets, scrolling and keyboard behavior work on Android phones.
- No decorative control may appear interactive unless it performs an action.

## 6. Data and security gates

- Inventory on-hand changes must always create stock movements.
- Multi-step stock, production, purchasing and restore operations must be atomic.
- Every important write records actor, timestamp and reference.
- Validate quantities, units, prices, dates and IDs at repository boundaries.
- Never trust UI visibility as authorization.
- Preserve old data through explicit Room migrations.
- Test backup compatibility before changing backup schemas.
- Treat local PIN/role controls separately from database encryption and server identity.

## 7. Required quality gates

Run all applicable checks before requesting review:

```bash
gradle :app:testDebugUnitTest --no-daemon
gradle :app:assembleDebug --no-daemon
gradle :app:connectedDebugAndroidTest --no-daemon
```

The GitHub Actions workflow must pass both jobs:

- **build:** unit tests, debug APK build and artifact upload.
- **emulator:** connected end-to-end test on Android API 34.

A skipped test, missing artifact or failed job is not a green release. Review test reports and job logs; do not retry a broken build without understanding the failure.

## 8. Pull request definition of done

- Scope and acceptance criteria are met.
- Diff contains no unrelated changes, secrets or generated build output.
- New business rules have unit tests.
- Schema changes have migration and compatibility tests.
- Authorization is enforced in the repository layer.
- UI has been reviewed for phone-sized layouts and failure states.
- README / product plan / release notes are accurate.
- All required CI jobs pass.
- Reviewer has checked the diff and latest main compatibility.

## 9. Merge and release

- Merge only after CI is green and the PR diff has been reviewed.
- Verify the merge commit is on `main`.
- Verify the push-triggered Android CI run succeeds.
- Confirm the debug APK artifact exists before sharing it.
- Keep production signing separate from debug CI artifacts.
- Record user-visible changes in `docs/RELEASE_NOTES.md`.

Before any production distribution, complete [docs/PRODUCTION_RELEASE_CHECKLIST.md](PRODUCTION_RELEASE_CHECKLIST.md). A green debug CI run alone is not release approval.

## 10. Practical task tracker

For each task, record:

- **Goal:** what user problem is solved?
- **Scope:** which files/modules are expected to change?
- **Risk:** data, permission, calculation or UX impact?
- **Acceptance:** how can the result be verified?
- **Tests:** which commands and test cases prove it?
- **Status:** planned → in progress → review → CI green → merged.

Never start the next feature while a data-loss, authorization or CI regression remains unresolved.
