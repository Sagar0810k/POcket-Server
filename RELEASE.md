# PocketServer Release Notes

## Version 1.0 — Initial Release

### What's New

PocketServer 1.0 is the first release of a lightweight HTTP file server for legacy Android devices.

### Features

- **HTTP file server** on port 8080 using `java.net.ServerSocket`
- **Directory listing** with parent directory navigation
- **File download** via any web browser on the same Wi-Fi network
- **Start / Stop / Refresh IP** controls from the app UI
- **Dynamic IP detection** — no hardcoded addresses
- **Directory traversal protection** via canonical path resolution
- **HTML escaping** in generated directory listings to prevent XSS
- **Thread pool** (max 10 workers) for handling multiple clients
- **Buffered file streaming** — files are streamed, not loaded entirely into RAM

### Supported HTTP Methods & Status Codes

| Method | Status Codes |
|--------|--------------|
| GET | 200, 400, 403, 404, 405, 500 |
| HEAD | 200, 400, 403, 404, 405, 500 |

### Target Device

| Property | Value |
|----------|-------|
| Device | Samsung Galaxy Y Duos GT-S6102 |
| OS | Android 2.3.6 Gingerbread |
| API Level | 10 |
| CPU | ARMv6 (armeabi) |
| RAM | ~290 MB |

### Build

- Android Gradle Plugin 3.2.1
- Gradle 4.6
- JDK 8
- Compile SDK 28 / Build Tools 28.0.3
- minSdkVersion 10 / targetSdkVersion 10

### Installation

Download the `PocketServer-APK` artifact from the GitHub Actions workflow run, then:

```bash
adb install -r app-debug.apk
```

### Limitations

- Single shared directory (`PocketServer/` on external storage, falling back to internal storage)
- No file upload
- No HTTPS (local network only)
- No user-configurable shared directory in this version

### Security

- Path traversal is blocked via canonical path checks
- Only files under the shared directory are served
- HTML output is escaped
- Server is only reachable on the local Wi-Fi network
