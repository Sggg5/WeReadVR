# WeRead VR

An Android Spatial reading-room prototype for PICO Vibe Lab.

**Project:** WeRead VR · **Package:** `com.sggg5.wereadvr` · **Version:** 0.1.0

## Current implementation

- Native Android Gradle project using PICO Spatial SDK (BOM 6.3.4).
- PICO Spatial launch activity and application bootstrap.
- Planar library window and immersive Stage reading-room scene.
- First interactive bookshelf prototype with selectable sample books.
- Internet permission reserved for future authorized WeRead account integration.

The current book list is local demonstration data. WeRead account authorization, cloud shelf synchronization, official reader integration, 3D book assets, hand/controller grabbing and page-turn animation are not yet implemented.

## Requirements

- JDK 17
- Android SDK Platform 35
- PICO Spatial SDK Maven access
- PICO CLI (for project-specific development plugin configuration)

## Build

Windows:

```powershell
.\gradlew.bat assembleDebug
```

macOS / Linux:

```bash
chmod +x ./gradlew
./gradlew assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`.

## PICO CLI

PICO CLI project configuration installs the Spatial development plugin and agent guidance; it does not generate application source code. After completing PICO CLI user-level setup, run:

```powershell
.\scripts\configure-pico-cli.ps1
```

Official PICO CLI workflow and commands:
- [PICO CLI command reference](https://developer.picoxr.com/zh/document/pico-cli/command-reference/)
- [Create the first PICO Spatial SDK app](https://developer.picoxr.com/document/pico-cli/quickstart-spatial/)

## Next milestones

1. Verify Gradle build and launch on PICO Emulator / supported hardware.
2. Replace sample tiles with 3D book models and spatial grab interactions.
3. Integrate WeRead only through official, authorized interfaces and preserve its access controls.
4. Add local EPUB/PDF/TXT reading.
5. Prepare Vibe Lab media and submission metadata after device validation.

See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md), [docs/MILESTONES.md](docs/MILESTONES.md), and [docs/VIBELAB_RELEASE.md](docs/VIBELAB_RELEASE.md).
