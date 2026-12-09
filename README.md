# QC Home Shield — Android & Android TV App

Universal Kotlin + Jetpack Compose companion app for **QC Home Hub (`v0.9.97+`)**. Runs on Android Phones, Tablets, and Android TVs from a single APK (`qc-home-shield-android.apk`).

## Features
- **Auto-Discovery + Live Push (SSE):** Finds your Hub via UDP `47911` and receives instant updates via `/api/events/stream`.
- **Overview & Parent Controls:** Household health, online PCs, blocked threats, Homework Mode (2h), Resume Social, Scan All PCs, and 1-tap Site Access Request approvals.
- **Home Network Blocks:** Browse your 5 canonical device groups (`Windows PCs`, `Routers & Network Gear`, `Phones & Tablets`, `TVs & Media`, `Cameras & Smart Home`).
- **Two-Way Wi-Fi / LAN Speed Test:** Tests both download and upload speeds directly against your Hub.
- **Android TV Mode:** Automatically switches to a D-pad-friendly TV layout when launched on Android TV.

## Building the APK via GitHub Actions
Push this repository to GitHub (`main` branch + tag `v0.9.1`):
- GitHub Actions runs `.github/workflows/build-android.yml` on `ubuntu-latest`.
- Download `qc-home-shield-android.apk` from **GitHub Releases** (or workflow artifacts).
