plugins {
    id("org.jetbrains.kotlin.multiplatform") apply false
    id("org.jetbrains.compose") apply false
    id("org.jetbrains.kotlin.plugin.compose") apply false
    id("org.jetbrains.compose.hot-reload") apply false
}

// The root build includes `:ui:composeApp` directly, so this aggregator module does not
// need to declare plugins. Keep this file for future `:ui`-level configuration if needed.
