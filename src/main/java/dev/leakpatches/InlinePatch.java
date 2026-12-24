package dev.leakpatches;

import com.mojang.datafixers.util.Either;
import java.lang.reflect.Method;
import java.util.Optional;

/**
 * Fast-rejects strings that contain no inline delimiter ({@code '['}, {@code '<'}, {@code '('},
 * {@code '{'}) before they hit {@code MatchCacher}'s 250-entry cache and 5 unanchored
 * {@code RegexMatcher}s (which start with an optional capturing group and scan at every index).
 *
 * <p>Eliminates the multi-second freeze when {@code supplementaries.client.TextUtils.<clinit>}
 * wraps the 50 KB Bee Movie string and cuts per-frame {@code inline} CPU overhead substantially.
 */
public final class InlinePatch {
    private static final String MOD = "inline";
    private static final Reflect.Patch PATCH = new Reflect.Patch(MOD, "Inline delimiter fast-reject");
    private static volatile Method forInputMethod;
    private static volatile Method freezeMethod;

    private InlinePatch() {}

    public static Object fastReject(Either<?, ?> either) {
        if (either == null) {
            return null;
        }
        Optional<?> left = either.left();
        if (left.isEmpty()) {
            return null;
        }
        Object obj = left.get();
        if (!(obj instanceof String text)) {
            return null;
        }
        if (hasPotentialInlineDelimiter(text)) {
            return null;
        }
        Object[] out = new Object[1];
        PATCH.run(() -> {
            if (forInputMethod == null) {
                Class<?> cls = Reflect.type("com.samsthenerd.inline.api.matching.MatchContext");
                forInputMethod = cls.getMethod("forInput", String.class);
                freezeMethod = cls.getMethod("freeze");
            }
            Object ctx = forInputMethod.invoke(null, text);
            freezeMethod.invoke(ctx);
            out[0] = ctx;
        });
        return out[0];
    }

    private static boolean hasPotentialInlineDelimiter(String text) {
        int len = text.length();
        for (int i = 0; i < len; i++) {
            char c = text.charAt(i);
            if (c == '[' || c == '<' || c == '(' || c == '{') {
                return true;
            }
        }
        return false;
    }
}
