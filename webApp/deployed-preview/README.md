# Web technician schedule and map patch (2026-12-30)

The current deployed Firebase admin portal is newer than the Kotlin source checkout. Its separate portal.js and portal-store.js were not present in main. Do not replace production hosting with a full build from that older checkout.

The Kotlin shared Day timeline now uses 24-hour hour/appointment labels only when getPlatform() is Web; native Android/iOS keep their prior formatting. The JS MapView uses building-level zoom for a single known point.

`technician-time-map.py` is the reproducible, guarded overlay for the current deployed web build: apply to a copy of the original existing deployed files (after adding the keyboard guard, before the technician patch). It verifies each exact replacement, so it fails on unrelated versions instead of silently overwriting them. It fixes the compiled Day timeline and single-pin zoom, copies existing verified building coordinates on creation, requires selection of an exact map address if a work order lacks coordinates on assignment, and saves the coordinates using the existing authorized admin transaction before assignment. It does not change stored times, Firestore rules, functions, or native builds. It does not infer coordinates from partial addresses.

Run `python3 webApp/deployed-preview/technician-time-map.py /path/to/copied/current/firebase/dist` once. Run node --check on the three changed JS files. Verify the physical technician Day and assignment-to-map views with test records before production release. The current Firebase test preview was published from this overlay, not from a full Gradle rebuild.

The deployed preview payload SHA-256 manifest records the currently served files; preview URL https://firesafety-1ab17--ios-keyboard-test-kt7qhhjb.web.app (expires 2027-01-06). The admin source remains to be reconciled with the full current project source when it is pushed.
