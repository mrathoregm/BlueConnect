# BlueConnect

Offline-first native Android Bluetooth companion app, focused on Bluetooth earbuds and multipoint visibility.

## What it can do
- Show paired Bluetooth devices and available device names.
- Scan nearby Bluetooth devices (with runtime permission).
- Show address, bond state, device class and supported profile connection states when Android exposes them.
- Open Android Bluetooth settings for system-authorized pairing, disconnect and forget/unpair actions.
- Work locally without an account, backend or internet connection.

## Important Android limitations
A normal third-party Android app cannot reliably identify another phone connected to a multipoint earbud. The earbud firmware must expose that information through a vendor protocol/app or a supported Bluetooth profile. Android also restricts programmatic disconnect and unpair operations for ordinary apps. BlueConnect therefore provides honest status reporting and a shortcut to system settings; it does not use hidden APIs or bypass permissions.

## Build
Open this repository in Android Studio, or let GitHub Actions build the debug APK:
1. Push to `main` (or run the workflow manually).
2. Open **Actions → Build Android APK**.
3. Download the `BlueConnect-debug-apk` artifact.

No server, account, analytics or paid API is required.
