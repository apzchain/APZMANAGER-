# Installer and Uninstall design

## APK
The user selects a document with Android's Storage Access Framework. APZ stages it in app cache and streams it into a `PackageInstaller.Session`. The OS owns final install confirmation.

## XAPK/APKS
The archive is opened as ZIP. Only `.apk` entries are extracted; path components are discarded to avoid ZIP path traversal. The aggregate extracted APK size is capped at 1.5 GiB. A multi-APK archive must contain `base.apk`. All APKs are submitted in one full-install session. OBB data is deliberately ignored in this stage.

## Uninstall
A confirmation dialog inside APZ is followed by `Intent.ACTION_DELETE` with a `package:` URI. Android displays its own confirmation UI. System packages are not offered for removal.

## Security notes
- Do not install files automatically without an explicit user action.
- Android verifies package signatures and package compatibility.
- APKs from untrusted sources can still be malicious; review publisher and source.
- The PackageInstaller status receiver is non-exported.
