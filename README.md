# Orble

A 3D orb-collecting game for Android with advanced graphics.

## Features

- **OpenGL ES 3.0** rendering with PBR (Physically Based Rendering) materials
- **Bloom post-processing** with multi-pass Gaussian blur
- **Procedural space skybox** with stars and nebula
- **Particle effects** for orb collection and explosions
- **Trail rendering** behind the player
- **HDR tonemapping** (ACES) with vignette and chromatic aberration
- **Dynamic lighting** with 3-point light setup
- **Fresnel rim lighting** on all objects

## Gameplay

- Swipe/touch to move your orb around the arena
- Collect glowing orbs for points (Cyan=10, Orange=25, Purple=50, Gold=100)
- Avoid red obstacle cubes
- Build combos by collecting orbs quickly
- Difficulty increases over time

## Tech Stack

- **Language:** Kotlin
- **Graphics:** OpenGL ES 3.0
- **Min SDK:** 24 (Android 7.0)
- **Target SDK:** 34 (Android 14)

## Building

Open in Android Studio and build, or use Gradle:

```bash
./gradlew assembleDebug
```

## License

GPLv3 - See [LICENSE](LICENSE) for details.
