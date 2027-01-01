plugins {
    id("dev.kikugie.loom-back-compat")
}

version = "${sc.properties["mod.version"]}+${project.name}"
base.archivesName = sc.properties["mod.id"]

val requiredJava: JavaVersion = when {
    sc.current.parsed >= "26.1" -> JavaVersion.VERSION_25
    sc.current.parsed >= "1.20.5" -> JavaVersion.VERSION_21
    else -> JavaVersion.VERSION_17
}

repositories {
    exclusiveContent {
        forRepository { maven("https://api.modrinth.com/maven") { name = "Modrinth" } }
        filter { includeGroup("maven.modrinth") }
    }
}

dependencies {
    minecraft("com.mojang:minecraft:${sc.current.version}")
    loomx.applyMojangMappings()

    modImplementation("net.fabricmc:fabric-loader:${sc.properties["deps.fabric_loader"]}")
    modImplementation("net.fabricmc.fabric-api:fabric-api:${sc.properties["deps.fabric_api"]}")
    // Everything from Farmer's Delight is read through tags and recipes, so it is only needed at runtime.
    modLocalRuntime("maven.modrinth:${sc.properties["deps.farmersdelight"]}")
}

loom {
    runConfigs.all {
        runDirectory = layout.projectDirectory.dir("run")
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
        filesMatching(listOf("fabric.mod.json", "*.mixins.json")) { expand(props) }
        exclude("META-INF/*.toml", "pack.mcmeta")
    }

    withType<JavaCompile>().configureEach { options.encoding = "UTF-8" }
    withType<Jar>().configureEach { from(rootProject.file("LICENSE")) { rename { "LICENSE_departeddelight" } } }
}
