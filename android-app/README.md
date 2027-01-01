# CyberFox Android
Native Kotlin + Jetpack Compose companion for Android recovery workflows.

## Beta 0.1 foundation
- Local Android device identity and build fingerprint
- User-triggered root availability probe
- USB host device enumeration and permission request
- Overview, device, USB, recovery, backup and rescue navigation
- Safety-first read-only behavior; no partition writes or flashing

## Build
Use Android Studio with JDK 17 and Android SDK 35, or run `gradle assembleDebug`.
APK: `app/build/outputs/apk/debug/app-debug.apk`
GitHub Actions builds on pushes affecting this folder and on manual dispatch.

## Connection architecture
Local mode reads Android Build properties; root is probed only after the user taps Check root.
USB mode enumerates attached devices and requests USB-host permission.
ADB-host and fastboot command transports are not implemented in 0.1 and must be added/tested before command and flash controls are advertised as operational.

## Safety
Match codename, partition layout, Android build, slot scheme, image header and trusted source before flashing. Keep stock boot/vendor_boot backups before recovery replacement.
