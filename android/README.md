# Android Application

A native Kotlin Android app skeleton now lives in this folder.

## Project

- Gradle Kotlin DSL.
- Android Gradle Plugin 8.9.2.
- Kotlin Android plugin 2.0.21.
- Java 17 bytecode target.
- compileSdk 35, targetSdk 35, minSdk 26.
- Application ID: com.satisfy.dualcluster.

## Current screens

- Role selection: Master or Worker.
- Role placeholder screen with honest disconnected status.
- Back navigation to role selection.

## Build

Open the `android/` folder in Android Studio, allow Gradle sync, then build the app. A Gradle wrapper has not been committed yet, so use an installed Gradle/Android Studio setup to import the project.

## Not implemented

- Wi-Fi Direct discovery or connection.
- Pairing code transfer or approval over the network.
- Authenticated encryption or key exchange.
- Persistent paired-device storage.
- Task distribution between Android devices.

The app currently demonstrates only the initial role-selection UI. It does not connect devices or run remote tasks. The Python prototype remains separate.
