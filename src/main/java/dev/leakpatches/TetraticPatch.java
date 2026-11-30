package dev.leakpatches;

import com.google.common.collect.MapMaker;
import java.lang.reflect.Field;
import java.util.Map;
import net.minecraft.world.entity.player.Player;

/**
 * Tetratic Combat Expanded mixes a static {@code HashMap<Player, ItemStack>} into Player and never removes entries.
 * It is also used from both the client and server threads, and Entity.equals compares entity ids, so the two sides
 * share keys. A concurrent, identity-keyed weak map fixes all three. Installed during setup, before any Player ticks.
 */
final class TetraticPatch {
    private static final Reflect.Patch PATCH = new Reflect.Patch("tetratic_combat_expanded", "Tetratic player map");

    private TetraticPatch() {}

    static void install() {
        PATCH.run(() -> {
            Field f = Reflect.field(Player.class, "playerItemStackMap");
            Map<Object, Object> replacement = new MapMaker().weakKeys().makeMap();
            UnsafeAccess.setStaticFinal(f, replacement);
            LeakPatches.LOGGER.info("Tetratic Combat Expanded: player map is now weak");
        });
    }
}
