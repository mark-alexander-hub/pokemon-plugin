import org.jetbrains.intellij.platform.gradle.TestFrameworkType

plugins {
    id("java")
    id("org.jetbrains.kotlin.jvm") version "2.0.21"
    id("org.jetbrains.intellij.platform") version "2.1.0"
}

group = "com.markisidore.pokemonbar"
version = "1.0.0"

repositories {
    mavenCentral()
    intellijPlatform {
        defaultRepositories()
    }
}

dependencies {
    intellijPlatform {
        // Target IDE. Use the IC (Community) distribution so the plugin works in
        // IDEA Community, PhpStorm, WebStorm, PyCharm, etc. A plugin built against
        // IC is compatible with every JetBrains IDE.
        intellijIdeaCommunity("2024.3")

        // Required to build UI-related plugins (progress bar, Swing, etc.)
        bundledPlugin("com.intellij.java")

        instrumentationTools()
        testFramework(TestFrameworkType.Platform)
    }
}

kotlin {
    jvmToolchain(17)
}

intellijPlatform {
    pluginConfiguration {
        ideaVersion {
            // Minimum compatible build. 243 = 2024.3
            sinceBuild = "243"
            // Open-ended upper bound. Remove this line if you want to be strict.
            untilBuild = provider { null }
        }
    }

    // For local testing - uncomment and add your token when publishing
    // publishing {
    //     token = providers.environmentVariable("PUBLISH_TOKEN")
    // }
}

tasks {
    // Runs the plugin in a sandbox IDE for testing
    runIde {
        // You can override the target IDE for runIde, e.g. to test in PhpStorm:
        // systemProperty("idea.platform.prefix", "PhpStorm")
    }
}
