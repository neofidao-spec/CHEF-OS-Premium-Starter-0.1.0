# CHEF OS — Production Release Checklist

Use this checklist before producing or distributing a production APK. A successful debug CI build is not a production release.

## 1. Release decision

- [ ] Product owner approves the scope and release version.
- [ ] Release notes describe only behavior present in the candidate build.
- [ ] All release-blocking issues are closed or explicitly accepted.
- [ ] Pull request diff has been reviewed and merged to `main`.
- [ ] CI on the exact `main` commit passes unit tests, APK build and emulator E2E.
- [ ] The tested commit SHA is recorded with the release candidate.

## 2. Version and build identity

- [ ] Increase `versionCode`; never reuse a code already distributed.
- [ ] Set the intended user-facing `versionName`.
- [ ] Confirm `applicationId`, min SDK and target SDK.
- [ ] Build the release variant from the reviewed commit, not from an uncommitted workspace.
- [ ] Confirm the artifact is a release APK/AAB, not `app-debug.apk`.
- [ ] Confirm the release build is minified with R8 and keeps the Room schema migration paths.
- [ ] Record artifact filename, commit SHA, version and SHA-256 checksum.

## 3. Signing-key custody

- [ ] Create or select the production upload/signing key under an approved owner-controlled process.
- [ ] Keep the keystore and passwords outside Git, source archives, chat messages and issue trackers.
- [ ] Store secrets in an approved secret manager; grant access only to release maintainers.
- [ ] Keep a protected, access-controlled recovery copy of the keystore.
- [ ] Document key owner, creation date, alias, certificate fingerprint and recovery procedure without recording passwords.
- [ ] Verify the candidate artifact's signing certificate fingerprint. Configure the repository secrets `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD` before a release run; with them the release build is signed with that key. Without them CI builds a debug-signed artifact that is only suitable for smoke testing and must not be distributed.
- [ ] Confirm upgrade compatibility with the certificate used by the currently distributed app.

**Never commit a keystore, signing password, service-account key or plaintext secret.** If a signing secret is exposed, treat it as compromised and follow the platform's key-rotation/recovery process.

## 4. Data safety and upgrade verification

- [ ] Test installation on a clean Android 8.0+ device/emulator.
- [ ] Test upgrade over the previous production-signed build using the same application ID and compatible signing key.
- [ ] Confirm existing recipes, ingredients, suppliers, stock batches, movements, users and reports remain intact after upgrade.
- [ ] Test every Room migration path supported for real installations.
- [ ] Export an encrypted backup and verify restore on a separate test installation.
- [ ] Verify wrong-password and tampered-backup failures do not partially replace existing data.
- [ ] Confirm users understand that losing the backup password prevents recovery.
- [ ] Confirm uninstall/device loss implications are clearly communicated.

The current Room database is not encrypted. AES-256-GCM protects exported backups only. Do not describe the local database as encrypted or promise recovery after uninstall/device loss.

## 5. Operational and UX acceptance

- [ ] Run the core workflow with realistic kitchen data: recipe → purchasing/receiving → stock → production → waste → sales → reports.
- [ ] Verify stock ledger and on-hand balances reconcile after each workflow.
- [ ] Verify actual, theoretical and forecast values are clearly distinguished.
- [ ] Check role restrictions using Admin, Chef and Staff accounts.
- [ ] Check inactive-account behavior and session/logout behavior.
- [ ] Check empty, loading, validation, success and failure states.
- [ ] Check phone-sized layouts, touch targets, scrolling, keyboard and date/number input.
- [ ] Complete a supervised user-acceptance test in a real kitchen.
- [ ] Record device model, Android version, tester, scenario, result and defects.

## 6. Privacy and distribution

- [ ] Review permissions, exported components, backup behavior and data collection disclosures.
- [ ] Confirm no secrets, personal test data or production kitchen data are packaged in the app.
- [ ] Prepare a concise privacy notice and support/contact route.
- [ ] Choose a controlled distribution channel and identify who can access the artifact.
- [ ] Publish release notes, version, checksum and known limitations.
- [ ] Keep a rollback/recovery plan and a copy of the previous approved artifact.

## 7. Final sign-off

Record the following for every release:

| Field | Value |
|---|---|
| Version name / code | |
| Git commit SHA | |
| CI run URL and result | |
| Artifact type and filename | |
| SHA-256 checksum | |
| Signing certificate fingerprint | |
| Upgrade test result | |
| Backup/restore test result | |
| Kitchen UAT owner and date | |
| Known limitations accepted by | |
| Release approver and date | |

A release is ready only when every applicable item is checked and the approver accepts the remaining documented limitations.
