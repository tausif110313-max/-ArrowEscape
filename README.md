# Arrow Escape — Android Cloud Build

Native Android Kotlin starter project. Unity and Unity Hub are not required.

## Build an APK
1. Open the repository's **Actions** tab.
2. Select **Build Arrow Escape APK**.
3. Click **Run workflow** (or wait for the automatic run after a push to main).
4. When the run succeeds, open it and download the **ArrowEscape-debug-apk** artifact.
5. Extract the ZIP and install the APK on your Android phone. Android may ask you to allow installation from your browser/files app.

## Included
- Portrait Android arrow-grid puzzle, levels, lives, coins, hint and restart.
- Google Mobile Ads with Google's official test App ID and test banner/rewarded/interstitial IDs.
- Ads only; no in-app purchases.
- GitHub Actions builds the debug APK in the cloud; no local Android Studio installation required.

## Ads and release
Test ads do not earn money. Before public release, create your own AdMob app and ad units, replace the sample IDs in `app/src/main/AndroidManifest.xml` and `ArrowEscapeActivity.kt`, implement required consent/privacy flows, publish a privacy policy, and complete Play Console declarations. This workflow creates a **debug APK only**, not a signed Play Store AAB.

This is a playable starter prototype, not a finished commercial release. Build success must be confirmed in Actions and tested on a real Android device.
