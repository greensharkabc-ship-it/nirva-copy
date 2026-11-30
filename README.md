# Nirva

Nirva is a voice-first Android helper for older adults. The project contains a native Android proof of concept and a browser-based, 17-screen design prototype built around the approved Parchi design system.

## Run the browser experience

The Docker setup serves the existing Nirva prototype in `design/index.html`. It is a static frontend: it does not need an API key, an account, a backend service, or a local `.env` file.

### Requirements

- Docker Engine
- Docker Compose v2 (the `docker compose` command)

### Start

From the repository root:

```bash
docker compose up --build -d
```

Open [http://localhost:4173](http://localhost:4173).

The default port is **4173**. To use a different port, either set `NIRVA_PORT` in your shell or optionally copy `.env.example` to `.env` and edit the value. The service publishes the selected host port and serves the prototype on container port 80.

### Stop

```bash
docker compose down
```

### Check health and logs

```bash
docker compose ps
docker compose logs -f nirva
```

The container has an HTTP health check against its local Nginx endpoint.

## What the browser prototype contains

The design gallery presents 17 screens across setup, help-over-any-app, settings, and offline/error states. It includes the language choices, large-text controls, light/dark theme controls, guide cards, listening and consent sheets, safety/stop states, and the floating Nirva dot. The prototype is usable without credentials; Google Fonts are an optional enhancement and system fallbacks are used if the network is unavailable.

The source is the existing, app-specific `design/index.html` (737 lines), with supporting assets under `design/assets/`. The design tokens and interaction constraints are documented in `DESIGN.md`.

## Native Android proof of concept

The Android project remains intact under `android/`. It is a separate native app and is not what the Docker container runs.

On Windows PowerShell, with Android Studio / Android SDK installed:

```powershell
Set-Location android
.\gradlew.bat assembleDebug
```

The debug APK is written to `android/app/build/outputs/apk/debug/app-debug.apk`. The native spike exercises the floating accessibility overlay, screen-node inspection, pink target loop, and microphone permission path on a real Android device. It is a proof of concept, not yet the complete cloud-planned assistant described in `PRD.md`.

## Configuration and secrets

- No secrets or API keys are needed to start the browser prototype.
- No `.env` file is required.
- `.env.example` documents the sole optional setting, `NIRVA_PORT`.
- Do not commit real credentials or private environment files.

## Validation

A GitHub Actions workflow builds the Docker image, starts the container, and checks that the browser entry point and a bundled design asset are served successfully.

## Project map

- `design/index.html` — browser prototype and all 17 designed screens
- `design/assets/` — Nirva mark, floating-dot, app-icon, and Play Store assets
- `DESIGN.md` — approved Parchi design system
- `PRD.md` — product requirements and technical constraints
- `android/` — native Android proof of concept
- `Dockerfile`, `docker-compose.yml` — local browser-preview deployment
