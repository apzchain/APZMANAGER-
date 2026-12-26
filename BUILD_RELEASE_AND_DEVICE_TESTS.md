# APZ Manager — Build, device validation and signed release

**Application ID:** `com.apz.manager`  
**Debug application ID:** `com.apz.manager.debug`  
**Minimum Android:** API 33 (Android 13)  
**Compile/target SDK:** 35  
**JDK:** 17  
**Gradle:** 8.9  

## Build a Debug APK

1. Install Android Studio (Koala or newer), JDK 17 and Android SDK Platform 35 + Build Tools.
2. Open the `APZ-Manager` directory in Android Studio and allow Gradle sync.
3. Run **Build > Build Bundle(s) / APK(s) > Build APK(s)**, or run `:app:assembleDebug`.
4. APK output: `app/build/outputs/apk/debug/app-debug.apk`.
5. Install with `adb install -r app/build/outputs/apk/debug/app-debug.apk`.

The repository archive currently does not include the Gradle wrapper JAR or a wrapper executable. Android Studio can import the project using its configured Gradle installation; CI uses Gradle 8.9 directly. Do not treat this source ZIP as an APK.

## Validate Android 13 / 14 / 15

The GitHub Actions workflow `.github/workflows/android-ci.yml` creates API 33, 34 and 35 emulators, builds the Debug APK, installs it, launches the main activity and runs the instrumentation smoke test. These are emulator checks, not certification on physical devices.

## Create a release signing key

Create and securely back up your own long-lived upload/release key. Example (run locally; never commit the resulting file):

```bash
keytool -genkeypair -v -keystore apz-release.jks -alias apz-manager \
  -keyalg RSA -keysize 4096 -validity 10000
```

For GitHub Actions, add these repository Actions secrets:

- `APZ_RELEASE_KEYSTORE_BASE64` — base64 of the JKS file (`base64 -w 0 apz-release.jks`)
- `APZ_RELEASE_STORE_PASSWORD`
- `APZ_RELEASE_KEY_ALIAS`
- `APZ_RELEASE_KEY_PASSWORD`

Then run the **Android CI** workflow on `main`/`master` or via **workflow_dispatch**. The signed artifacts are uploaded as `APZ-Manager-signed-release`:

- `app-release.apk` — signed sideloadable APK
- `app-release.aab` — signed Android App Bundle for Play Console

**Signing warning:** preserve the private key and passwords. If you lose the key, future updates may require Play App Signing recovery or a new application identity. Never send the keystore or passwords in chat.

## Current validation status

No Android SDK, emulator, or Gradle installation is available in the authoring container. Therefore this package does not claim that APK compilation, installation on API 33/34/35, or release signing has already succeeded. The included CI workflow is the reproducible path to perform those checks in a provisioned Android environment.
