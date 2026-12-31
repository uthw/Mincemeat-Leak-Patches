package dev.leakpatches;

import com.mojang.logging.LogUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(LeakPatches.MOD_ID)
public final class LeakPatches {
    public static final String MOD_ID = "leakpatches";
    public static final Logger LOGGER = LogUtils.getLogger();

    public LeakPatches() {
        FMLJavaModLoadingContext.get().getModEventBus().addListener(this::commonSetup);
        // LOWEST: run after the patched mods' own shutdown handlers.
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, this::serverStopped);
        MinecraftForge.EVENT_BUS.addListener(this::serverTick);
        MinecraftForge.EVENT_BUS.addListener(this::chunkUnloaded);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            TetraticPatch.install();
            EcologicsPenguinPatch.install();
        });
    }

    private void chunkUnloaded(ChunkEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel serverLevel) {
            ColdSweatPatch.chunkUnloaded(serverLevel, event.getChunk().getPos());
        }
    }

    private void serverTick(TickEvent.ServerTickEvent event) {
        MainThreads.server();
        if (event.phase == TickEvent.Phase.END && event.getServer().getTickCount() % 20 == 0) ZetaMemoPatch.clearCurrentThread();
    }

    private void serverStopped(ServerStoppedEvent event) {
        MainThreads.serverStopped();
        ZetaMemoPatch.clearCurrentThread();
        DistantHorizonsPatch.serverStopped();
        DistantHorizonsPatch.clearPooledCheckouts();
        ColdSweatPatch.serverStopped();
        LighterCitadelPatch.serverStopped();
        ScalingHealthPatch.serverStopped();
    }
}
