# PocketServer

Lightweight Android HTTP File Server for legacy devices.

## Description

PocketServer turns your Android phone into a small local HTTP file server.
Connect your laptop or another device to the same Wi-Fi network, open the
displayed URL in a browser, and browse/download files shared from the phone.

Designed specifically for older Android devices (Android 2.3.6 Gingerbread,
API level 10) such as the Samsung Galaxy Y Duos GT-S6102.

## Device Compatibility

- **Device:** Samsung Galaxy Y Duos GT-S6102
- **OS:** Android 2.3.6 Gingerbread
- **API Level:** 10
- **CPU:** ARMv6 (armeabi)
- **RAM:** ~290 MB

## Build Instructions

The APK is built through GitHub Actions:

1. Push to the `main` branch or trigger the workflow manually from the
   GitHub Actions tab.
2. The workflow builds a debug APK using:
   - Android Gradle Plugin 3.2.1
   - Gradle 4.6
   - JDK 8
   - Compile SDK 28 / Build Tools 28.0.3
   - minSdkVersion 10 / targetSdkVersion 10

## How to Download the APK

1. Go to the **Actions** tab in the GitHub repository.
2. Select the **Build PocketServer APK** workflow run.
3. Download the **PocketServer-APK** artifact.
4. The artifact contains `app-debug.apk`.

## How to Install

Install the APK using ADB:

```bash
adb install -r app-debug.apk
```

## How to Start the Server

1. Open the PocketServer app on your phone.
2. Make sure Wi-Fi is connected.
3. Tap **START SERVER**.
4. The screen will display the server URL (e.g., `http://192.168.1.100:8080`).

## How to Access from a Laptop

1. Connect your laptop to the same Wi-Fi network as the phone.
2. Open a web browser.
3. Enter the URL displayed by the app (e.g., `http://192.168.1.100:8080`).
4. Browse folders and download files.

## How to Stop the Server

Tap **STOP SERVER** in the app. The server socket and worker threads are
shut down cleanly. You can start the server again at any time.

## Current Limitations

- Only one shared directory is supported (`PocketServer/` on external
  storage, or internal app storage as a fallback).
- No user-configurable shared directory in this version.
- No file upload functionality.
- HTTP/1.0 style responses with `Connection: close`.
- No HTTPS support (local network only).

## Security Considerations

- Directory traversal attacks are blocked via canonical path resolution.
- Only files inside the configured shared directory are accessible.
- HTML output is escaped to prevent XSS in directory listings.
- The server is only accessible on the local Wi-Fi network.
- No port forwarding or public internet exposure is configured.

Both the phone and the client device must be on the same Wi-Fi network.
