package dev.leakpatches;

import java.lang.reflect.Method;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class GuardNamesPatch {
    private static final Logger LOGGER = LoggerFactory.getLogger(GuardNamesPatch.class);
    private static final String ROOT = "io.github.overlordsiii.villagernames.";

    private GuardNamesPatch() {}

    public static void apply(Entity entity) {
        for (Class<?> type = entity.getClass(); type != null; type = type.getSuperclass()) {
            if ("tallestegg.guardvillagers.entities.Guard".equals(type.getName())) {
                nameGuard(entity);
                return;
            }
        }
    }

    private static Object field(Object owner, String name) throws ReflectiveOperationException {
        return owner.getClass().getField(name).get(owner);
    }

    private static void nameGuard(Entity guard) {
        try {
            Object config = Class.forName(ROOT + "VillagerNames").getField("CONFIG").get(null);
            Object general = field(config, "villagerGeneralConfig");
            if (!guard.hasCustomName()) {
                Method pick = Class.forName(ROOT + "util.VillagerUtil").getMethod("pickRandomName",
                        Class.forName(ROOT + "config.names.NamesConfig"));
                String name = (String) pick.invoke(null, field(config, "villagerNamesConfig"));
                // Mirror GuardEntityMixin.updateFullName without requiring DefaultNameManager.
                if ((boolean) field(general, "surNames")) {
                    String last = (String) pick.invoke(null, field(config, "sureNamesConfig"));
                    name = (boolean) field(general, "reverseLastNames") ? last + " " + name : name + " " + last;
                }
                if ((boolean) field(general, "professionNames")) {
                    name += " the Guard";
                }
                Object format = field(general, "villagerTextFormatting");
                ChatFormatting style = (ChatFormatting) format.getClass().getMethod("getFormatting").invoke(format);
                guard.setCustomName(Component.literal(name).withStyle(style));
            }
            guard.setCustomNameVisible(!(boolean) field(general, "nameTagNames"));
        } catch (ReflectiveOperationException | LinkageError e) {
            LOGGER.warn("Could not apply Villager Names settings to Forge guard", e);
        }
    }
}
