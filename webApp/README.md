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
