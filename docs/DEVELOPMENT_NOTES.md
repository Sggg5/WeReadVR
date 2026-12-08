# Development Notes

## Initial decisions

- App title: WeRead VR
- Android application ID: com.sggg5.wereadvr
- Spatial container template: Stage (immersive library scene)
- Main target: PICO Space Pro, pending exact SDK / firmware compatibility confirmation
- Input: controller + hand tracking, routed through a shared input abstraction
- WeRead: official Skill Gateway for supported data; official reader for authorized cloud reading

## Important implementation constraint

The PICO Spatial SDK project generator is required to supply the current SDK-specific Gradle catalog, plugins, manifest metadata and generated scaffolding. Use `scripts/bootstrap-spatial.ps1` from a clean clone. This repository bootstrap does not claim that a Vibe Lab-ready APK has already been built.
