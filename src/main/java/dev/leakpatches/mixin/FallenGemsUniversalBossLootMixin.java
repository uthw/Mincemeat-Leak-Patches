package dev.leakpatches.mixin;

import dev.leakpatches.EnchantLootPatch;
import java.util.Collection;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraftforge.registries.IForgeRegistry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "net.kayn.fallen_gems_affixes.init.loot.UniversalBossLootModifier", remap = false)
public abstract class FallenGemsUniversalBossLootMixin {
    @Redirect(
            method = "rollEnchantedBook",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraftforge/registries/IForgeRegistry;getValues()Ljava/util/Collection;"),
            remap = false)
    private static Collection<Enchantment> leakpatches$filterLootableEnchants(IForgeRegistry<Enchantment> registry) {
        return EnchantLootPatch.filterLootable(registry.getValues());
    }
}
