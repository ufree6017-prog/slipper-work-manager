# Work Manager v1.1 — Functional and Security Audit

Audit date: 10 December 2026

## Result summary

The core business logic was exercised with Node.js tests. Both included test suites pass:

- `node tests/audit.test.js`
- `node tests/workflow.test.js`

The financial test uses 500 completed pairs, worker rate ₹2.00 and brother rate ₹0.75:

| Measure | Verified value |
|---|---:|
| Worker's gross earnings | ₹1,000.00 |
| Brother's payable amount | ₹375.00 |
| Worker's net earnings | ₹625.00 |
| Manufacturer outstanding before payment | ₹1,000.00 |
| Manufacturer outstanding after ₹400 partial payment | ₹600.00 |

The workflow test also verifies that an overpayment entry is blocked, an unpaid cycle cannot be closed, a fully paid cycle can be closed, and the next cycle can use new rates without changing the previous cycle's rates.

## Fixes made

1. Rounded all calculated money totals to two decimal places.
2. Changed manufacturer outstanding to never display a negative balance. Excess/advance payments from imported or older records are displayed separately for review.
3. Blocked newly entered manufacturer payments that exceed the outstanding balance.
4. Prevented closing a cycle while a session is open, sacks remain incomplete, or the manufacturer still owes money. Empty cycles cannot be closed.
5. Strengthened JSON backup validation for schema, dates, amounts, rates, sack counts, unique IDs, unique cycle/sack numbers and safe identifier characters.
6. Restricted sack colour values to plain colour names and retained HTML escaping for all dynamic text.
7. Invalid imports leave the current database unchanged. Import file size is limited to 10 MB.
8. If local stored data fails validation, the app no longer silently overwrites it. It provides a raw recovery export and requires a valid import before saving new work.
9. If local storage is full, the app restores the last successfully saved database instead of continuing with unsaved in-memory changes.
10. Corrected date validation to avoid timezone-related false rejections.
11. Corrected CSV export so manufacturer payments are separate payment rows instead of being repeated on every sack row.
12. Added Android file-picker support for JSON import and Save As support for backup/CSV export.
13. Hardened the Android WebView: external navigation blocked, universal file-URL access disabled, no internet permission, and Android automatic app-data backup disabled.
14. Added a GitHub Actions workflow to build a debug APK in a hosted Android build environment.

## Test coverage

- Financial arithmetic and partial manufacturer payments.
- Work-cycle creation and rate immutability across cycles.
- Session start/end.
- Multiple sacks and full-sack completion.
- Overpayment input rejection.
- Blocking cycle closure with outstanding balance.
- Successful cycle closure after full payment.
- JSON export and CSV export.
- CSV payment-row de-duplication.
- Invalid JSON import preserving existing data.
- Backup validation against unsafe IDs, duplicate IDs, markup colour input and invalid dates.
- Historical advance-payment display behaviour.

## Limitations / not verified

- Browser-driven UI automation was blocked by the execution environment's browser policy. Core application functions were tested through a JavaScript test harness, not by tapping every screen on a physical phone.
- Android SDK, Android Gradle Plugin build environment and Gradle executable were not installed here. The APK was not compiled, installed or tested on a physical Android device.
- The Android Kotlin wrapper was statically reviewed but not compiled in this environment.
- Data is stored in local WebView storage and is not encrypted with an app PIN. Anyone who can unlock the phone and open the app can view its records.
- A release APK requires a private signing key. The included workflow produces a debug APK only.

Do not enter real financial records until the APK has been built and the full flow has been checked on the target phone.
