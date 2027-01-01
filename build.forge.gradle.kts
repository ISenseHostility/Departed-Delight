import dev.kikugie.stonecutter.controller.task.StonecutterTaskMutexService

plugins {
    id("net.neoforged.moddev.legacyforge") version "2.0.152"
}

version = "${sc.properties["mod.version"]}+${project.name}"
base.archivesName = sc.properties["mod.id"]

val requiredJava = JavaVersion.VERSION_17

repositories {
    exclusiveContent {
        forRepository { maven("https://api.modrinth.com/maven") { name = "Modrinth" } }
        filter { includeGroup("maven.modrinth") }
    }
}

// Compiled against NeoForge 47.1, which shares its API and package names with Forge 47,
// so this one jar runs on both Forge and NeoForge for 1.20.1.
legacyForge {
    enable { neoForgeVersion = sc.properties["deps.forge"] }

    mods {
        register("departeddelight") { sourceSet(sourceSets.main.get()) }
    }

    runs {
        register("client") { client(); gameDirectory = file("run") }
        register("server") { server(); gameDirectory = file("run"); programArgument("--nogui") }
    }
}

mixin {
    add(sourceSets.main.get(), "departeddelight.refmap.json")
    config("departeddelight.mixins.json")
}

dependencies {
    annotationProcessor("org.spongepowered:mixin:0.8.5:processor")
    // Everything from Farmer's Delight is read through tags and recipes, so it is only needed at runtime.
    "modRuntimeOnly"("maven.modrinth:${sc.properties["deps.farmersdelight"]}")
}

// Recipes, advancements and loot tables changed format between Minecraft versions.
sourceSets.main {
    resources.srcDir(rootProject.file("src/data/${if (sc.current.parsed >= "26.1") "26" else sc.current.version}"))
}

java {
    targetCompatibility = requiredJava
    sourceCompatibility = requiredJava
    toolchain { languageVersion = JavaLanguageVersion.of(requiredJava.majorVersion) }
}

tasks {
    processResources {
        val props = mapOf(
            "id" to sc.properties["mod.id"], "name" to sc.properties["mod.name"],
            "version" to sc.properties["mod.version"], "description" to sc.properties["mod.description"],
            "author" to sc.properties["mod.author"], "license" to sc.properties["mod.license"],
            "repo" to sc.properties["mod.repo"], "homepage" to sc.properties["mod.homepage"],
            "minecraft" to sc.properties["mod.mc_compat"], "java" to requiredJava.majorVersion,
            "refmap" to "\n  \"refmap\": \"departeddelight.refmap.json\",",
            "renderstate" to if (sc.current.parsed >= "1.21.9") ", \"client.EquipmentLayerRendererMixin\", \"client.LivingEntityRenderStateMixin\", \"client.WolfCollarLayerMixin\"" else "",
        )
        inputs.properties(props)
        if (sc.current.parsed < "1.21") {
            // Minecraft 1.21 made these folder names singular.
            eachFile {
                path = path.replace("/tags/item/", "/tags/items/").replace("/tags/block/", "/tags/blocks/")
                    .replace("/tags/entity_type/", "/tags/entity_types/")
            }
            includeEmptyDirs = false
        }
        filesMatching(listOf("META-INF/mods.toml", "*.mixins.json")) { expand(props) }
        exclude("fabric.mod.json", "META-INF/neoforge.mods.toml")
    }

    named("createMinecraftArtifacts") {
        dependsOn("stonecutterGenerate")
        usesService(StonecutterTaskMutexService.create(gradle, name))
    }

    withType<JavaCompile>().configureEach { options.encoding = "UTF-8" }
    withType<Jar>().configureEach {
        from(rootProject.file("LICENSE")) { rename { "LICENSE_departeddelight" } }
        manifest.attributes("MixinConfigs" to "departeddelight.mixins.json")
    }
}
