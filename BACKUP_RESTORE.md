# APZ Backup & Restore Engine — Stage 3

## Included
- Backup of base APK and split APKs from PackageManager source paths.
- ZIP payload with package metadata and per-entry SHA-256 manifest.
- AES-256-GCM authenticated encryption using a non-exportable Android Keystore key.
- Integrity verification before restore.
- Restore via Android PackageInstaller session; Android confirmation remains required.
- Local operation log.
- OBB backup from a user-selected Storage Access Framework folder.\n- OBB export to a user-selected destination folder.\n- Shizuku bridge interface for future adapter integration.

## Not yet implemented
- Private application data backup.
- Direct OBB directory access or OBB restore to `/Android/obb`.
- Operational Shizuku user service and permission lifecycle.
- Exportable recovery key / migration between devices.

## Keystore lifecycle warning
The encryption key is tied to this app installation and device. Clearing app data, uninstalling the app, key invalidation, or device reset may make existing encrypted backups undecryptable. Do not treat these files as portable backups.

## OBB
Android 13+ restricts broad access to Android/obb. This stage deliberately does not claim automatic OBB backup. A future SAF folder-picker or properly authorized Shizuku adapter is required.

## Storage
`Android/data/com.apz.manager/files/APZBackups/`
