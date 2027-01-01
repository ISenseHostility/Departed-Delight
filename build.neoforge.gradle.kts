import dev.kikugie.stonecutter.controller.task.StonecutterTaskMutexService

plugins {
    id("net.neoforged.moddev") version "2.0.152"
}

version = "${sc.properties["mod.version"]}+${project.name}"
base.archivesName = sc.properties["mod.id"]

val requiredJava = if (sc.current.parsed >= "26.1") JavaVersion.VERSION_25 else JavaVersion.VERSION_21
val farmersDelight: String? = sc.properties.getOrNull("deps.farmersdelight")

repositories {
    exclusiveContent {
        forRepository { maven("https://api.modrinth.com/maven") { name = "Modrinth" } }
        filter { includeGroup("maven.modrinth") }
    }
}

dependencies {
    // Everything from Farmer's Delight is read through tags and recipes, so it is only needed at runtime.
    farmersDelight?.let { runtimeOnly("maven.modrinth:$it") }
}

neoForge {
    version = sc.properties["deps.neoforge"]

    mods {
        register("departeddelight") { sourceSet(sourceSets.main.get()) }
    }

    runs {
        register("client") { client(); gameDirectory = file("run") }
        register("server") { server(); gameDirectory = file("run"); programArgument("--nogui") }
    }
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
            "refmap" to "",
            "renderstate" to if (sc.current.parsed >= "1.21.9") ", \"client.EquipmentLayerRendererMixin\", \"client.LivingEntityRenderStateMixin\", \"client.WolfCollarLayerMixin\"" else "",
            "fdtype" to if (farmersDelight != null) "required" else "optional",
        )
        inputs.properties(props)
        filesMatching(listOf("META-INF/neoforge.mods.toml", "*.mixins.json")) { expand(props) }
        exclude("fabric.mod.json", "META-INF/mods.toml", "pack.mcmeta")
    }

    named("createMinecraftArtifacts") {
        dependsOn("stonecutterGenerate")
        usesService(StonecutterTaskMutexService.create(gradle, name))
    }

    withType<JavaCompile>().configureEach { options.encoding = "UTF-8" }
    withType<Jar>().configureEach { from(rootProject.file("LICENSE")) { rename { "LICENSE_departeddelight" } } }
}
