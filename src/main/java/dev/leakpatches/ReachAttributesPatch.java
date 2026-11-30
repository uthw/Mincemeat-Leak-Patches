package dev.leakpatches;

import java.util.ArrayList;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraftforge.common.ForgeMod;

/**
 * In singleplayer, attribute packets are not serialized, so Reach Entity Attributes' modifier (a lambda over the
 * ServerPlayer) ends up shared with the LocalPlayer. Any mod that leaks the old LocalPlayer then leaks the whole server.
 * Detach it from LocalPlayers that were replaced; the ServerPlayer's own attributes are separate and not touched.
 */
final class ReachAttributesPatch {
    private static final Reflect.Patch PATCH = new Reflect.Patch("reach_entity_attributes", "Reach Entity Attributes modifiers");
    private static final String MODIFIER = "com.jamieswhiteshirt.reachentityattributes.DynamicEntityAttributeModifier";

    private ReachAttributesPatch() {}

    static void playerDiscarded(LocalPlayer player) {
        PATCH.run(() -> {
            detach(player, ForgeMod.ENTITY_REACH.get());
            detach(player, ForgeMod.BLOCK_REACH.get());
        });
    }

    private static void detach(LocalPlayer player, Attribute attribute) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) return;
        for (AttributeModifier modifier : new ArrayList<>(instance.getModifiers())) {
            if (modifier.getClass().getName().equals(MODIFIER)) instance.removeModifier(modifier);
        }
    }
}
