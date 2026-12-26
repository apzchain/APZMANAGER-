# راهنمای ساخت APZ Manager در Android Studio

1. Android Studio نسخه Koala یا جدیدتر را نصب کنید.
2. JDK 17 و Android SDK Platform 35 را از SDK Manager نصب کنید.
3. فایل ZIP را استخراج کنید و پوشه `APZ-Manager` را در Android Studio باز کنید.
4. اجازه دهید Gradle Sync انجام شود و وابستگی‌ها دریافت شوند.
5. از منوی Build گزینه Build APK(s) را انتخاب کنید یا از پنجره Gradle مسیر `app > Tasks > build > assembleDebug` را اجرا کنید.
6. خروجی Debug معمولاً در مسیر `app/build/outputs/apk/debug/app-debug.apk` ساخته می‌شود.
7. برای انتشار، از `Build > Generate Signed Bundle / APK` استفاده کنید و کلید امضای خودتان را بسازید و امن نگه دارید.

**نکته:** ZIP ورودی Stage 3 فاقد فایل اجرایی Gradle Wrapper (`gradlew` و `gradle-wrapper.jar`) بود. بنابراین هیچ فایل APK از پیش‌ساخته یا Wrapper جعلی در این بسته قرار داده نشده است. APK فقط پس از Build واقعی در Android Studio تولید می‌شود.
