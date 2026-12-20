package dev.leakpatches.mixin;

import com.mojang.datafixers.util.Pair;
import java.util.function.Consumer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Galosphere registers pink_salt_caves with depth [0.2, 1.1] and continentalness [-1.0, 1.0],
 * causing it to invade deep underground layers and oceans/coasts when underground biome banding
 * is disabled (e.g. for Alex's Caves compatibility). Restrict it to standard shallow cave depth
 * [0.2, 0.9] and inland continentalness [0.4, 1.0].
 */
@Pseudo
@Mixin(targets = "net.orcinus.galosphere.util.BiomeReagentHandler", remap = false)
public abstract class GalosphereBiomeReagentHandlerMixin {
    @Unique
    private static final ResourceLocation leakpatches$PINK_SALT_CAVES_ID = new ResourceLocation("galosphere", "pink_salt_caves");

    @ModifyVariable(method = "init", at = @At("HEAD"), argsOnly = true, remap = false)
    private static Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> leakpatches$normalizePinkSaltCaves(
            Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> consumer) {
        return pair -> {
            ResourceKey<Biome> key = pair.getSecond();
            Climate.ParameterPoint point = pair.getFirst();
            if (key != null && point != null && leakpatches$PINK_SALT_CAVES_ID.equals(key.location())) {
                Climate.ParameterPoint normalized = new Climate.ParameterPoint(
                        point.temperature(),
                        point.humidity(),
                        Climate.Parameter.span(0.4f, 1.0f),
                        point.erosion(),
                        Climate.Parameter.span(0.2f, 0.9f),
                        point.weirdness(),
                        point.offset()
                );
                consumer.accept(Pair.of(normalized, key));
                return;
            }
            consumer.accept(pair);
        };
    }
}
