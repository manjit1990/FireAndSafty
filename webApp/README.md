# Fire Safety Web App

The web target uses the same shared Compose screens and Firebase Auth/Firestore repositories as the Android and iOS apps. The web target also provides browser-specific map, media picker, session, device ID, and notification implementations.

## Firebase setup

Register a **Web app** in the same Firebase project used by the mobile apps. Copy its web config to `webApp/firebase-config.json` using `firebase-config.example.json` as the shape. The web config takes precedence over `androidApp/google-services.json` so the browser uses the registered web app ID and API key.

In Firebase Console:

1. Enable Email/Password authentication and add the local development host and production hosting domain to Authentication's authorized domains.
2. Enable Cloud Storage. The completion media picker uploads images and videos there.
3. Deploy the Storage rules from the repository root with `firebase deploy --only storage`.

The web, Android, and iOS clients use Firebase Storage for work-order and message attachments and save cloud URLs with their records. Timesheets use the shared SQLDelight cache with Firestore sync and retry on subsequent app starts when a network write fails.

## Scheduling and invoice workflow

Technician assignment is committed by the `assignWorkOrder` Cloud Function. It checks assignment permissions, availability, required certifications, existing visits, and travel buffers in a transaction. Configure technician availability from **User & Role Management** and deploy the function before using assignment:

```powershell
npm install --prefix functions
npm run build --prefix functions
firebase deploy --only functions
```

Invoices are stored in Firestore with durable `INV-YYYY-NNNNNN` numbers, configurable tax settings, editable line items, and draft/sent/paid status. Sending opens the device's email app; staff record the sent or paid state in the invoice screen.

## Run and publish

Run the browser development target with `./gradlew :webApp:jsBrowserDevelopmentRun` (Windows: `gradlew.bat :webApp:jsBrowserDevelopmentRun`). Build the production site with `./gradlew :webApp:jsBrowserProductionWebpack`, then publish the generated `webApp/build/kotlin-webpack/js/productionExecutable` folder with Firebase Hosting.

Map tiles and Leaflet are loaded from their public web endpoints, so map display requires an internet connection. Work order pins are shown only when a real site coordinate is recorded.

Browser notifications are checked while the web app is open. The app asks permission through an in-app web prompt when overdue work appears. Closed-tab push notifications need separate Firebase Cloud Messaging, VAPID, and service-worker setup. Direct camera capture depends on browser support; the file picker remains available as a fallback.

## iPhone/iPad web keyboard compatibility

`src/jsMain/resources/ios-keyboard-compat.js` loads before the Compose JS bundle. It is a narrowly scoped temporary workaround for Compose 1.9.3's repeated backing-input focus requests (JetBrains [CMP-10825](https://youtrack.jetbrains.com/issue/CMP-10825), [PR 3446](https://github.com/JetBrains/compose-multiplatform-core/pull/3446)). It checks the actual ShadowRoot's focused element and suppresses duplicate requests in the same gesture, while preserving a new user tap. Android, desktop, normal HTML inputs, passwords and input values are not modified by this guard. No native app dependency versions or code change.

Run the automated logic tests with `node --test webApp/tests/ios-keyboard-compat.test.cjs` from the repository root. Then build the JS production bundle and confirm that both `index.html` and `ios-keyboard-compat.js` are copied next to `webApp.js`. Before deploying to the client, test on a real iPhone/Safari (record iOS version; also test Chrome on iOS), Android Chrome, and desktop Chrome/Firefox/Safari:
- fresh login email/password, signup name/email/password/phone, and sign-in password show/hide;
- admin customer/work-order address and search, technician notes, numeric fields and multiline input;
- tap, type, paste, select/edit existing text, switch fields, dismiss and reopen keyboard, and scroll with keyboard visible;
- verify submit and validation work without changing production client records in testing.

Do not treat these unit tests as proof that the real iPhone keyboard opens. A separate device test is required. Remove or re-evaluate this guard when upgrading Compose's web input implementation; the upstream fix is included in Compose 1.12.2, but later versions may have further text input issues.
