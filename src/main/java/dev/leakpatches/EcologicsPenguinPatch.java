package dev.leakpatches;

import java.lang.reflect.Field;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;

/**
 * Ecologics puts {@code #minecraft:ice} in {@code ecologics:penguins_spawnable_on} and overrides
 * {@code isValidSpawn} on its own {@code ecologics:thin_ice} to allow penguins, but vanilla
 * {@code minecraft:ice} and {@code minecraft:frosted_ice} restrict {@code isValidSpawn} to
 * {@code EntityType.POLAR_BEAR} only. Because {@code NaturalSpawner.isSpawnPositionOk} checks
 * {@code BlockState#isValidSpawn} before calling {@code Penguin.checkPenguinSpawnRules}, penguins
 * can never spawn on regular ice or frosted ice.
 *
 * <p>Wraps {@code Properties.isValidSpawn} on {@link Blocks#ICE} and {@link Blocks#FROSTED_ICE}
 * during common setup to also accept {@code ecologics:penguin}.
 */
final class EcologicsPenguinPatch {
    private static final Reflect.Patch PATCH = new Reflect.Patch("ecologics", "Ecologics penguin ice spawn");
    private static final ResourceLocation PENGUIN_ID = new ResourceLocation("ecologics", "penguin");

    private EcologicsPenguinPatch() {}

    static void install() {
        PATCH.run(() -> {
            EntityType<?> penguin = EntityType.byString(PENGUIN_ID.toString()).orElse(null);
            if (penguin == null) {
                LeakPatches.LOGGER.warn("Ecologics penguin patch: entity type {} not found", PENGUIN_ID);
                return;
            }
            Field propertiesField = findField(BlockBehaviour.class, "f_60439_", "properties");
            Field isValidSpawnField = findField(BlockBehaviour.Properties.class, "f_60897_", "isValidSpawn");

            allowPenguinOn(Blocks.ICE, penguin, propertiesField, isValidSpawnField);
            allowPenguinOn(Blocks.FROSTED_ICE, penguin, propertiesField, isValidSpawnField);
            LeakPatches.LOGGER.info("Ecologics: allowed {} to spawn on minecraft:ice and minecraft:frosted_ice", PENGUIN_ID);
        });
    }

    @SuppressWarnings("unchecked")
    private static void allowPenguinOn(
            Block block,
            EntityType<?> penguin,
            Field propertiesField,
            Field isValidSpawnField
    ) throws IllegalAccessException {
        BlockBehaviour.Properties properties = (BlockBehaviour.Properties) propertiesField.get(block);
        BlockBehaviour.StateArgumentPredicate<EntityType<?>> original =
                (BlockBehaviour.StateArgumentPredicate<EntityType<?>>) isValidSpawnField.get(properties);
        BlockBehaviour.StateArgumentPredicate<EntityType<?>> wrapped =
                (state, level, pos, entityType) -> entityType == penguin || original.test(state, level, pos, entityType);
        isValidSpawnField.set(properties, wrapped);
    }

    private static Field findField(Class<?> owner, String srgName, String officialName) throws NoSuchFieldException {
        try {
            return Reflect.field(owner, srgName);
        } catch (NoSuchFieldException ignored) {
            return Reflect.field(owner, officialName);
        }
    }
}
