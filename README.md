# PocketServer

Lightweight Android HTTP File Server for legacy devices.

[![Build](https://img.shields.io/github/actions/workflow/status/Sagar0810k/POcket-Server/android.yml?branch=main)](https://github.com/Sagar0810k/POcket-Server/actions/workflows/android.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)
[![Platform: Android](https://img.shields.io/badge/Platform-Android-green.svg)](README.md)
[![API Level: 10](https://img.shields.io/badge/API-10+-blue.svg)](README.md)

## About

**PocketServer** turns an old Android phone into a small local HTTP file server so you can browse and download files from a laptop or another device on the same Wi-Fi network.

It is designed specifically for very old Android hardware — originally the **Samsung Galaxy Y Duos GT-S6102** running **Android 2.3.6 Gingerbread (API 10)** — with limited RAM (~290 MB) and an ARMv6 CPU. Because it targets API 10, it uses only traditional Android APIs: `Activity`, XML layouts, Java classes, and the built-in `java.net` networking stack. No Kotlin, no AndroidX, no AppCompat, no Jetpack Compose, and no external libraries are required.

### Goals

- Run on Android 2.3.6 / API 10 with minimal resources
- Serve files over HTTP from a dedicated shared directory
- Provide directory browsing and file download through any web browser
- Block directory-traversal attacks
- Build entirely through GitHub Actions (no Android Studio needed on the developer machine)

## Device Compatibility

| Property | Value |
|----------|-------|
| Device | Samsung Galaxy Y Duos GT-S6102 |
| OS | Android 2.3.6 Gingerbread |
| API Level | 10 |
| CPU | ARMv6 (armeabi) |
| RAM | ~290 MB |
| Kernel | Linux 2.6.35.7 |

## Architecture

```mermaid
flowchart TD
    A[User taps START SERVER] --> B[MainActivity]
    B --> C[HttpServer.start()]
    C --> D[ServerSocket on port 8080]
    D --> E[Accept loop thread]
    E --> F[ClientHandler thread pool]
    F --> G[Parse HTTP request]
    G --> H{GET / HEAD?}
    H -->|Yes| I[FileManager.resolveFile]
    H -->|No| J[405 Method Not Allowed]
    I --> K{Path inside shared root?}
    K -->|Yes| L[Serve file or directory listing]
    K -->|No| M[403 Forbidden]
    L --> N[HTTP response to client]
    J --> N
    M --> N
    style D fill:#e1f5e1,stroke:#333
    style E fill:#fff3e0,stroke:#333
    style F fill:#fff3e0,stroke:#333
```

### System Overview

```mermaid
graph LR
    subgraph Phone["Android Phone (API 10)"]
        UI[MainActivity UI]
        HS[HttpServer]
        CH[ClientHandler pool]
        FM[FileManager]
        NW[NetworkUtils]
        SD[(Shared Directory /sdcard/PocketServer/)]
    end

    subgraph Client["Laptop / Browser on Same Wi-Fi"]
        Browser[Web Browser]
    end

    UI -->|start/stop| HS
    HS -->|accept| CH
    CH -->|request| FM
    FM -->|validate path| SD
    CH -->|HTTP response| Browser
    NW -.->|IP address| UI

    style Phone fill:#e3f2fd,stroke:#01579b
    style Client fill:#f3e5f5,stroke:#4a148c
```

## Device Compatibility

- **Device:** Samsung Galaxy Y Duos GT-S6102
- **OS:** Android 2.3.6 Gingerbread
- **API Level:** 10
- **CPU:** ARMv6 (armeabi)
- **RAM:** ~290 MB

## Build Instructions

The APK is built through GitHub Actions:

1. Push to the `main` branch or trigger the workflow manually from the GitHub Actions tab.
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

Tap **STOP SERVER** in the app. The server socket and worker threads are shut down cleanly. You can start the server again at any time.

## Current Limitations

- Only one shared directory is supported (`PocketServer/` on external storage, or internal app storage as a fallback).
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

## License

This project is licensed under the MIT License. See [LICENSE](LICENSE) for details.

---

Both the phone and the client device must be on the same Wi-Fi network.
