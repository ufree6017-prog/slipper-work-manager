# Slipper Stitching Work Manager

Offline-first Android-oriented work register for a home-based slipper-strap stitching worker.

## Features

- Work/payment cycles with rates fixed per cycle.
- Multiple material-delivery sessions per cycle.
- Individual sack colour and pair-count records.
- Whole-sack completion tracking.
- Worker's gross earnings, brother's payable amount, and net earnings.
- Manufacturer payment history with partial payments and outstanding balance.
- Cycle/session history.
- JSON backup import/export and CSV summary export.
- Local storage; no login and no network permission in the Android wrapper.

## Run the web version

Open `index.html` in a modern browser or serve this folder from localhost/HTTPS. Browser localStorage is used for records. Export a JSON backup regularly.

## Android APK project

The `android/` directory contains a native Android WebView wrapper. It includes Android document-picker support for JSON backup import and Android Save As support for exported files. It has no internet permission, blocks external navigation, disables universal file-URL access, and disables Android automatic app-data backup.

To build locally, install Android Studio, JDK 17, Android SDK Platform 35 and Build Tools 35.0.0, then open the `android/` directory. Use Gradle 8.9 and run `gradle assembleDebug` from that directory. The APK is generated at `android/app/build/outputs/apk/debug/app-debug.apk`.

A GitHub Actions workflow is included at `.github/workflows/android-apk.yml`. Push the project to a GitHub repository's `main` branch (or manually run the workflow); it builds the debug APK and uploads it as the `work-manager-debug-apk` workflow artifact.

**No compiled APK is included in this source package.** The build environment used for this audit does not have the Android SDK or Gradle installed, so a binary APK could not be compiled or device-tested here.

## Financial rules

- Only completed pairs count toward earnings and brother's payable amount.
- Worker's earnings = completed pairs × worker rate.
- Brother's payable = completed pairs × brother rate.
- Net earnings = worker's earnings − brother's payable.
- Manufacturer outstanding = max(0, worker's earnings − manufacturer payments received).
- If recorded manufacturer payments exceed calculated earnings (for example, an advance or legacy record), outstanding is shown as zero and the excess is shown as an advance/overpayment for review.
- New payments entered in the app cannot exceed the current outstanding amount.
- A cycle cannot be closed while a session is open, sacks remain incomplete, or an outstanding manufacturer balance remains.

## Tests

Run `node tests/audit.test.js` and `node tests/workflow.test.js` with Node.js. These exercise the 500-pair financial example, partial-payment arithmetic, data validation, invalid dates, unsafe IDs, markup injection in colour fields, import/export, cycle/session workflows and rate immutability. See `AUDIT_REPORT.md` for results and limitations.

## Security and privacy notes

- The Android wrapper loads bundled local assets only, blocks external page navigation, and requests no network permission.
- Imported JSON is size-limited and schema-validated before replacing existing data.
- Dynamic text is HTML-escaped; imported identifiers are restricted to safe characters because IDs are inserted into action attributes.
- Data is stored in the app's local WebView storage. It is not encrypted with a user PIN. Anyone with access to an unlocked phone and the app can view its records. Export backups should be kept somewhere private.
- Clearing app storage or uninstalling the app can erase records. Export backups before reinstalling or changing phones.
