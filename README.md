# MarketSim

This project uses [Gradle](https://gradle.org/) and a multi-module layout.

## Modules

- `simulation` (Kotlin/JVM)
- `ui:composeApp` (Kotlin Multiplatform Compose app)

## Common Tasks

Use the Gradle wrapper from the project root:

- `./gradlew :simulation:test`
- `./gradlew :simulation:build`
- `./gradlew :ui:composeApp:run`
- `./gradlew :ui:composeApp:wasmJsBrowserDevelopmentRun`
- `./gradlew build`
- `./gradlew clean`

This project uses a central version catalog at `gradle/libs.versions.toml` and enables build/configuration cache in `gradle.properties`.
