package dev.leakpatches;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleSupplier;
import java.util.function.IntSupplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

/**
 * Fixes Emberlens / Iris memory leaks:
 * <ul>
 *   <li>{@code IrisFlwPrograms.clear()} clears {@code CACHE} and {@code PENDING} but leaves static
 *       {@code owner} and {@code brokenFor} pinning the old {@code IrisRenderingPipeline}.</li>
 *   <li>{@code IrisExclusiveUniforms$WorldInfoUniforms} captures {@code Minecraft.getInstance().level}
 *       in permanent lambdas instead of reading the current level dynamically.</li>
 *   <li>{@code ASTParser.INSTANCE} and {@code TransformPatcher.transformer} keep full ANTLR GLSL parse
 *       trees and token streams statically after shader compilation finishes.</li>
 * </ul>
 */
public final class EmberlensPatch {
    private static final String MOD = "oculus";
    private static final Reflect.Patch FLW_OWNER = new Reflect.Patch(MOD, "Emberlens Flywheel pipeline owner");
    private static final Reflect.Patch PARSER_CACHES = new Reflect.Patch(MOD, "Emberlens GLSL parser caches");
    private static final Reflect.Patch WORLD_UNIFORMS = new Reflect.Patch(MOD, "Emberlens dynamic world info uniforms");
    private static final Reflect.Patch DH_SYNC = new Reflect.Patch(MOD, "Emberlens DH frame sync");
    private static final Reflect.Patch JCPP_DEFINES = new Reflect.Patch(MOD, "Emberlens JCPP biome macro filter");
    private static final Reflect.Patch PBR_INDEX = new Reflect.Patch(MOD, "Emberlens PBR texture index");
    private static final ThreadLocal<Set<ResourceLocation>> PBR_PRESENT = new ThreadLocal<>();
    private static final Pattern DIGITS_ONLY = Pattern.compile("(\\d+)");
    private static volatile Method pbrAppendSuffixMethod;
    private static volatile Method stringPairKeyMethod;

    private EmberlensPatch() {}

    public static void clearFlywheelOwner() {
        FLW_OWNER.run(() -> {
            Class<?> cls = Reflect.type("net.irisshaders.iris.compat.flywheel.IrisFlwPrograms");
            if (!UnsafeAccess.isInitialized(cls)) return;
            Reflect.field(cls, "owner").set(null, null);
            Reflect.field(cls, "brokenFor").set(null, null);
        });
    }

    public static void clearFlywheelOwnerIfMatches(Object pipeline) {
        if (pipeline == null) return;
        FLW_OWNER.run(() -> {
            Class<?> cls = Reflect.type("net.irisshaders.iris.compat.flywheel.IrisFlwPrograms");
            if (!UnsafeAccess.isInitialized(cls)) return;
            Field ownerField = Reflect.field(cls, "owner");
            if (ownerField.get(null) == pipeline) {
                // Null owner before clear(): destroyShaders() has already closed every ShaderInstance
                // without removing it from loadedShaders, so letting clear() call releaseFlywheelShader()
                // double-frees Uniform native buffers and corrupts jemalloc.
                ownerField.set(null, null);
                cls.getMethod("clear").invoke(null);
            }
            Field brokenField = Reflect.field(cls, "brokenFor");
            if (brokenField.get(null) == pipeline) {
                brokenField.set(null, null);
            }
        });
    }

    public static void clearFlywheelOwnerIfUnused() {
        FLW_OWNER.run(() -> {
            Class<?> cls = Reflect.type("net.irisshaders.iris.compat.flywheel.IrisFlwPrograms");
            if (!UnsafeAccess.isInitialized(cls)) return;
            Class<?> irisCls = Reflect.type("net.irisshaders.iris.Iris");
            if (!UnsafeAccess.isInitialized(irisCls)) return;
            Object manager = irisCls.getMethod("getPipelineManager").invoke(null);
            Object current = manager != null ? manager.getClass().getMethod("getPipelineNullable").invoke(manager) : null;
            Field ownerField = Reflect.field(cls, "owner");
            Object owner = ownerField.get(null);
            if (owner != null && owner != current) {
                ownerField.set(null, null);
                cls.getMethod("clear").invoke(null);
            }
            Field brokenField = Reflect.field(cls, "brokenFor");
            Object broken = brokenField.get(null);
            if (broken != null && broken != current) {
                brokenField.set(null, null);
            }
        });
    }

    public static void clearParserCaches() {
        PARSER_CACHES.run(() -> {
            Class<?> astParserCls = Reflect.type("io.github.douira.glsl_transformer.ast.transform.ASTParser");
            if (UnsafeAccess.isInitialized(astParserCls)) {
                Object instance = Reflect.field(astParserCls, "INSTANCE").get(null);
                clearAstParser(instance);
            }
            Class<?> patcherCls = Reflect.type("net.irisshaders.iris.pipeline.transform.TransformPatcher");
            if (UnsafeAccess.isInitialized(patcherCls)) {
                Object transformer = Reflect.field(patcherCls, "transformer").get(null);
                clearAstParser(transformer);
            }
        });
    }

    private static void clearAstParser(Object astParser) throws ReflectiveOperationException {
        if (astParser == null) return;
        Class<?> cls = astParser.getClass();
        cls.getMethod("setParseCacheSizeAndClear", int.class).invoke(astParser, 400);
        cls.getMethod("setBuildCacheSizeAndClear", int.class).invoke(astParser, 400);
    }

    /**
     * Registers Iris's 7 world-info uniforms reading {@link Minecraft#level} dynamically instead of
     * capturing a single {@link ClientLevel} instance in the pipeline's uniform lambdas.
     *
     * @return {@code true} if all uniforms were registered and the original method should be cancelled.
     */
    public static boolean registerWorldInfoUniforms(Object uniformHolder) {
        if (uniformHolder == null) return false;
        boolean[] ok = new boolean[1];
        WORLD_UNIFORMS.run(() -> {
            Class<?> holderCls = Reflect.type("net.irisshaders.iris.gl.uniform.UniformHolder");
            Class<?> freqCls = Reflect.type("net.irisshaders.iris.gl.uniform.UniformUpdateFrequency");
            Object perFrame = Reflect.field(freqCls, "PER_FRAME").get(null);
            Method u1i = holderCls.getMethod("uniform1i", freqCls, String.class, IntSupplier.class);
            Method u1f = holderCls.getMethod("uniform1f", freqCls, String.class, DoubleSupplier.class);
            Method u1b = holderCls.getMethod("uniform1b", freqCls, String.class, BooleanSupplier.class);

            u1i.invoke(uniformHolder, perFrame, "bedrockLevel", (IntSupplier) () -> {
                ClientLevel level = Minecraft.getInstance().level;
                return level != null ? level.dimensionType().minY() : 0;
            });
            u1f.invoke(uniformHolder, perFrame, "cloudHeight", (DoubleSupplier) () -> {
                ClientLevel level = Minecraft.getInstance().level;
                return level != null ? level.effects().getCloudHeight() : 192.0;
            });
            u1i.invoke(uniformHolder, perFrame, "heightLimit", (IntSupplier) () -> {
                ClientLevel level = Minecraft.getInstance().level;
                return level != null ? level.dimensionType().height() : 256;
            });
            u1i.invoke(uniformHolder, perFrame, "logicalHeightLimit", (IntSupplier) () -> {
                ClientLevel level = Minecraft.getInstance().level;
                return level != null ? level.dimensionType().logicalHeight() : 256;
            });
            u1b.invoke(uniformHolder, perFrame, "hasCeiling", (BooleanSupplier) () -> {
                ClientLevel level = Minecraft.getInstance().level;
                return level != null && level.dimensionType().hasCeiling();
            });
            u1b.invoke(uniformHolder, perFrame, "hasSkylight", (BooleanSupplier) () -> {
                ClientLevel level = Minecraft.getInstance().level;
                return level == null || level.dimensionType().hasSkyLight();
            });
            u1f.invoke(uniformHolder, perFrame, "ambientLight", (DoubleSupplier) () -> {
                ClientLevel level = Minecraft.getInstance().level;
                return level != null ? level.dimensionType().ambientLight() : 0.0;
            });
            ok[0] = true;
        });
        return ok[0];
    }

    /**
     * Syncs {@code DHCompatInternal.dhEnabled} and {@code guiScale} before {@code checkFrame()}
     * returns when no {@code IrisRenderingPipeline} is active.
     *
     * <p>Without this, enabling shaders from off/vanilla leaves {@code dhEnabled == false}, so
     * {@code DISTANT_HORIZONS} is omitted from shader macros — causing Complementary + Euphoria
     * Patches to fail compiling {@code dh_terrain.vsh} ({@code undefined variable "dhProjection"})
     * and forcing packs like Eclipse to reload twice in a row.
     */
    public static void syncDhStateBeforeCheckFrame() {
        DH_SYNC.run(() -> {
            Class<?> dhApiDelayed = Reflect.type("com.seibel.distanthorizons.api.DhApi$Delayed");
            if (!UnsafeAccess.isInitialized(dhApiDelayed)) return;
            Object configs = Reflect.field(dhApiDelayed, "configs").get(null);
            if (configs == null) return;
            Class<?> irisCls = Reflect.type("net.irisshaders.iris.Iris");
            if (!UnsafeAccess.isInitialized(irisCls)) return;
            Object manager = irisCls.getMethod("getPipelineManager").invoke(null);
            Object current = manager != null ? manager.getClass().getMethod("getPipelineNullable").invoke(manager) : null;
            Class<?> irpCls = Reflect.type("net.irisshaders.iris.pipeline.IrisRenderingPipeline");
            if (current != null && irpCls.isInstance(current)) {
                return;
            }
            Object graphics = configs.getClass().getMethod("graphics").invoke(configs);
            Object renderingEnabled = graphics.getClass().getMethod("renderingEnabled").invoke(graphics);
            boolean enabled = Boolean.TRUE.equals(renderingEnabled.getClass().getMethod("getValue").invoke(renderingEnabled));
            Class<?> compatCls = Reflect.type("net.irisshaders.iris.compat.dh.DHCompatInternal");
            Reflect.field(compatCls, "dhEnabled").setBoolean(null, enabled);
            Minecraft mc = Minecraft.getInstance();
            if (mc != null && mc.options != null) {
                int scale = mc.options.guiScale().get();
                Reflect.field(compatCls, "guiScale").setInt(null, scale);
            }
        });
    }

    /**
     * Drops {@code BIOME_*} environment macros from JCPP preprocessing when the shader source never
     * references {@code BIOME_} (nor token-pasting {@code ##}), avoiding hundreds of wasted
     * {@code Preprocessor.addMacro} calls per shader program with large modpacks.
     */
    @SuppressWarnings("unchecked")
    public static <T> Iterable<T> filterJcppDefines(String source, Iterable<T> defines) {
        if (source == null || defines == null) {
            return defines;
        }
        if (source.indexOf("BIOME_") >= 0 || source.indexOf("##") >= 0) {
            return defines;
        }
        Iterable<T>[] out = new Iterable[] { defines };
        JCPP_DEFINES.run(() -> {
            List<T> filtered = null;
            List<T> seen = new ArrayList<>();
            boolean dropped = false;
            for (T pair : defines) {
                if (pair == null) continue;
                if (stringPairKeyMethod == null) {
                    stringPairKeyMethod = pair.getClass().getMethod("key");
                }
                String key = (String) stringPairKeyMethod.invoke(pair);
                if (key != null && key.startsWith("BIOME_")) {
                    if (!dropped) {
                        dropped = true;
                        filtered = new ArrayList<>(seen);
                    }
                    continue;
                }
                if (dropped) {
                    filtered.add(pair);
                } else {
                    seen.add(pair);
                }
            }
            if (dropped && filtered != null) {
                out[0] = filtered;
            }
        });
        return out[0];
    }

    /**
     * Strips pure single-line {@code //} comment lines (preserving newlines for accurate line
     * numbers) before handing GLSL source to JCPP's {@code KEEPCOMMENTS} lexer.
     * Tracks {@code /* ... *\/} block comments, quoted literals, and {@code \} line continuations
     * so toggle-comment closers like {@code //*}{@code /} inside block comments are preserved.
     * Leaves inline comments, {@code /* ... *\/} directives, and preprocessor lines untouched.
     */
    public static String stripPureLineComments(String source) {
        if (source == null || source.indexOf("//") < 0) {
            return source;
        }
        int len = source.length();
        StringBuilder out = null;
        int lineStart = 0;
        int lastCopied = 0;
        boolean inBlockComment = false;
        boolean prevContinued = false;
        while (lineStart < len) {
            int lineEnd = source.indexOf('\n', lineStart);
            if (lineEnd < 0) {
                lineEnd = len;
            }
            int contentEnd = lineEnd;
            if (contentEnd > lineStart && source.charAt(contentEnd - 1) == '\r') {
                contentEnd--;
            }
            boolean curContinued = contentEnd > lineStart && source.charAt(contentEnd - 1) == '\\';
            if (!inBlockComment && !prevContinued && !curContinued) {
                int p = lineStart;
                while (p < contentEnd) {
                    char c = source.charAt(p);
                    if (c == ' ' || c == '\t') {
                        p++;
                    } else {
                        break;
                    }
                }
                if (p + 1 < contentEnd && source.charAt(p) == '/' && source.charAt(p + 1) == '/') {
                    if (out == null) {
                        out = new StringBuilder(len);
                    }
                    out.append(source, lastCopied, lineStart);
                    lastCopied = lineEnd;
                    lineStart = lineEnd + 1;
                    prevContinued = false;
                    continue;
                }
            }
            int i = lineStart;
            while (i < contentEnd) {
                char c = source.charAt(i);
                if (inBlockComment) {
                    if (c == '*' && i + 1 < contentEnd && source.charAt(i + 1) == '/') {
                        inBlockComment = false;
                        i += 2;
                    } else {
                        i++;
                    }
                } else if (c == '/' && i + 1 < contentEnd) {
                    char next = source.charAt(i + 1);
                    if (next == '/') {
                        break;
                    } else if (next == '*') {
                        inBlockComment = true;
                        i += 2;
                    } else {
                        i++;
                    }
                } else if (c == '"') {
                    i++;
                    while (i < contentEnd) {
                        char sc = source.charAt(i);
                        if (sc == '\\' && i + 1 < contentEnd) {
                            i += 2;
                        } else if (sc == '"') {
                            i++;
                            break;
                        } else {
                            i++;
                        }
                    }
                } else {
                    i++;
                }
            }
            prevContinued = curContinued;
            lineStart = lineEnd + 1;
        }
        if (out == null) {
            return source;
        }
        out.append(source, lastCopied, len);
        return out.toString();
    }

    public static void beginAtlasPbrLoad(ResourceManager resourceManager) {
        if (resourceManager == null) {
            PBR_PRESENT.remove();
            return;
        }
        PBR_INDEX.run(() -> {
            Set<ResourceLocation> present = new HashSet<>();
            try {
                Map<ResourceLocation, ?> found = resourceManager.listResources(
                        "textures",
                        rl -> {
                            String path = rl.getPath();
                            return path.endsWith("_n.png") || path.endsWith("_s.png");
                        });
                if (found != null) {
                    present.addAll(found.keySet());
                }
            } catch (Throwable t) {
                PBR_PRESENT.remove();
                return;
            }
            PBR_PRESENT.set(present);
        });
    }

    public static void endAtlasPbrLoad() {
        PBR_PRESENT.remove();
    }

    /**
     * Returns {@code true} if the current {@code AtlasPBRLoader.load} pre-index proved this PBR
     * sprite image does not exist, allowing {@code createPBRSprite} to skip {@code getResource()}.
     */
    public static boolean isPbrResourceDefinitelyMissing(ResourceLocation spriteName, Object pbrType) {
        Set<ResourceLocation> present = PBR_PRESENT.get();
        if (present == null || spriteName == null || pbrType == null) {
            return false;
        }
        // Only fast-reject non-CIT paths (CIT lives outside textures/).
        String spritePath = spriteName.getPath();
        if (spritePath.startsWith("optifine/cit/")) {
            return false;
        }
        try {
            if (pbrAppendSuffixMethod == null) {
                pbrAppendSuffixMethod = pbrType.getClass().getMethod("appendSuffix", String.class);
            }
            String suffixed = (String) pbrAppendSuffixMethod.invoke(pbrType, spritePath);
            if (suffixed == null || suffixed.startsWith("optifine/cit/")) {
                return false;
            }
            ResourceLocation loc = new ResourceLocation(spriteName.getNamespace(), "textures/" + suffixed + ".png");
            return !present.contains(loc);
        } catch (Throwable ignored) {
            return false;
        }
    }

    /**
     * Replaces {@code TransformPatcher}'s backtracking regex {@code ^.*#version\s+(\d+)} (DOTALL)
     * with a linear {@code lastIndexOf("#version")} scan, eliminating multi-second freezes on huge
     * shader sources (e.g. Rethinking Voxels).
     */
    public static Matcher fastVersionMatcher(CharSequence input) {
        if (input == null) {
            return DIGITS_ONLY.matcher("");
        }
        String text = input instanceof String s ? s : input.toString();
        int len = text.length();
        int searchFrom = len;
        while (searchFrom > 0) {
            int idx = text.lastIndexOf("#version", searchFrom - 1);
            if (idx < 0) {
                break;
            }
            int p = idx + 8; // "#version".length()
            int wsStart = p;
            while (p < len && isGlslWhitespace(text.charAt(p))) {
                p++;
            }
            if (p > wsStart && p < len) {
                int numStart = p;
                while (p < len) {
                    char c = text.charAt(p);
                    if (c >= '0' && c <= '9') {
                        p++;
                    } else {
                        break;
                    }
                }
                if (p > numStart) {
                    return DIGITS_ONLY.matcher(text.substring(numStart, p));
                }
            }
            searchFrom = idx;
        }
        return DIGITS_ONLY.matcher("");
    }

    private static boolean isGlslWhitespace(char c) {
        return c == ' ' || c == '\t' || c == '\n' || c == '\r' || c == '\f' || c == 0x0B;
    }
}
