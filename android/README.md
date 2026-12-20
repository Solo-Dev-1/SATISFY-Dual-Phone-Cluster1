# SATISFY Dual Cluster — Android App

Native Kotlin Android application for the two-device cluster prototype.

## Project configuration

- Android Gradle Plugin: 8.9.2
- Kotlin Android plugin: 2.0.21
- Java target: 17
- compileSdk / targetSdk: 35
- minSdk: 26
- Application ID: `com.satisfy.dualcluster`

## Implemented in the current app

- Master / Worker role selection.
- Wi-Fi Direct peer discovery.
- A connection-request action for each discovered peer.
- Wi-Fi Direct group status reporting and disconnect control.
- Scrollable phone/tablet layout.
- Local device diagnostics: model, Android version, battery level, and system memory information.
- Runtime permission request for nearby-device discovery.

## Important limitations

This milestone establishes device discovery and Wi-Fi Direct connection controls only. It does **not** yet provide:

- Secure app-level pairing or identity verification.
- Authenticated encrypted task transport.
- Persistent paired-device identities or revocation.
- Task queue, task splitting, remote task execution, or result collection.
- Combined RAM, CPU, or GPU resources across devices.

A Wi-Fi Direct group being formed is not proof that the other app is trusted. Do not send task data until a reviewed authenticated key-exchange protocol, peer verification, replay protection, and encrypted transport are implemented and tested. Keep task types allow-listed; never add arbitrary shell or code execution.

## Build

Open the `android/` directory in Android Studio and allow Gradle sync. The GitHub Actions workflow `.github/workflows/android-build.yml` builds a debug APK and uploads it as an artifact when a matching workflow run succeeds.

## First two-device test

1. Install the same debug APK on both Android devices.
2. Turn on Wi-Fi on both devices.
3. Open the app and choose Master on one device and Worker on the other.
4. Scan for nearby devices on either device.
5. Select the other device and request a connection.
6. Follow any Android system confirmation shown.
7. Check the connection status on both devices, then test Disconnect.

The app must not be treated as a secure task cluster yet. Validate connection behavior on the actual devices before implementing task traffic.
