# BlueConnect

Premium, offline-first Android Bluetooth companion.

## Download
[Download latest APK](https://github.com/mrathoregm/BlueConnect/releases/download/latest/app-debug.apk)

## Features
- Premium dark interface with BlueConnect launcher icon.
- Paired device list, nearby Bluetooth discovery and device details.
- Dedicated **JBL Secure Control** page for JBL Tune 245NC.
- One-tap shortcuts to Android Bluetooth settings and the official JBL Headphones app.
- Private, local-first design; no account or cloud backend.

## JBL Tune 245NC security notes
The official JBL quick start guide documents multipoint for a maximum of two devices and shows the touch gesture used to add a second device. BlueConnect provides a dedicated guide and safe shortcuts, but it cannot remotely identify, block, or disconnect another person's phone from the earbuds. Android does not expose that control to ordinary third-party apps.

If an unknown phone has been paired, follow the JBL factory-reset procedure in the official guide, then pair the earbuds only with your own phone. Manage this phone's own Bluetooth connection through Android Settings.

## Build
GitHub Actions builds on every push to `main`, uploads an APK artifact, and publishes a Release asset.


Build status: the latest source includes the Kotlin compile fixes and will be validated by the next Actions run.
