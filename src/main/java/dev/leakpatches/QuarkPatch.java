package dev.leakpatches;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;

/**
 * Helper for avoiding Quark's eager {@code LinkedHashMultimap} allocations inside
 * {@code ItemStack.capturedAttributes} for empty equipment slots.
 */
public final class QuarkPatch {
    private QuarkPatch() {}

    /**
     * Quark's {@code AttributeTooltips.getModifiers} only mutates the captured multimap for
     * {@link EquipmentSlot#MAINHAND} when the stack has a damage bonus (e.g. Sharpness) or Knockback.
     * For every other empty slot, skipping insertion avoids allocating a {@code LinkedHashMultimap}
     * (and {@code AttributeTooltips.getModifiers} returns {@code ImmutableMultimap.of()} when absent).
     */
    public static boolean needsMutableEmptyMainhand(ItemStack stack, EquipmentSlot slot) {
        if (slot != EquipmentSlot.MAINHAND || stack == null || !stack.isEnchanted()) {
            return false;
        }
        return EnchantmentHelper.getDamageBonus(stack, MobType.UNDEFINED) > 0.0f
                || EnchantmentHelper.getItemEnchantmentLevel(Enchantments.KNOCKBACK, stack) > 0;
    }
}
