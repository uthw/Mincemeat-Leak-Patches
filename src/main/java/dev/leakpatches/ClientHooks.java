package dev.leakpatches;

import java.lang.ref.WeakReference;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = LeakPatches.MOD_ID, value = Dist.CLIENT)
public final class ClientHooks {
    private static final int MEMO_TICKS = 20;
    private static final int SWEEP_TICKS = 200;
    private static WeakReference<ClientLevel> lastLevel = new WeakReference<>(null);
    private static WeakReference<LocalPlayer> lastPlayer = new WeakReference<>(null);
    private static boolean hadLevel;
    private static int ticks;

    private ClientHooks() {}

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        MainThreads.client();
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        boolean singleplayer = mc.hasSingleplayerServer();
        ticks++;

        // Compare instances instead of relying on logout events: entities can still tick after those fire.
        LocalPlayer previous = lastPlayer.get();
        if (previous != mc.player) {
            if (previous != null) ReachAttributesPatch.playerDiscarded(previous);
            lastPlayer = new WeakReference<>(mc.player);
        }

        boolean levelChanged = level != lastLevel.get() || hadLevel != (level != null);
        if (levelChanged) {
            if (hadLevel) {
                DistantHorizonsPatch.clearRenderEvents();
                EmberlensPatch.clearParserCaches();
                GeckoLibRendererPatch.clientLevelChanged();
                MolangPatch.clientLevelChanged();
                MovingStorageItemRendererPatch.clientLevelChanged();
                ClientCachePatches.levelChanged(level == null);
                ColdSweatPatch.clientLevelChanged(singleplayer);
                // With no level there is nothing left to wait for, in multiplayer either.
                if (level == null) {
                    DistantHorizonsPatch.discardWaitingChunks();
                    DistantHorizonsPatch.clearChunkToLodQueue();
                    DistantHorizonsPatch.clearPooledCheckouts();
                    EmberlensPatch.clearFlywheelOwnerIfUnused();
                }
            }
            lastLevel = new WeakReference<>(level);
            hadLevel = level != null;
        }

        if (levelChanged || ticks % MEMO_TICKS == 0) ZetaMemoPatch.clearCurrentThread();
        if (ticks % SWEEP_TICKS == 0 && singleplayer) DistantHorizonsPatch.discardWaitingChunks();
    }

    @SubscribeEvent
    public static void onEntityLeaveLevel(EntityLeaveLevelEvent event) {
        if (!event.getLevel().isClientSide()) return;
        if (event.getEntity() instanceof AbstractClientPlayer player) {
            CelestisynthPatch.playerLeftLevel(player);
        }
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (!event.getLevel().isClientSide()) return;
        CelestisynthPatch.levelUnloaded();
    }
}
