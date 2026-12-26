# APZ Manager — Android 13+ source overlay

این بسته یک لایه‌ی سورس واقعی برای افزودن به مخزن `apzchain/APZMANAGER-` است.
شناسه‌ی برنامه `com.apz.manager` و حداقل SDK برابر 33 است.

## محتویات
- `build.gradle.kts` و `settings.gradle.kts`: پیکربندی ریشه برای AGP 8.7.3، Kotlin 2.0.21 و Gradle 8.9
- `app/build.gradle.kts`: ماژول Android
- `app/src/main/AndroidManifest.xml`: Manifest
- `app/src/main/java/com/apz/manager/MainActivity.kt`: رابط Compose برای انتخاب پوشه، اسکن و حذف با تأیید
- `app/src/main/java/com/apz/manager/security/SecurityCleanerEngine.kt`: موتور SAF با محدودیت عمق/تعداد
- تست طبقه‌بندی و GitHub Actions برای Debug APK

## نحوه‌ی اعمال
1. از شاخه‌ی فعلی مخزن یک نسخه پشتیبان/branch بسازید.
2. ZIP را در یک شاخه‌ی جدید روی مخزن extract/merge کنید.
3. فایل‌های Kotlin را با کلاس‌های هم‌نام موجود مقایسه کنید؛ مخزن فعلی چند فایل Kotlin در ریشه و چند پوشه‌ی نامتعارف دارد.
4. در صورت وجود کلاس `MainActivity` یا Manifest فعال دیگر، ادغام دستی لازم است تا duplicate class یا manifest conflict ایجاد نشود.
5. در Android Studio پروژه را Sync و سپس `:app:assembleDebug` اجرا کنید.

این بسته APK آماده یا امضای Release تولید نمی‌کند. ساخت باید در محیط Android SDK انجام شود.
SAF تنها به پوشه‌هایی دسترسی دارد که کاربر انتخاب کرده؛ دسترسی مستقیم به داده‌ی خصوصی برنامه‌های دیگر یا `/Android/obb` ادعا نمی‌شود.
