plugins {
    // Auto-downloads the JDK version declared by `kotlin.jvmToolchain(17)`
    // so you don't need to install JDK 17 by hand.
    id("org.gradle.toolchains.foojay-resolver-convention") version "0.8.0"
}

rootProject.name = "pokemon-progress-bar"
