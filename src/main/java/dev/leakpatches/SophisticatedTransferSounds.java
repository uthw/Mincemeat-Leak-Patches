package dev.leakpatches;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

public final class SophisticatedTransferSounds {
    private SophisticatedTransferSounds() {}

    public static void play(AbstractContainerMenu menu, int slot, int button, ClickType type, Player player, int total) {
        if (!player.level().isClientSide || slot < 0 || slot >= total) return;
        Client.invoke(menu, slot, button, type, player);
    }

    private static final class Client {
        private static final Logger LOGGER = LoggerFactory.getLogger(SophisticatedTransferSounds.class);
        private static Method handler = findHandler();

        private static Method findHandler() {
            Class<?>[] signature = {int.class, int.class, ClickType.class, Player.class, CallbackInfo.class};
            for (Method method : AbstractContainerMenu.class.getDeclaredMethods()) {
                if (method.getName().endsWith("$item_transfer_sound_effects")
                        && !Modifier.isStatic(method.getModifiers()) && method.getReturnType() == void.class
                        && Arrays.equals(method.getParameterTypes(), signature) && method.trySetAccessible()) {
                    return method;
                }
            }
            LOGGER.warn("Could not access Sounds' item transfer handler");
            return null;
        }

        private static void invoke(AbstractContainerMenu menu, int slot, int button, ClickType type, Player player) {
            if (handler == null) return;
            try {
                // Sounds 2.2.1 never reads the CallbackInfo argument.
                handler.invoke(menu, slot, button, type, player, null);
            } catch (ReflectiveOperationException e) {
                handler = null;
                LOGGER.warn("Disabling Sophisticated menu sounds after handler failure", e);
            }
        }
    }
}
