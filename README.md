# Arrow Escape — Android APK Cloud Build

This is a native Android (Kotlin) version of Arrow Escape. **Unity Hub and Unity are not required.**
The APK is built on GitHub Actions cloud runners using Gradle and Android SDK.

## Included
- Native Android portrait game
- Arrow grid puzzle gameplay
- Lives, levels, coins, hint, restart
- Deterministic generated puzzles
- Google Mobile Ads **Next-Gen SDK**
- Test banner, rewarded video (+30 coins), and interstitial between level transitions (every 3 completed levels)
- GitHub Actions workflow that builds and uploads a debug APK
- No in-app purchases

## Build APK without installing development tools
1. Create a GitHub repository named `ArrowEscape`.
2. Upload the contents of this ZIP to the repository root (not the ZIP itself).
3. Open the repository's **Actions** tab.
4. Select **Build Arrow Escape APK** and click **Run workflow**. A push to `main` also triggers it.
5. Wait for the workflow to finish successfully.
6. Open the completed workflow run, scroll to **Artifacts**, and download `ArrowEscape-debug-apk`.
7. Extract the artifact ZIP and install the APK on your Android phone. You may need to allow installation from that source.

## Ads: test mode only
The project uses Google's official sample App ID and test ad unit IDs. This is intentional: never click your own live ads while testing. Test ads do not generate revenue.

Before public release:
1. Create/register the app in your AdMob account.
2. Replace `SAMPLE_APP_ID`, `BANNER_ID`, `REWARDED_ID`, and `INTERSTITIAL_ID` in `ArrowEscapeActivity.kt` with your own AdMob identifiers.
3. Implement and verify Google UMP consent flow for regions where consent is required, provide a privacy policy, complete Play Console Data safety and ads declarations, and test on real devices.
4. Build a signed release AAB with a protected upload key. The current workflow creates a **debug APK**, not a Play Store release bundle.

## Important honest status
This is an initial native Android playable build foundation, not a finished commercial release. The game logic/UI and test-ad integration are implemented in source, but no cloud build has run yet and no APK has been generated or tested on a physical phone. The first GitHub Actions run is the build verification step.

## Current technical setup
- Android Gradle Plugin 8.13.2
- Kotlin 2.2.20
- compileSdk 36 / minSdk 24 / targetSdk 35
- GMA Next-Gen SDK 1.7.0
- Gradle 8.13 on GitHub Actions
- Package: `com.arrowescape.game`
