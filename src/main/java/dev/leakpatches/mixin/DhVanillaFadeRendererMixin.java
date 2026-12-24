package dev.leakpatches.mixin;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.Window;
import java.lang.reflect.Field;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL30;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * One-shot diagnostic for the Distant Horizons GlVanillaFadeRenderer viewport/minimap bug
 * (SINGLE_PASS -> 2 viewports, DOUBLE_PASS -> 3 viewports, occasional minimap copy behind LODs).
 */
@Pseudo
@Mixin(targets = "com.seibel.distanthorizons.common.render.openGl.postProcessing.fade.GlVanillaFadeRenderer_forge", remap = false)
public abstract class DhVanillaFadeRendererMixin {
    @Unique
    private static final Logger LEAKPATCHES_LOG = LoggerFactory.getLogger("leakpatches");
    @Unique
    private static final AtomicBoolean LEAKPATCHES_LOGGED_FIRST = new AtomicBoolean();
    @Unique
    private static final AtomicBoolean LEAKPATCHES_LOGGED_MISMATCH = new AtomicBoolean();
    @Unique
    private static Field leakpatches$viewWidthField;
    @Unique
    private static Field leakpatches$viewHeightField;
    @Unique
    private static Field leakpatches$texWidthField;
    @Unique
    private static Field leakpatches$texHeightField;
    @Unique
    private static boolean leakpatches$fieldsInit;

    @Shadow private int width;
    @Shadow private int height;
    @Shadow private int fadeFramebuffer;
    @Shadow private int fadeTexture;

    @Unique
    private static void leakpatches$initFields() {
        if (leakpatches$fieldsInit) return;
        leakpatches$fieldsInit = true;
        leakpatches$viewWidthField = leakpatches$findField(RenderTarget.class, "f_83917_", "viewWidth");
        leakpatches$viewHeightField = leakpatches$findField(RenderTarget.class, "f_83918_", "viewHeight");
        leakpatches$texWidthField = leakpatches$findField(RenderTarget.class, "f_83915_", "width");
        leakpatches$texHeightField = leakpatches$findField(RenderTarget.class, "f_83916_", "height");
    }

    @Unique
    private static Field leakpatches$findField(Class<?> cls, String srg, String mojang) {
        for (String name : new String[]{srg, mojang}) {
            try {
                Field f = cls.getField(name);
                f.setAccessible(true);
                return f;
            } catch (Throwable ignored) {}
            try {
                Field f = cls.getDeclaredField(name);
                f.setAccessible(true);
                return f;
            } catch (Throwable ignored) {}
        }
        return null;
    }

    @Unique
    private static int leakpatches$getInt(Field f, Object target) {
        if (f == null || target == null) return -1;
        try {
            return f.getInt(target);
        } catch (Throwable ignored) {
            return -1;
        }
    }

    @Inject(method = "render", at = @At("HEAD"), remap = false)
    private void leakpatches$logFadeState(CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null) return;
        Window win = mc.getWindow();
        RenderTarget rt = mc.getMainRenderTarget();
        if (win == null || rt == null) return;
        leakpatches$initFields();

        int winW = win.getWidth();
        int winH = win.getHeight();
        int viewW = leakpatches$getInt(leakpatches$viewWidthField, rt);
        int viewH = leakpatches$getInt(leakpatches$viewHeightField, rt);
        int texW = leakpatches$getInt(leakpatches$texWidthField, rt);
        int texH = leakpatches$getInt(leakpatches$texHeightField, rt);

        int[] vp = new int[4];
        GL11.glGetIntegerv(GL11.GL_VIEWPORT, vp);
        int drawFbo = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        int readFbo = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
        boolean scissor = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
        int activeTex = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        int mcFbo = rt.frameBufferId;
        int mcColor = rt.getColorTextureId();

        boolean mismatch = viewW != winW || viewH != winH
                || texW != winW || texH != winH
                || vp[0] != 0 || vp[1] != 0 || vp[2] != winW || vp[3] != winH
                || drawFbo != mcFbo || readFbo != mcFbo
                || scissor
                || (this.width != -1 && (this.width != winW || this.height != winH));

        if ((mismatch && LEAKPATCHES_LOGGED_MISMATCH.compareAndSet(false, true))
                || LEAKPATCHES_LOGGED_FIRST.compareAndSet(false, true)) {
            int fadeTexW = -1, fadeTexH = -1, mcTexW = -1, mcTexH = -1;
            int prevTex = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
            if (this.fadeTexture > 0) {
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, this.fadeTexture);
                fadeTexW = GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_WIDTH);
                fadeTexH = GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_HEIGHT);
            }
            if (mcColor > 0) {
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, mcColor);
                mcTexW = GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_WIDTH);
                mcTexH = GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_HEIGHT);
            }
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, prevTex);

            int[] sc = new int[4];
            GL11.glGetIntegerv(GL11.GL_SCISSOR_BOX, sc);
            LEAKPATCHES_LOG.warn(
                    "[DH-FadeDiag] mismatch={} win={}x{} mainRT={} fbo={} view={}x{} tex={}x{} glColor={}({}x{}) "
                            + "drawFbo={} readFbo={} vp=[{},{},{},{}] scissor={}({},{},{},{}) activeTex={} "
                            + "fade={}x{} fadeFbo={} fadeTex={}({}x{})",
                    mismatch, winW, winH, rt.getClass().getName(), mcFbo, viewW, viewH, texW, texH,
                    mcColor, mcTexW, mcTexH, drawFbo, readFbo, vp[0], vp[1], vp[2], vp[3],
                    scissor, sc[0], sc[1], sc[2], sc[3], activeTex,
                    this.width, this.height, this.fadeFramebuffer, this.fadeTexture, fadeTexW, fadeTexH);
        }
    }
}
