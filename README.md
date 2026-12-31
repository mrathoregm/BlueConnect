# BlueConnect

Offline-first native Android Bluetooth companion app, focused on Bluetooth earbuds and multipoint visibility.

## Download APK

**[Download the latest BlueConnect APK](https://github.com/mrathoregm/BlueConnect/releases/download/latest/app-debug.apk)**

GitHub Actions builds the Android APK and publishes it to the stable download link above whenever code is pushed to `main`.

## What it can do
- Show paired Bluetooth devices and available device names.
- Scan nearby Bluetooth devices (with runtime permission).
- Show address, bond state, device class and supported profile connection states when Android exposes them.
- Open Android Bluetooth settings for system-authorized pairing, disconnect and forget/unpair actions.
- Work locally without an account, backend or internet connection.

## Important Android limitations
A normal third-party Android app cannot reliably identify another phone connected to a multipoint earbud. The earbud firmware must expose that information through a vendor protocol/app or a supported Bluetooth profile. Android also restricts programmatic disconnect and unpair operations for ordinary apps. BlueConnect therefore provides honest status reporting and a shortcut to system settings; it does not use hidden APIs or bypass permissions.

## Build
GitHub Actions builds on every push to `main`. You can also run **Actions → Build Android APK** manually. The workflow publishes both a downloadable artifact and a stable Release asset.

No server, account, analytics or paid API is required.
