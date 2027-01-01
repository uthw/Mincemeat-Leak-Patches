package dev.leakpatches;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;

/**
 * Runtime hooks used by the Respawning Animals compatibility mixins.
 */
public final class RespawningAnimalsCompat {
    private static final ThreadLocal<Integer> MODDED_CHUNK_GEN_DEPTH = ThreadLocal.withInitial(() -> 0);

    private RespawningAnimalsCompat() {}

    public static void enterModdedChunkGen() {
        MODDED_CHUNK_GEN_DEPTH.set(MODDED_CHUNK_GEN_DEPTH.get() + 1);
    }

    public static void exitModdedChunkGen() {
        int next = MODDED_CHUNK_GEN_DEPTH.get() - 1;
        if (next <= 0) {
            MODDED_CHUNK_GEN_DEPTH.remove();
        } else {
            MODDED_CHUNK_GEN_DEPTH.set(next);
        }
    }

    public static boolean isInModdedChunkGen() {
        return MODDED_CHUNK_GEN_DEPTH.get() > 0;
    }

    /**
     * Guards AnimalSpawningHandler.onEntitySpawn so Respawning Animals only intercepts
     * vanilla-style CREATURE CHUNK_GENERATION spawns, leaving custom categories
     * (e.g. alexscaves:cave_creature) and wrapped modded chunk-gen spawners alone.
     */
    public static boolean shouldInterceptChunkGen(Entity entity, MobSpawnType spawnType) {
        if (spawnType != MobSpawnType.CHUNK_GENERATION) {
            return false;
        }
        if (MODDED_CHUNK_GEN_DEPTH.get() > 0) {
            return false;
        }
        return entity instanceof Mob mob && mob.getType().getCategory() == MobCategory.CREATURE;
    }

    /**
     * Prevents AnimalSpawningHandler.applyCorrectMobCategory from mutating MONSTER
     * or custom Forge MobCategory values (like alexscaves:cave_creature or quark_*)
     * into MobCategory.CREATURE.
     */
    public static boolean shouldRecategorize(EntityType<?> type) {
        if (MODDED_CHUNK_GEN_DEPTH.get() > 0) {
            return false;
        }
        MobCategory category = type.getCategory();
        if (category == MobCategory.CREATURE || category == MobCategory.MONSTER) {
            return false;
        }
        return category.ordinal() <= MobCategory.MISC.ordinal();
    }
}
