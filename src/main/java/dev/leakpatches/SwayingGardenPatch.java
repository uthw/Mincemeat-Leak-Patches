package dev.leakpatches;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Caches {@code swaying_garden}'s {@code IrisAttach.getBlocks(List)} results and provides an
 * O(1) registry lookup fast-path for literal block IDs (avoiding compiling regexes and scanning
 * every registered block across 685 mods on every shader reload).
 */
public final class SwayingGardenPatch {
    private static final Map<List<String>, List<BlockState>> CACHE = new ConcurrentHashMap<>();
    private static final ThreadLocal<Boolean> IN_FALLBACK = ThreadLocal.withInitial(() -> Boolean.FALSE);
    private static volatile int cachedBlockCount = -1;

    private SwayingGardenPatch() {}

    public static List<BlockState> getCached(List<? extends String> strings) {
        if (strings == null || strings.isEmpty()) {
            return List.of();
        }
        if (Boolean.TRUE.equals(IN_FALLBACK.get())) {
            return null;
        }
        ensureFresh();
        List<String> key = copyKey(strings);
        List<BlockState> cached = CACHE.get(key);
        if (cached != null) {
            return cached;
        }
        // Fast-path when every entry is a plain literal block ID (no regex / % / ! / ~ / #).
        List<BlockState> fast = tryResolveLiterals(key);
        if (fast != null) {
            List<BlockState> immutable = Collections.unmodifiableList(fast);
            CACHE.put(key, immutable);
            return immutable;
        }
        return null;
    }

    public static void enterFallback() {
        IN_FALLBACK.set(Boolean.TRUE);
    }

    public static void exitAndCache(List<? extends String> strings, List<BlockState> result) {
        IN_FALLBACK.set(Boolean.FALSE);
        if (strings == null || result == null) {
            return;
        }
        ensureFresh();
        List<String> key = copyKey(strings);
        CACHE.putIfAbsent(key, Collections.unmodifiableList(new ArrayList<>(result)));
    }

    private static void ensureFresh() {
        int size = BuiltInRegistries.BLOCK.size();
        if (size != cachedBlockCount) {
            CACHE.clear();
            cachedBlockCount = size;
        }
    }

    private static List<String> copyKey(List<? extends String> strings) {
        List<String> copy = new ArrayList<>(strings.size());
        for (int i = 0; i < strings.size(); i++) {
            String s = strings.get(i);
            copy.add(s != null ? s : "");
        }
        return copy;
    }

    private static List<BlockState> tryResolveLiterals(List<String> entries) {
        for (int i = 0; i < entries.size(); i++) {
            if (!isLiteralResourceLocation(entries.get(i))) {
                return null;
            }
        }
        List<BlockState> out = new ArrayList<>();
        for (int i = 0; i < entries.size(); i++) {
            ResourceLocation id = ResourceLocation.tryParse(entries.get(i));
            if (id == null) {
                continue;
            }
            Optional<Block> opt = BuiltInRegistries.BLOCK.getOptional(id);
            if (opt.isPresent()) {
                out.addAll(opt.get().getStateDefinition().getPossibleStates());
            }
        }
        return out;
    }

    private static boolean isLiteralResourceLocation(String s) {
        if (s == null || s.isEmpty()) {
            return false;
        }
        int len = s.length();
        boolean hasColon = false;
        for (int i = 0; i < len; i++) {
            char c = s.charAt(i);
            if (c == ':') {
                if (hasColon) return false;
                hasColon = true;
            } else if (!((c >= 'a' && c <= 'z')
                    || (c >= '0' && c <= '9')
                    || c == '_'
                    || c == '-'
                    || c == '/')) {
                return false;
            }
        }
        return hasColon;
    }
}
