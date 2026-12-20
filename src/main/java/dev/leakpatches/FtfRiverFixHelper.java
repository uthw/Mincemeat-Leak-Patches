package dev.leakpatches;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/**
 * MethodHandle-based bridge to FreeTerraForged worldgen classes without requiring a
 * compile-time dependency on the FTF jar.
 */
public final class FtfRiverFixHelper {
    private static final int BINARY_SEARCH_ITERATIONS = 18;
    private static final ThreadLocal<PreCarveState> PRE_CARVE_STATE = ThreadLocal.withInitial(PreCarveState::new);

    private FtfRiverFixHelper() {}

    private static final class Bindings {
        private static final boolean AVAILABLE;
        private static final MethodHandle HEIGHTMAP_LEVELS;
        private static final MethodHandle GET_COMPLEX_WATER_HEIGHT;
        private static final MethodHandle LEVELS_WATER;
        private static final MethodHandle LEVELS_UNIT;
        private static final MethodHandle GET_CELL_HEIGHT;
        private static final MethodHandle GET_CELL_WATER_TABLE;
        private static final MethodHandle SET_CELL_WATER_TABLE;
        private static final MethodHandle GET_CELL_GLOBAL_CONTINENT_SCALE;
        private static final MethodHandle GET_CELL_CONTINENT_SIZE_MODIFIER;
        private static final MethodHandle GET_CELL_TERRAIN;
        private static final MethodHandle SET_CELL_TERRAIN;
        private static final MethodHandle GET_CELL_RIVER_WATER_LEVEL;
        private static final MethodHandle SET_CELL_RIVER_WATER_LEVEL;
        private static final MethodHandle GET_CELL_EROSION_MASK;
        private static final MethodHandle SET_CELL_EROSION_MASK;
        private static final MethodHandle GET_CELL_MOISTURE;
        private static final MethodHandle SET_CELL_MOISTURE;

        static {
            boolean available = false;
            MethodHandle heightmapLevels = null;
            MethodHandle getComplexWaterHeight = null;
            MethodHandle levelsWater = null;
            MethodHandle levelsUnit = null;
            MethodHandle getCellHeight = null;
            MethodHandle getCellWaterTable = null;
            MethodHandle setCellWaterTable = null;
            MethodHandle getCellGlobalScale = null;
            MethodHandle getCellSizeMod = null;
            MethodHandle getCellTerrain = null;
            MethodHandle setCellTerrain = null;
            MethodHandle getCellRiverWaterLevel = null;
            MethodHandle setCellRiverWaterLevel = null;
            MethodHandle getCellErosionMask = null;
            MethodHandle setCellErosionMask = null;
            MethodHandle getCellMoisture = null;
            MethodHandle setCellMoisture = null;

            try {
                MethodHandles.Lookup lookup = MethodHandles.publicLookup();
                Class<?> heightmapClass = Class.forName("etcodehome.freeterraforged.world.worldgen.cell.heightmap.Heightmap");
                Class<?> levelsClass = Class.forName("etcodehome.freeterraforged.world.worldgen.cell.heightmap.Levels");
                Class<?> cellClass = Class.forName("etcodehome.freeterraforged.world.worldgen.cell.Cell");
                Class<?> terrainClass = Class.forName("etcodehome.freeterraforged.world.worldgen.cell.terrain.Terrain");
                Class<?> hydrologyClass = Class.forName("etcodehome.freeterraforged.world.worldgen.cell.rivermap.ContinentalHydrology");

                heightmapLevels = lookup.findVirtual(heightmapClass, "levels", MethodType.methodType(levelsClass))
                        .asType(MethodType.methodType(Object.class, Object.class));
                getComplexWaterHeight = lookup.findStatic(
                        hydrologyClass,
                        "getComplexWaterHeight",
                        MethodType.methodType(float.class, float.class, float.class, float.class)
                );

                levelsWater = lookup.findGetter(levelsClass, "water", float.class)
                        .asType(MethodType.methodType(float.class, Object.class));
                levelsUnit = lookup.findGetter(levelsClass, "unit", float.class)
                        .asType(MethodType.methodType(float.class, Object.class));

                getCellHeight = lookup.findGetter(cellClass, "height", float.class)
                        .asType(MethodType.methodType(float.class, Object.class));
                getCellWaterTable = lookup.findGetter(cellClass, "waterTable", float.class)
                        .asType(MethodType.methodType(float.class, Object.class));
                setCellWaterTable = lookup.findSetter(cellClass, "waterTable", float.class)
                        .asType(MethodType.methodType(void.class, Object.class, float.class));
                getCellGlobalScale = lookup.findGetter(cellClass, "globalContinentScale", float.class)
                        .asType(MethodType.methodType(float.class, Object.class));
                getCellSizeMod = lookup.findGetter(cellClass, "continentSizeModifier", float.class)
                        .asType(MethodType.methodType(float.class, Object.class));
                getCellTerrain = lookup.findGetter(cellClass, "terrain", terrainClass)
                        .asType(MethodType.methodType(Object.class, Object.class));
                setCellTerrain = lookup.findSetter(cellClass, "terrain", terrainClass)
                        .asType(MethodType.methodType(void.class, Object.class, Object.class));
                getCellRiverWaterLevel = lookup.findGetter(cellClass, "riverWaterLevel", float.class)
                        .asType(MethodType.methodType(float.class, Object.class));
                setCellRiverWaterLevel = lookup.findSetter(cellClass, "riverWaterLevel", float.class)
                        .asType(MethodType.methodType(void.class, Object.class, float.class));
                getCellErosionMask = lookup.findGetter(cellClass, "erosionMask", boolean.class)
                        .asType(MethodType.methodType(boolean.class, Object.class));
                setCellErosionMask = lookup.findSetter(cellClass, "erosionMask", boolean.class)
                        .asType(MethodType.methodType(void.class, Object.class, boolean.class));
                getCellMoisture = lookup.findGetter(cellClass, "moisture", float.class)
                        .asType(MethodType.methodType(float.class, Object.class));
                setCellMoisture = lookup.findSetter(cellClass, "moisture", float.class)
                        .asType(MethodType.methodType(void.class, Object.class, float.class));

                available = true;
            } catch (Throwable t) {
                LeakPatches.LOGGER.warn("Failed to bind FreeTerraForged uplift river fix handles", t);
            }

            AVAILABLE = available;
            HEIGHTMAP_LEVELS = heightmapLevels;
            GET_COMPLEX_WATER_HEIGHT = getComplexWaterHeight;
            LEVELS_WATER = levelsWater;
            LEVELS_UNIT = levelsUnit;
            GET_CELL_HEIGHT = getCellHeight;
            GET_CELL_WATER_TABLE = getCellWaterTable;
            SET_CELL_WATER_TABLE = setCellWaterTable;
            GET_CELL_GLOBAL_CONTINENT_SCALE = getCellGlobalScale;
            GET_CELL_CONTINENT_SIZE_MODIFIER = getCellSizeMod;
            GET_CELL_TERRAIN = getCellTerrain;
            SET_CELL_TERRAIN = setCellTerrain;
            GET_CELL_RIVER_WATER_LEVEL = getCellRiverWaterLevel;
            SET_CELL_RIVER_WATER_LEVEL = setCellRiverWaterLevel;
            GET_CELL_EROSION_MASK = getCellErosionMask;
            SET_CELL_EROSION_MASK = setCellErosionMask;
            GET_CELL_MOISTURE = getCellMoisture;
            SET_CELL_MOISTURE = setCellMoisture;
        }
    }

    private static final class PreCarveState {
        float height;
        Object terrain;
        float riverWaterLevel;
        boolean erosionMask;
        float moisture;
        int depth;
    }

    /**
     * Clamps {@code cell.waterTable} after terrain generation so the target water level cannot
     * exceed the surrounding uncarved terrain height (preventing elevated stone-walled rivers).
     */
    public static void clampWaterTableToTerrain(Object heightmap, Object cell) {
        if (!Bindings.AVAILABLE || heightmap == null || cell == null) {
            return;
        }
        try {
            float waterTable = (float) Bindings.GET_CELL_WATER_TABLE.invokeExact(cell);
            if (waterTable <= 0.0F) {
                return;
            }

            float globalScale = (float) Bindings.GET_CELL_GLOBAL_CONTINENT_SCALE.invokeExact(cell);
            float sizeMod = (float) Bindings.GET_CELL_CONTINENT_SIZE_MODIFIER.invokeExact(cell);
            if (globalScale <= 0.0F || sizeMod <= 0.0F) {
                return;
            }

            Object levels = Bindings.HEIGHTMAP_LEVELS.invokeExact(heightmap);
            float levelsWater = (float) Bindings.LEVELS_WATER.invokeExact(levels);
            float levelsUnit = (float) Bindings.LEVELS_UNIT.invokeExact(levels);
            float cellHeight = (float) Bindings.GET_CELL_HEIGHT.invokeExact(cell);

            float rawUplift = (float) Bindings.GET_COMPLEX_WATER_HEIGHT.invokeExact(waterTable, globalScale, sizeMod);
            float rawWaterLevel = levelsWater + rawUplift;
            float maxAllowedWater = Math.max(levelsWater, cellHeight - levelsUnit);
            if (rawWaterLevel <= maxAllowedWater) {
                return;
            }

            float clampedWaterTable = solveCappedWaterTable(
                    waterTable, globalScale, sizeMod, levelsWater, maxAllowedWater
            );
            Bindings.SET_CELL_WATER_TABLE.invokeExact(cell, clampedWaterTable);
        } catch (Throwable t) {
            LeakPatches.LOGGER.debug("Error clamping FTF cell waterTable", t);
        }
    }

    private static float solveCappedWaterTable(
            float originalWaterTable,
            float globalScale,
            float sizeMod,
            float levelsWater,
            float maxAllowedWater
    ) throws Throwable {
        if (maxAllowedWater <= levelsWater) {
            return 0.0F;
        }
        // ContinentalHydrology.getComplexWaterHeight is monotonically non-decreasing in waterTable.
        float lo = 0.0F;
        float hi = originalWaterTable;
        for (int i = 0; i < BINARY_SEARCH_ITERATIONS; i++) {
            float mid = 0.5F * (lo + hi);
            float candidateWater = levelsWater
                    + (float) Bindings.GET_COMPLEX_WATER_HEIGHT.invokeExact(mid, globalScale, sizeMod);
            if (candidateWater <= maxAllowedWater) {
                lo = mid;
            } else {
                hi = mid;
            }
        }
        return lo;
    }

    public static void capturePreCarveState(Object cell) {
        if (!Bindings.AVAILABLE || cell == null) {
            return;
        }
        PreCarveState state = PRE_CARVE_STATE.get();
        if (state.depth++ == 0) {
            try {
                state.height = (float) Bindings.GET_CELL_HEIGHT.invokeExact(cell);
                state.terrain = Bindings.GET_CELL_TERRAIN.invokeExact(cell);
                state.riverWaterLevel = (float) Bindings.GET_CELL_RIVER_WATER_LEVEL.invokeExact(cell);
                state.erosionMask = (boolean) Bindings.GET_CELL_EROSION_MASK.invokeExact(cell);
                state.moisture = (float) Bindings.GET_CELL_MOISTURE.invokeExact(cell);
            } catch (Throwable t) {
                state.depth = 0;
                state.terrain = null;
            }
        }
    }

    /**
     * Undoes premature river tagging if {@code UpliftRiverCarver.carve} did not actually lower
     * {@code cell.height} (e.g. submerged ocean floor where {@code bedHeight >= cell.height}).
     */
    public static void restoreTagIfUncarved(Object cell) {
        if (!Bindings.AVAILABLE || cell == null) {
            return;
        }
        PreCarveState state = PRE_CARVE_STATE.get();
        if (state.depth <= 0) {
            return;
        }
        if (--state.depth == 0) {
            try {
                float postHeight = (float) Bindings.GET_CELL_HEIGHT.invokeExact(cell);
                if (postHeight >= state.height) {
                    Bindings.SET_CELL_TERRAIN.invokeExact(cell, state.terrain);
                    Bindings.SET_CELL_RIVER_WATER_LEVEL.invokeExact(cell, state.riverWaterLevel);
                    Bindings.SET_CELL_EROSION_MASK.invokeExact(cell, state.erosionMask);
                    Bindings.SET_CELL_MOISTURE.invokeExact(cell, state.moisture);
                }
            } catch (Throwable t) {
                LeakPatches.LOGGER.debug("Error restoring FTF uncarved river tag", t);
            } finally {
                state.terrain = null;
            }
        }
    }
}
