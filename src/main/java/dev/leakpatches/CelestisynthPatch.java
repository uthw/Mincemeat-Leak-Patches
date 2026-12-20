package dev.leakpatches;

import java.util.Map;
import net.minecraft.client.player.AbstractClientPlayer;

/**
 * Clears Celestisynth's static client player animation maps when a player leaves a level or a
 * client level unloads, preventing retained player/level references.
 */
final class CelestisynthPatch {
    private static final Reflect.Patch PATCH = new Reflect.Patch("celestisynth", "Celestisynth player animations");
    private static final String ANIMATOR_CLASS = "org.thecelestialworkshop.celestisynth.api.animation.player.CSAnimator";
    private static final String[] MAP_FIELDS = {"animationData", "otherAnimationData", "mirroredAnimationData"};

    private CelestisynthPatch() {}

    static void playerLeftLevel(AbstractClientPlayer player) {
        PATCH.run(() -> {
            for (String field : MAP_FIELDS) {
                Map<?, ?> map = (Map<?, ?>) Reflect.getStatic(ANIMATOR_CLASS, field);
                if (map != null) map.remove(player);
            }
        });
    }

    static void levelUnloaded() {
        PATCH.run(() -> {
            Map<?, ?> primary = (Map<?, ?>) Reflect.getStatic(ANIMATOR_CLASS, MAP_FIELDS[0]);
            if (primary == null || primary.isEmpty()) return;
            for (String field : MAP_FIELDS) {
                Map<?, ?> map = (Map<?, ?>) Reflect.getStatic(ANIMATOR_CLASS, field);
                if (map != null) map.clear();
            }
        });
    }
}
