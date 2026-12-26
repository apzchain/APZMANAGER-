# راهنمای ساخت APZ Manager

## نیازمندی‌ها
- JDK 17
- Android Studio Koala یا جدیدتر
- Android SDK Platform 35 و Build Tools نصب‌شده
- Gradle Wrapper نسخه 8.9

## ساخت Debug
```bash
./gradlew --no-daemon clean :app:testDebugUnitTest :app:assembleDebug
```
خروجی معمول:
`app/build/outputs/apk/debug/app-debug.apk`

## نصب روی دستگاه متصل
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.apz.manager/.MainActivity
```

## بررسی نسخه اندروید
```bash
adb shell getprop ro.build.version.sdk
```
Android 13/14/15 به‌ترتیب API 33/34/35 هستند.

## امضای Release
کلید امضای خصوصی را وارد مخزن نکنید. متغیرهای محیطی زیر را در محیط امن CI تنظیم کنید:
`APZ_KEYSTORE_PATH`, `APZ_KEYSTORE_PASSWORD`, `APZ_KEY_ALIAS`, `APZ_KEY_PASSWORD`.
پیکربندی امضای پروژه‌ی اصلی باید این متغیرها را مصرف کند.
