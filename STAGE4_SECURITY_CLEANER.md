# APZ Manager — Stage 4: Security & Cleaner Engine

## Implemented
- SAF-only folder selection through Android's `OpenDocumentTree` picker.
- Recursive, bounded scan (maximum 2,000 files and depth 8 by default).
- Candidate hints for `.tmp`, `.log`, `.bak`, `.cache`, thumbnail and `cache_` names.
- Explicit per-file selection and a second confirmation dialog before deletion.
- Refresh scan after deletion.
- Uses persisted SAF read/write permission where the provider supports it.

## Safety and Android limitations
- The engine only sees the folder the user selected and the descendants exposed by that document provider.
- It does not access another app's private data, silently traverse `/Android/data`, or claim direct `/Android/obb` access.
- SAF providers may reject deletion; the UI reports the number actually deleted.
- Candidate classification is heuristic. The user must review every item; no automatic deletion is performed.
- Shizuku/Root integration remains optional and is not implemented by this SAF module.

## Build
Requirements: Android Studio Koala or newer, JDK 17, Android SDK Platform 35, Gradle 8.9.
Open this directory as a project and run Gradle Sync, then `app > Tasks > build > assembleDebug`.
The uploaded Stage 3 archive did not include `gradlew` or `gradle-wrapper.jar`; therefore this package does not pretend to contain a working wrapper binary or a prebuilt APK. Android Studio can import the project and provision the required Gradle distribution. A release APK must be built and signed in the user's Android build environment.

## Reproducibility
- `compileSdk = 35`, `minSdk = 33`, `targetSdk = 35`
- Java/Kotlin target: 17
- Gradle distribution: 8.9
- Application ID: `com.apz.manager`
