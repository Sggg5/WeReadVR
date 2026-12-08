# WeRead VR Architecture

## Product boundary

WeRead VR is a spatial reading client, not a replacement for WeRead's licensing, account, or payment systems. All cloud content must remain within the user's authorization and the provider's permitted interfaces.

## High-level modules

```text
PICO Spatial app (Kotlin)
├── LibraryStage
│   ├── Library environment
│   ├── Shelf / book selection
│   └── Reading desk
├── BookInteraction
│   ├── Grab / place
│   ├── Open / close
│   └── Page-turn interaction
├── ReaderSurface
│   ├── Authorized WeRead web reader entry
│   └── Local document reader (EPUB / PDF / TXT)
├── WeReadData
│   ├── Official Skill Gateway client
│   ├── Shelf / metadata / chapter catalogue
│   └── Reading progress and notes (only supported operations)
└── LocalStore
    ├── Preferences
    ├── Cache metadata
    └── Local reading position
```

## Data flow

1. Authenticate through the official WeRead authorization flow.
2. Request only supported metadata and account data from the official Skill Gateway.
3. Open the official WeRead reader for cloud reading; do not scrape protected content or bypass DRM, payment, or access controls.
4. Persist app-owned preferences and local reading position in local storage.
5. Synchronize cloud progress only through an officially supported and authorized API.

## Input abstraction

Create a platform-neutral interaction interface before wiring SDK-specific events:

- `BookSelectionInput`: gaze + hand pinch, or controller ray + trigger.
- `BookGrabInput`: hand grab, or controller grip.
- `PageTurnInput`: pinch-and-drag page corner, or controller trigger / thumbstick.
- `MenuInput`: hand UI gesture, or controller button.

Do not assume hand tracking and controllers are active simultaneously. Handle runtime input-source changes and gracefully fall back to controller input.

## 3D book implementation

Separate the visual book mesh from page content:

- Cover, spine, page block and page meshes are visual assets.
- Page text is a separate rendering surface with readable typography.
- Page-turn animation changes mesh deformation and page state; it must not duplicate or extract protected WeRead content.
- Start with a local sample document for interaction validation.

## Build and compatibility

The PICO CLI-generated Spatial SDK project is the source of truth for Gradle plugins, SDK dependencies, manifest metadata and launch configuration. Do not hand-invent SDK artifact coordinates. Re-run the official generator or compare with the current official sample when SDK versions change.

Target device compatibility, supported input capabilities and OS requirements must be checked against the exact Space Pro device firmware and the current PICO SDK release before promising a release build.
