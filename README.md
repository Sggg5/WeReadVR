# WeRead VR

A PICO Vibe Lab project: an immersive spatial reading room that connects to a user's authorized WeRead account and presents books in a 3D library.

> **Current milestone: repository bootstrap.** This commit establishes the product scope and a reproducible PICO Spatial project-generation workflow. It is not yet a compiled APK; the PICO CLI scaffold and SDK build must be generated and verified in the developer environment before Vibe Lab submission.

## Product direction

- Target: PICO Space Pro / PICO OS 6 (device compatibility must be verified against the current PICO Spatial SDK support matrix).
- Vibe Lab stack: **Android Spatial**.
- Scene: immersive library and reading desk.
- Book presentation: grabbable 3D hardcover book with page-turn interaction.
- Input: hand tracking / gaze where supported, plus dual controllers.
- Content: WeRead official Skill Gateway for permitted metadata and account data; official WeRead web reader for user-authorized reading. No DRM circumvention, paywall bypass, or extraction of protected book content.
- Fallback: user-owned/local EPUB, PDF and TXT files, subject to applicable rights.

## Repository layout (planned)

```text
WeReadVR/
├── README.md
├── docs/
│   ├── ARCHITECTURE.md
│   ├── MILESTONES.md
│   └── VIBELAB_RELEASE.md
├── scripts/
│   └── bootstrap-spatial.ps1
└── .gitignore
```

After bootstrap, the PICO CLI-generated Android Spatial project will add the Gradle wrapper, Android application module, Kotlin sources, Spatial manifest metadata and SDK configuration.

## Prerequisites

1. Windows 10/11 or a supported development host.
2. Git.
3. PICO CLI installed and initialized for the China region.
4. Android Studio / Android SDK as required by the installed PICO Spatial SDK release.

Official references:
- [PICO Vibe Lab publishing guide](https://developer.picoxr.com/zh/document/distribute/upload-to-vibelab/)
- [PICO CLI](https://developer.picoxr.com/document/pico-cli/)
- [PICO Spatial quick start](https://developer.picoxr.com/document/pico-cli/quickstart-spatial/)

## Generate the native Spatial project

From the repository root in PowerShell:

```powershell
Set-ExecutionPolicy -Scope Process Bypass
.\scripts\bootstrap-spatial.ps1
```

The script runs the official PICO CLI project generator with the **stage** template and package name `com.sggg5.wereadvr`. Review the generated files, then build:

```powershell
.\gradlew.bat assembleDebug
```

The expected debug APK is normally under `app\build\outputs\apk\debug\`. Actual output path depends on the generated project configuration.

## Security

- Never commit WeRead API keys, cookies, refresh tokens, signing keys, or personal reading data.
- Use official authorization and the minimum permissions needed.
- Do not place API credentials in the APK or public repository.
- Public repository issues and logs must not contain account secrets.

## Status

See [Architecture](docs/ARCHITECTURE.md), [Milestones](docs/MILESTONES.md), and [Vibe Lab release checklist](docs/VIBELAB_RELEASE.md).
