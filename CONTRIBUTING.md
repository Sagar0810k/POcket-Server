# Contributing to PocketServer

Thank you for considering contributing to PocketServer! This project targets legacy Android devices (Android 2.3.6 / API 10), so please keep the following guidelines in mind.

## Before You Start

- **Target API level:** minSdkVersion 10, targetSdkVersion 10
- **Language:** Java 7 source/target compatibility only — no Kotlin, no lambdas, no try-with-resources, no diamond operator
- **No AndroidX / AppCompat / Material Components** — use the original Android framework APIs
- **No external libraries** where possible — use `java.net`, `java.io`, and the Android SDK only
- **Build toolchain:** Android Gradle Plugin 3.2.1, Gradle 4.6, JDK 8

## How to Contribute

1. Fork the repository and create a feature branch from `main`.
2. Make your changes.
3. Ensure the project builds via GitHub Actions (push your branch and check the Actions tab).
4. Open a pull request against `main`.

## Coding Standards

- Use traditional Android `Activity` and XML layouts.
- Keep classes focused on a single responsibility:
  - `MainActivity` — UI
  - `HttpServer` — server lifecycle and listening socket
  - `ClientHandler` — HTTP request processing
  - `FileManager` — safe file access
  - `NetworkUtils` — IP and Wi-Fi information
- Never perform network operations on the main UI thread.
- Always canonicalize file paths and verify they remain inside the shared root (directory traversal protection).
- Close sockets and streams in `finally` blocks.
- Avoid modern Java language features (Java 7 only).

## Reporting Issues

When reporting a bug, please include:
- The device model and Android version
- Steps to reproduce
- Expected vs. actual behavior
- Any relevant logcat output

## License

By contributing, you agree that your contributions will be licensed under the MIT License.
