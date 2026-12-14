# iOS builds

The iOS target uses the shared Kotlin/Compose screens and is built from `iosApp/iosApp.xcworkspace` after CocoaPods installs the shared framework.

## Create an IPA with GitHub Actions

The `iOS IPA` workflow exports a signed device IPA. It supports an App Store Connect export for TestFlight/App Store submission and an Ad Hoc export for devices registered in the provisioning profile. Both require an Apple Developer team and a matching distribution certificate and provisioning profile for the bundle ID in `Configuration/Config.xcconfig`.

Add these repository Actions secrets before running the workflow:

- `IOS_CERTIFICATE_BASE64`: base64-encoded Apple Distribution `.p12` certificate.
- `IOS_CERTIFICATE_PASSWORD`: password used when exporting that `.p12` file.
- `IOS_PROVISIONING_PROFILE_BASE64`: base64-encoded App Store Connect or Ad Hoc `.mobileprovision` file matching the selected export method and app bundle ID.
- `IOS_TEAM_ID`: the 10-character Apple Developer Team ID.

On macOS, encode the two files with `base64 -i distribution.p12` and `base64 -i profile.mobileprovision`, then save the output as the corresponding GitHub secret. The workflow installs the certificate in a temporary keychain, builds the iOS app, and removes the keychain after export.

Run **Actions → iOS IPA → Run workflow**, choose the export method, then download the `FireSafetyServiceManagement-ipa` artifact from the completed run. Pushing a tag such as `ios-v1.0.0` also runs the workflow with the Ad Hoc export method. Ad Hoc installation is limited to the devices included in that profile; the App Store Connect IPA is intended for TestFlight/App Store distribution.

The existing `iOS Simulator Build for Appetize` workflow remains the unsigned simulator build for pull requests and main branch changes. A simulator `.app` cannot be installed on a physical iPhone.
