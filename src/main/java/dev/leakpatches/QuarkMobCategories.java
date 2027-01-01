package dev.leakpatches;

import net.minecraft.world.entity.MobCategory;

/**
 * Dedicated non-persistent MobCategory instances for Quark's three mobs that previously
 * registered as CREATURE while spawning from the MONSTER pool (bypassing the MONSTER cap
 * and colliding with Respawning Animals).
 */
public final class QuarkMobCategories {
    public static final MobCategory TORETOISE =
            MobCategory.create("QUARK_TORETOISE", "quark_toretoise", 4, true, false, 128);
    public static final MobCategory STONELING =
            MobCategory.create("QUARK_STONELING", "quark_stoneling", 3, true, false, 128);
    public static final MobCategory FOXHOUND =
            MobCategory.create("QUARK_FOXHUND", "quark_foxhound", 4, true, false, 128);

    private QuarkMobCategories() {}
}
