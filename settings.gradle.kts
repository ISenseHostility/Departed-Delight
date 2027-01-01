pluginManagement {
    repositories {
        maven("https://maven.fabricmc.net/") { name = "FabricMC" }
        maven("https://maven.neoforged.net/releases/") { name = "NeoForged" }
        maven("https://maven.kikugie.dev/releases") { name = "KikuGie Releases" }
        mavenCentral()
        gradlePluginPortal()
    }
}

plugins {
    id("dev.kikugie.stonecutter") version "0.10.2"
    // Applies the right Loom variant for obfuscated (1.x) and unobfuscated (26.x) Minecraft
    id("dev.kikugie.loom-back-compat") version "0.4.3"
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

stonecutter {
    create(rootProject) {
        fun match(project: String, version: String, vararg loaders: String) {
            for (loader in loaders) version("$project-$loader", version).buildscript("build.$loader.gradle.kts")
        }

        // Long-term support lines. See the LTS table in README.md.
        match("1.20.1", "1.20.1", "forge", "fabric")
        match("1.21.1", "1.21.1", "neoforge", "fabric")
        match("26.1", "26.1.2", "fabric", "neoforge")
        match("26.3", "26.3", "fabric", "neoforge")
        match("26.4", "26.4.1", "fabric", "neoforge")
        vcsVersion = "1.21.1-neoforge"
    }
}

rootProject.name = "departed-delight"
