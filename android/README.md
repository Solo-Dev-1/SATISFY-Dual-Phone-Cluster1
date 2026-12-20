# SATISFY Dual Cluster — Android

Unified Advanced Edition foundation. Native Kotlin Android app with an adaptive phone/tablet dashboard.

## Build configuration

- Android Gradle Plugin: 8.9.2
- Kotlin Android plugin: 2.0.21
- Java target: 17
- compileSdk / targetSdk: 35
- minSdk: 26 (Android 8.0)
- Version: 1.0.0 (versionCode 100)

## Current Android features

- Adaptive dark dashboard with Overview, Devices, Tasks, Performance and Settings sections.
- Responsive layouts for phone and tablet widths, with bottom navigation.
- Master / Worker role selection.
- Wi-Fi Direct peer discovery and per-peer connection requests.
- Connection status refresh and disconnect action.
- Local diagnostics for device model, Android release, battery and system memory.
- Runtime nearby-device permission request for supported Android versions.

## Compatibility

The app's declared minimum OS is Android 8.0 (API 26). Actual Wi-Fi Direct support depends on hardware, OS version, permissions and manufacturer implementation. Devices without compatible Wi-Fi Direct support cannot use peer discovery. The UI adapts to different screen widths, but physical testing across device models is still required.

## Security and functionality boundary

This foundation does **not** yet implement app-level secure pairing, authenticated encrypted transport, persistent peer identity, task dispatch, remote task execution, worker balancing, or result collection. The Tasks screen clearly reports that task execution is not enabled. A formed Wi-Fi Direct group is not proof of peer identity. Do not send task data until a reviewed authenticated key-exchange protocol, peer verification, replay protection and encrypted transport are implemented and tested. Task handlers must remain allow-listed; arbitrary shell/code execution is out of scope.

Device RAM and battery values are local diagnostics. Hardware resources are not combined across devices.

## Build

The GitHub Actions workflow builds a debug APK and uploads it as an artifact when the workflow succeeds. Install the artifact on test devices only after reviewing the workflow result. Test discovery and connection on the actual hardware; emulator success cannot prove Wi-Fi Direct compatibility.
