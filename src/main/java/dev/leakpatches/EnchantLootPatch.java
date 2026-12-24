package dev.leakpatches;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import net.minecraft.world.item.enchantment.Enchantment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Ensures third-party loot enchantment pickers (Alex's Caves {@code EnchantRandomlyFunctionMixin}
 * and Fallen Gems &amp; Affixes {@code UniversalBossLootModifier}) respect Apotheosis'
 * {@code enchantments.cfg} {@code Lootable} setting.
 */
public final class EnchantLootPatch {
    private static final Logger LOGGER = LoggerFactory.getLogger("leakpatches");
    private static volatile boolean initialized;
    private static volatile Method apothIsLootable;

    private EnchantLootPatch() {}

    private static void init() {
        if (initialized) return;
        initialized = true;
        try {
            Class<?> enchHooks = Class.forName("dev.shadowsoffire.apotheosis.ench.asm.EnchHooks");
            apothIsLootable = enchHooks.getMethod("isLootable", Enchantment.class);
        } catch (Throwable t) {
            LOGGER.warn("Could not resolve Apotheosis EnchHooks.isLootable", t);
        }
    }

    public static boolean isLootable(Enchantment ench) {
        if (ench == null) return false;
        init();
        Method method = apothIsLootable;
        if (method != null) {
            try {
                return Boolean.TRUE.equals(method.invoke(null, ench));
            } catch (Throwable ignored) {
                // Fall back to vanilla check
            }
        }
        return ench.isDiscoverable();
    }

    public static Collection<Enchantment> filterLootable(Collection<Enchantment> values) {
        if (values == null || values.isEmpty()) return values;
        ArrayList<Enchantment> filtered = new ArrayList<>(values.size());
        for (Enchantment ench : values) {
            if (isLootable(ench)) {
                filtered.add(ench);
            }
        }
        return filtered;
    }
}
