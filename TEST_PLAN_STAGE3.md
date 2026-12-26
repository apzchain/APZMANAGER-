# Stage 3 device test plan
- [ ] Backup a single-APK app and a split-APK app.
- [ ] Confirm `.apzbkp` is encrypted and not a plain ZIP.
- [ ] Verify SHA-256 manifest for every APK entry.
- [ ] Tamper with a backup copy and confirm AES-GCM authentication fails.
- [ ] Restore and approve the Android PackageInstaller prompt.
- [ ] Test install permission denied/granted.
- [ ] Confirm logs record success and failure.
- [ ] Test Android 13, 14 and 15.
- [ ] Verify documented limitation after clearing APZ app data.
