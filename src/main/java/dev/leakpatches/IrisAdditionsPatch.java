package dev.leakpatches;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;

/**
 * Optimizes {@code iris_additions}'s realtime shader option scanner:
 * <ul>
 *   <li>{@code RealtimeSettings.declarationsFor(CharSequence)} replaces a regex scan over a
 *       {@link StringBuilder} (which incurred {@code String.checkIndex} per character) with a fast
 *       {@link String#indexOf(String, int)} loop.</li>
 *   <li>{@code DirectiveScan.read(String, String)} skips files with no {@code '#'} and strips
 *       non-directive lines (preserving line numbers and {@code '\'} continuations) before feeding
 *       the source to JCPP's lexer.</li>
 * </ul>
 */
public final class IrisAdditionsPatch {
    private static final String MOD = "iris_additions";
    private static final String UNIFORM_PREFIX = "settingsUniform_";
    private static final Reflect.Patch DECL_PATCH = new Reflect.Patch(MOD, "IrisAdditions declarationsFor");
    private static volatile Field typesField;
    private static volatile Method glslMethod;
    private static volatile Method uniformNameMethod;

    private IrisAdditionsPatch() {}

    public static String fastDeclarationsFor(Object settings, CharSequence source) {
        if (settings == null || source == null) {
            return null;
        }
        String[] result = new String[1];
        DECL_PATCH.run(() -> {
            if (typesField == null) {
                typesField = Reflect.field(settings.getClass(), "types");
            }
            @SuppressWarnings("unchecked")
            Map<String, Object> types = (Map<String, Object>) typesField.get(settings);
            if (types == null || types.isEmpty()) {
                result[0] = "";
                return;
            }
            String text = source instanceof String s ? s : source.toString();
            int idx = text.indexOf(UNIFORM_PREFIX);
            if (idx < 0) {
                result[0] = "";
                return;
            }
            StringBuilder sb = null;
            Set<String> declared = null;
            int len = text.length();
            int prefixLen = UNIFORM_PREFIX.length();
            while (idx >= 0) {
                int start = idx + prefixLen;
                int end = start;
                while (end < len && isWordChar(text.charAt(end))) {
                    end++;
                }
                if (end > start) {
                    String name = text.substring(start, end);
                    Object type = types.get(name);
                    if (type != null) {
                        if (declared == null) {
                            declared = new HashSet<>();
                        }
                        if (declared.add(name)) {
                            if (sb == null) {
                                sb = new StringBuilder();
                            }
                            if (glslMethod == null) {
                                Method m = type.getClass().getDeclaredMethod("glsl");
                                m.setAccessible(true);
                                glslMethod = m;
                            }
                            if (uniformNameMethod == null) {
                                Method m = settings.getClass().getMethod("uniformName", String.class);
                                uniformNameMethod = m;
                            }
                            sb.append("uniform ")
                                    .append((String) glslMethod.invoke(type))
                                    .append(' ')
                                    .append((String) uniformNameMethod.invoke(null, name))
                                    .append(";\n");
                        }
                    }
                }
                idx = text.indexOf(UNIFORM_PREFIX, end);
            }
            result[0] = sb != null ? sb.toString() : "";
        });
        return result[0];
    }

    /**
     * Keeps only lines containing {@code '#'} and any {@code '\'}-continued lines belonging to them,
     * emitting bare newlines for all skipped lines so reported line numbers remain exact.
     */
    public static String filterDirectiveLines(String source) {
        if (source == null || source.isEmpty() || source.indexOf('#') < 0) {
            return "";
        }
        int len = source.length();
        StringBuilder out = new StringBuilder(Math.min(len, 1024));
        int lineStart = 0;
        boolean inContinuation = false;
        while (lineStart < len) {
            int lineEnd = source.indexOf('\n', lineStart);
            if (lineEnd < 0) {
                lineEnd = len;
            }
            boolean hasHash = false;
            if (!inContinuation) {
                for (int i = lineStart; i < lineEnd; i++) {
                    if (source.charAt(i) == '#') {
                        hasHash = true;
                        break;
                    }
                }
            }
            if (inContinuation || hasHash) {
                out.append(source, lineStart, lineEnd);
                // Check trailing backslash (ignoring optional \r or spaces/tabs).
                int last = lineEnd - 1;
                while (last >= lineStart) {
                    char c = source.charAt(last);
                    if (c == '\r' || c == ' ' || c == '\t') {
                        last--;
                    } else {
                        break;
                    }
                }
                inContinuation = last >= lineStart && source.charAt(last) == '\\';
            } else {
                inContinuation = false;
            }
            if (lineEnd < len) {
                out.append('\n');
            }
            lineStart = lineEnd + 1;
        }
        return out.toString();
    }

    private static boolean isWordChar(char c) {
        return (c >= 'a' && c <= 'z')
                || (c >= 'A' && c <= 'Z')
                || (c >= '0' && c <= '9')
                || c == '_';
    }
}
