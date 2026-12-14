# Firebase security rules tests

These tests verify work-order and note membership, technician status updates, message participants and sender identity, timesheet ownership, and Storage media access.

Install the test dependencies once:

```powershell
npm install --prefix rules-tests
```

Run against the local Firestore and Storage emulators:

```powershell
firebase emulators:exec --only firestore,storage --project demo-fire-safety-rules "npm test --prefix rules-tests"
```

Deploy the updated rules to the configured Firebase project after review:

```powershell
firebase deploy --only firestore:rules,storage
```

