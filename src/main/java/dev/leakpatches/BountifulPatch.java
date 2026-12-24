package dev.leakpatches;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.tags.TagKey;

/**
 * Replaces Bountiful's O(all tags) {@code streamTagsAndEntries().filter(...)} lookup in
 * {@code ExtMiscKt.getRegistryTags} with a direct O(1) {@code Registry.getTag(TagKey)} lookup.
 */
public final class BountifulPatch {
    private BountifulPatch() {}

    public static <T> List<T> getRegistryTagsFast(RegistryAccess reg, TagKey<T> tagKey) {
        if (reg == null || tagKey == null) {
            return List.of();
        }
        Optional<Registry<T>> optReg = reg.registry(tagKey.registry());
        if (optReg.isEmpty()) {
            return List.of();
        }
        Optional<HolderSet.Named<T>> optTag = optReg.get().getTag(tagKey);
        if (optTag.isEmpty()) {
            return List.of();
        }
        HolderSet.Named<T> named = optTag.get();
        List<T> result = new ArrayList<>(named.size());
        for (Holder<T> holder : named) {
            result.add(holder.value());
        }
        return result;
    }
}
