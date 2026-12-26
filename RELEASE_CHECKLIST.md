# Release checklist

- [ ] Run Gradle Sync with JDK 17 and SDK 35.
- [ ] Build debug APK and install on Android 13+ test device.
- [ ] Test valid APK, invalid APK, signed APK, and incompatible APK.
- [ ] Test XAPK with base + split APKs; verify missing base is rejected.
- [ ] Test denied and granted unknown-source permission paths.
- [ ] Test uninstall cancel and confirm paths.
- [ ] Verify system apps do not show an uninstall action.
- [ ] Review Google Play policy before requesting `REQUEST_INSTALL_PACKAGES`.
- [ ] Configure release signing outside source control.
- [ ] Do not publish debug keystore or local.properties.
