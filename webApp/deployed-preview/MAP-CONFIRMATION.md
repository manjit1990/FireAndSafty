# New work order map pin confirmation (web only)

The current deployed web portal is newer than repository main. Do not use the older full Gradle build to overwrite Firebase. This guarded overlay applies only to the exact PWA preview snapshot from 30 December 2026, verified by input SHA-256. It makes no change to Firestore rules, cloud functions or native projects.

Run `python3 webApp/deployed-preview/new-order-map-confirmation.py /path/to/copy/of/pwa/dist`. New saved buildings require an explicit confirmed Google Places result, and new one-time orders and new orders for legacy buildings require valid coordinates before creation. Confirmed coordinates transfer to assignment. Pointer selection runs before blur on touch devices. The technician map icon uses explicit same-origin asset URLs. No migration of existing work orders is performed.

Run the two Node test files with jsdom installed, passing the patched dist directory. Both tested the actual patched JavaScript with mocked Firebase/Places and map functions. Physical device and live authenticated map verification remain required. This is not a rebuilt Gradle distribution. Previous PWA demo and production are retained as separate backups; test deployment is only to the existing pwa-demo preview channel.
