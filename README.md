# APZ Manager

متن‌باز، مستقل و مبتنی بر Kotlin + Jetpack Compose برای مدیریت برنامه‌ها و ممیزی مجوزها.

## Stage 3 — Backup & Restore
- بکاپ APK پایه و Split APK
- آرشیو دارای manifest و هش SHA-256
- رمزنگاری AES-256-GCM با Android Keystore
- بررسی صحت فایل‌ها قبل از بازیابی
- بازیابی با PackageInstaller و تأیید سیستم
- ثبت گزارش عملیات
- بکاپ و خروجی‌گرفتن OBB با انتخاب پوشه توسط کاربر (SAF)\n- رابط توسعه برای اتصال آتی Shizuku

## محدودیت‌های مهم
- داده خصوصی برنامه‌های دیگر بکاپ نمی‌شود.
- بکاپ و بازیابی OBB نیازمند انتخاب پوشه مبدأ و مقصد توسط کاربر است؛ انتقال بی‌صدای `/Android/obb` انجام نمی‌شود.
- Shizuku فقط interface دارد و سرویس اجرایی آن هنوز متصل نشده است.
- کلید Keystore به نصب فعلی برنامه و دستگاه وابسته است؛ حذف داده برنامه یا uninstall ممکن است بکاپ‌های قبلی را غیرقابل‌بازیابی کند.

## Build
Android Studio Koala+, JDK 17, Android SDK 35. پروژه را باز کنید، Gradle Sync و سپس Build APK(s) را اجرا کنید.


## Build and release validation

See [`docs/BUILD_RELEASE_AND_DEVICE_TESTS.md`](docs/BUILD_RELEASE_AND_DEVICE_TESTS.md) for Debug APK generation, API 33/34/35 emulator validation, and signed APK/AAB release configuration. GitHub Actions workflow: `.github/workflows/android-ci.yml`.
