plugins {
    id("dev.kikugie.stonecutter")
}

stonecutter active "1.21.1-neoforge"

stonecutter parameters {
    val (version, loader) = current.project.split('-', limit = 2)

    properties { tags(version, loader) }
    constants { match(loader, "fabric", "neoforge", "forge") }

    // Classes that Minecraft renamed or moved without changing how they are used.
    val moved = mapOf(
        "ResourceLocation" to "Identifier",
        "key.location()" to "key.identifier()",
        "world.entity.npc.Villager" to "world.entity.npc.villager.Villager",
        "world.entity.npc.AbstractVillager" to "world.entity.npc.villager.AbstractVillager",
        "world.entity.animal.horse.AbstractHorse" to "world.entity.animal.equine.AbstractHorse",
        "world.entity.animal.ShoulderRidingEntity" to "world.entity.animal.parrot.ShoulderRidingEntity",
        "world.entity.monster.ZombieVillager" to "world.entity.monster.zombie.ZombieVillager",
        "world.level.GameRules" to "world.level.gamerules.GameRules",
        "world.item.UseAnim;" to "world.item.ItemUseAnimation;",
        "UseAnim.DRINK" to "ItemUseAnimation.DRINK",
    )
    replacements {
        moved.forEach { (old, new) ->
            string(current.parsed >= "1.21.11") { replace(old, new) }
        }
    }
}
