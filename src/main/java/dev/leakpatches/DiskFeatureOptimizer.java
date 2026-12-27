package dev.leakpatches;

import java.lang.reflect.Field;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.SectionPos;
import net.minecraft.core.Vec3i;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate;
import net.minecraft.world.level.levelgen.blockpredicates.HasSturdyFacePredicate;
import net.minecraft.world.level.levelgen.blockpredicates.InsideWorldBoundsPredicate;
import net.minecraft.world.level.levelgen.blockpredicates.MatchingBlockTagPredicate;
import net.minecraft.world.level.levelgen.blockpredicates.SolidPredicate;
import net.minecraft.world.level.levelgen.blockpredicates.StateTestingPredicate;
import net.minecraft.world.level.levelgen.blockpredicates.WouldSurvivePredicate;
import net.minecraft.world.level.levelgen.feature.configurations.DiskConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.levelgen.feature.stateproviders.RuleBasedBlockStateProvider;
import net.minecraft.world.level.material.Fluid;

/**
 * Compiles vanilla {@link BlockPredicate} trees on {@link DiskConfiguration} into flat switchable
 * nodes evaluated against a per-column {@link ColumnStateCache} backed directly by the column's
 * {@link ChunkAccess} sections.
 *
 * <p>Eliminates megamorphic {@code BlockPredicate.test} interface dispatch ({@code itable stub}),
 * {@code ImmutableList.iterator()} allocations, {@code BlockPos.offset} allocations, and repeated
 * {@code WorldGenRegion.getBlockState} lookups inside {@code DiskFeature.placeColumn}.
 */
public final class DiskFeatureOptimizer {
    private DiskFeatureOptimizer() {}

    private static final int OP_TRUE = 0;
    private static final int OP_ALL_OF = 1;
    private static final int OP_ANY_OF = 2;
    private static final int OP_NOT = 3;
    private static final int OP_MATCH_SINGLE_BLOCK = 4;
    private static final int OP_MATCH_SMALL_BLOCKS = 5;
    private static final int OP_MATCH_BLOCK_HOLDER_SET = 6;
    private static final int OP_MATCH_BLOCK_TAG = 7;
    private static final int OP_MATCH_SINGLE_FLUID = 8;
    private static final int OP_MATCH_SMALL_FLUIDS = 9;
    private static final int OP_MATCH_FLUID_HOLDER_SET = 10;
    private static final int OP_REPLACEABLE = 11;
    private static final int OP_SOLID = 12;
    private static final int OP_INSIDE_BOUNDS = 13;
    private static final int OP_HAS_STURDY_FACE = 14;
    private static final int OP_WOULD_SURVIVE = 15;
    private static final int OP_FALLBACK = 16;

    private static final int SMALL_SET_LIMIT = 8;
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final BlockState VOID_AIR = Blocks.VOID_AIR.defaultBlockState();
    private static final AtomicBoolean LOGGED_REFLECT_FAILURE = new AtomicBoolean();
    private static final ThreadLocal<ColumnStateCache> COLUMN_CACHE =
            ThreadLocal.withInitial(ColumnStateCache::new);
    private static final ThreadLocal<ConfigEntry> LAST_CONFIG = new ThreadLocal<>();
    private static volatile ConfigEntry[] CONFIG_CACHE = new ConfigEntry[0];

    private static final Class<?> CLS_COMBINING =
            tryLoadClass("net.minecraft.world.level.levelgen.blockpredicates.CombiningPredicate");
    private static final Class<?> CLS_ALL_OF =
            tryLoadClass("net.minecraft.world.level.levelgen.blockpredicates.AllOfPredicate");
    private static final Class<?> CLS_ANY_OF =
            tryLoadClass("net.minecraft.world.level.levelgen.blockpredicates.AnyOfPredicate");
    private static final Class<?> CLS_NOT =
            tryLoadClass("net.minecraft.world.level.levelgen.blockpredicates.NotPredicate");
    private static final Class<?> CLS_TRUE =
            tryLoadClass("net.minecraft.world.level.levelgen.blockpredicates.TrueBlockPredicate");
    private static final Class<?> CLS_MATCH_BLOCKS =
            tryLoadClass("net.minecraft.world.level.levelgen.blockpredicates.MatchingBlocksPredicate");
    private static final Class<?> CLS_MATCH_FLUIDS =
            tryLoadClass("net.minecraft.world.level.levelgen.blockpredicates.MatchingFluidsPredicate");
    private static final Class<?> CLS_REPLACEABLE =
            tryLoadClass("net.minecraft.world.level.levelgen.blockpredicates.ReplaceablePredicate");

    private static final Field F_COMBINING_PREDICATES = findField(CLS_COMBINING, "f_190453_", "predicates");
    private static final Field F_NOT_PREDICATE = findField(CLS_NOT, "f_190506_", "predicate");
    private static final Field F_STATE_OFFSET =
            findField(StateTestingPredicate.class, "f_190539_", "offset");
    private static final Field F_MATCH_BLOCKS_SET = findField(CLS_MATCH_BLOCKS, "f_190480_", "blocks");
    private static final Field F_MATCH_TAG =
            findField(MatchingBlockTagPredicate.class, "f_198335_", "tag");
    private static final Field F_MATCH_FLUIDS_SET = findField(CLS_MATCH_FLUIDS, "f_190493_", "fluids");
    private static final Field F_STURDY_OFFSET =
            findField(HasSturdyFacePredicate.class, "f_198316_", "offset");
    private static final Field F_STURDY_DIR =
            findField(HasSturdyFacePredicate.class, "f_198317_", "direction");
    private static final Field F_SURVIVE_OFFSET =
            findField(WouldSurvivePredicate.class, "f_190566_", "offset");
    private static final Field F_SURVIVE_STATE =
            findField(WouldSurvivePredicate.class, "f_190567_", "state");
    private static final Field F_BOUNDS_OFFSET =
            findField(InsideWorldBoundsPredicate.class, "f_190464_", "offset");

    public static CompiledDisk compile(DiskConfiguration config) {
        RuleBasedBlockStateProvider provider = config.stateProvider();
        List<RuleBasedBlockStateProvider.Rule> rules = provider.rules();
        CompiledRule[] compiledRules = new CompiledRule[rules.size()];
        for (int i = 0; i < rules.size(); i++) {
            RuleBasedBlockStateProvider.Rule rule = rules.get(i);
            compiledRules[i] = new CompiledRule(compileNode(rule.ifTrue()), rule.then());
        }
        return new CompiledDisk(compileNode(config.target()), compiledRules, provider.fallback());
    }

    public interface FeatureAccessor {
        void leakpatches$markAbove(WorldGenLevel level, BlockPos pos);
    }

    public static boolean placeColumn(
            DiskConfiguration config,
            WorldGenLevel level,
            RandomSource random,
            int maxY,
            int minY,
            BlockPos.MutableBlockPos pos,
            FeatureAccessor feature) {
        if (maxY <= minY) {
            return false;
        }
        CompiledDisk compiled = getCompiled(config);
        ColumnStateCache cache = COLUMN_CACHE.get();
        int x = pos.getX();
        int z = pos.getZ();
        cache.reset(level, x, z, minY, maxY);

        try {
            boolean placed = false;
            Node target = compiled.target;
            CompiledRule[] rules = compiled.rules;
            BlockStateProvider fallback = compiled.fallback;
            for (int y = maxY; y > minY; --y) {
                pos.setY(y);
                if (eval(target, cache, x, y, z)) {
                    BlockState placedState = evalProvider(rules, fallback, cache, random, pos, x, y, z);
                    level.setBlock(pos, placedState, 2);
                    cache.putZeroOffset(y, placedState);
                    feature.leakpatches$markAbove(level, pos);
                    placed = true;
                }
            }
            return placed;
        } finally {
            cache.clear();
        }
    }

    private static CompiledDisk getCompiled(DiskConfiguration config) {
        ConfigEntry last = LAST_CONFIG.get();
        if (last != null && last.config == config) {
            return last.compiled;
        }
        ConfigEntry[] entries = CONFIG_CACHE;
        for (int i = 0; i < entries.length; i++) {
            ConfigEntry e = entries[i];
            if (e.config == config) {
                LAST_CONFIG.set(e);
                return e.compiled;
            }
        }
        return registerCompiled(config);
    }

    private static synchronized CompiledDisk registerCompiled(DiskConfiguration config) {
        ConfigEntry[] entries = CONFIG_CACHE;
        for (int i = 0; i < entries.length; i++) {
            ConfigEntry e = entries[i];
            if (e.config == config) {
                LAST_CONFIG.set(e);
                return e.compiled;
            }
        }
        CompiledDisk compiled = compile(config);
        ConfigEntry created = new ConfigEntry(config, compiled);
        if (entries.length >= 256) {
            LAST_CONFIG.set(created);
            return compiled;
        }
        ConfigEntry[] next = java.util.Arrays.copyOf(entries, entries.length + 1);
        next[entries.length] = created;
        CONFIG_CACHE = next;
        LAST_CONFIG.set(created);
        return compiled;
    }

    private static final class ConfigEntry {
        final DiskConfiguration config;
        final CompiledDisk compiled;

        ConfigEntry(DiskConfiguration config, CompiledDisk compiled) {
            this.config = config;
            this.compiled = compiled;
        }
    }

    private static BlockState evalProvider(
            CompiledRule[] rules,
            BlockStateProvider fallback,
            ColumnStateCache cache,
            RandomSource random,
            BlockPos pos,
            int x,
            int y,
            int z) {
        for (int i = 0; i < rules.length; i++) {
            CompiledRule rule = rules[i];
            if (eval(rule.condition, cache, x, y, z)) {
                return rule.then.getState(random, pos);
            }
        }
        return fallback.getState(random, pos);
    }

    private static boolean eval(Node node, ColumnStateCache cache, int x, int y, int z) {
        switch (node.op) {
            case OP_TRUE:
                return true;
            case OP_ALL_OF: {
                Node[] children = node.children;
                for (int i = 0; i < children.length; i++) {
                    if (!eval(children[i], cache, x, y, z)) {
                        return false;
                    }
                }
                return true;
            }
            case OP_ANY_OF: {
                Node[] children = node.children;
                for (int i = 0; i < children.length; i++) {
                    if (eval(children[i], cache, x, y, z)) {
                        return true;
                    }
                }
                return false;
            }
            case OP_NOT:
                return !eval(node.child, cache, x, y, z);
            case OP_MATCH_SINGLE_BLOCK:
                return cache.getState(node.dx, y, node.dy, node.dz).getBlock() == node.block0;
            case OP_MATCH_SMALL_BLOCKS: {
                Block b = cache.getState(node.dx, y, node.dy, node.dz).getBlock();
                Block[] blocks = node.blocks;
                for (int i = 0; i < blocks.length; i++) {
                    if (b == blocks[i]) {
                        return true;
                    }
                }
                return false;
            }
            case OP_MATCH_BLOCK_HOLDER_SET:
                return cache.getState(node.dx, y, node.dy, node.dz).is(node.blockSet);
            case OP_MATCH_BLOCK_TAG:
                return cache.getState(node.dx, y, node.dy, node.dz).is(node.blockTag);
            case OP_MATCH_SINGLE_FLUID:
                return cache.getState(node.dx, y, node.dy, node.dz).getFluidState().getType() == node.fluid0;
            case OP_MATCH_SMALL_FLUIDS: {
                Fluid f = cache.getState(node.dx, y, node.dy, node.dz).getFluidState().getType();
                Fluid[] fluids = node.fluids;
                for (int i = 0; i < fluids.length; i++) {
                    if (f == fluids[i]) {
                        return true;
                    }
                }
                return false;
            }
            case OP_MATCH_FLUID_HOLDER_SET:
                return cache.getState(node.dx, y, node.dy, node.dz).getFluidState().is(node.fluidSet);
            case OP_REPLACEABLE:
                return cache.getState(node.dx, y, node.dy, node.dz).canBeReplaced();
            case OP_SOLID:
                @SuppressWarnings("deprecation")
                boolean solid = cache.getState(node.dx, y, node.dy, node.dz).isSolid();
                return solid;
            case OP_INSIDE_BOUNDS:
                return !cache.chunk.isOutsideBuildHeight(y + node.dy);
            case OP_HAS_STURDY_FACE: {
                BlockPos targetPos = cache.setScratch(x + node.dx, y + node.dy, z + node.dz);
                return cache.getState(node.dx, y, node.dy, node.dz)
                        .isFaceSturdy(cache.level, targetPos, node.direction);
            }
            case OP_WOULD_SURVIVE: {
                BlockPos targetPos = cache.setScratch(x + node.dx, y + node.dy, z + node.dz);
                return node.blockState.canSurvive(cache.level, targetPos);
            }
            default: {
                BlockPos targetPos = cache.setScratch(x, y, z);
                return node.fallback.test(cache.level, targetPos);
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static Node compileNode(BlockPredicate pred) {
        if (pred == null) {
            return Node.TRUE_NODE;
        }
        try {
            Class<?> cls = pred.getClass();
            if (cls == CLS_TRUE) {
                return Node.TRUE_NODE;
            }
            if ((cls == CLS_ALL_OF || cls == CLS_ANY_OF) && F_COMBINING_PREDICATES != null) {
                List<BlockPredicate> list = (List<BlockPredicate>) F_COMBINING_PREDICATES.get(pred);
                Node[] children = new Node[list.size()];
                for (int i = 0; i < list.size(); i++) {
                    children[i] = compileNode(list.get(i));
                }
                int op = (cls == CLS_ALL_OF) ? OP_ALL_OF : OP_ANY_OF;
                return Node.combining(op, children);
            }
            if (cls == CLS_NOT && F_NOT_PREDICATE != null) {
                BlockPredicate inner = (BlockPredicate) F_NOT_PREDICATE.get(pred);
                return Node.not(compileNode(inner));
            }
            if (cls == CLS_MATCH_BLOCKS && F_STATE_OFFSET != null && F_MATCH_BLOCKS_SET != null) {
                Vec3i offset = (Vec3i) F_STATE_OFFSET.get(pred);
                HolderSet<Block> set = (HolderSet<Block>) F_MATCH_BLOCKS_SET.get(pred);
                if (set instanceof HolderSet.Direct<Block> direct && direct.size() <= SMALL_SET_LIMIT) {
                    Block[] blocks = new Block[direct.size()];
                    for (int i = 0; i < blocks.length; i++) {
                        blocks[i] = direct.get(i).value();
                    }
                    if (blocks.length == 1) {
                        return Node.singleBlock(offset, blocks[0]);
                    }
                    return Node.smallBlocks(offset, blocks);
                }
                return Node.blockHolderSet(offset, set);
            }
            if (pred instanceof MatchingBlockTagPredicate && F_STATE_OFFSET != null && F_MATCH_TAG != null) {
                Vec3i offset = (Vec3i) F_STATE_OFFSET.get(pred);
                TagKey<Block> tag = (TagKey<Block>) F_MATCH_TAG.get(pred);
                return Node.blockTag(offset, tag);
            }
            if (cls == CLS_MATCH_FLUIDS && F_STATE_OFFSET != null && F_MATCH_FLUIDS_SET != null) {
                Vec3i offset = (Vec3i) F_STATE_OFFSET.get(pred);
                HolderSet<Fluid> set = (HolderSet<Fluid>) F_MATCH_FLUIDS_SET.get(pred);
                if (set instanceof HolderSet.Direct<Fluid> direct && direct.size() <= SMALL_SET_LIMIT) {
                    Fluid[] fluids = new Fluid[direct.size()];
                    for (int i = 0; i < fluids.length; i++) {
                        fluids[i] = direct.get(i).value();
                    }
                    if (fluids.length == 1) {
                        return Node.singleFluid(offset, fluids[0]);
                    }
                    return Node.smallFluids(offset, fluids);
                }
                return Node.fluidHolderSet(offset, set);
            }
            if (cls == CLS_REPLACEABLE && F_STATE_OFFSET != null) {
                return Node.simpleOffset(OP_REPLACEABLE, (Vec3i) F_STATE_OFFSET.get(pred));
            }
            if (pred instanceof SolidPredicate && F_STATE_OFFSET != null) {
                return Node.simpleOffset(OP_SOLID, (Vec3i) F_STATE_OFFSET.get(pred));
            }
            if (pred instanceof InsideWorldBoundsPredicate && F_BOUNDS_OFFSET != null) {
                return Node.simpleOffset(OP_INSIDE_BOUNDS, (Vec3i) F_BOUNDS_OFFSET.get(pred));
            }
            if (pred instanceof HasSturdyFacePredicate && F_STURDY_OFFSET != null && F_STURDY_DIR != null) {
                return Node.sturdyFace(
                        (Vec3i) F_STURDY_OFFSET.get(pred), (Direction) F_STURDY_DIR.get(pred));
            }
            if (pred instanceof WouldSurvivePredicate && F_SURVIVE_OFFSET != null && F_SURVIVE_STATE != null) {
                return Node.wouldSurvive(
                        (Vec3i) F_SURVIVE_OFFSET.get(pred), (BlockState) F_SURVIVE_STATE.get(pred));
            }
        } catch (Throwable t) {
            if (LOGGED_REFLECT_FAILURE.compareAndSet(false, true)) {
                LeakPatches.LOGGER.warn("Failed compiling BlockPredicate {}; using vanilla fallback", pred.getClass(), t);
            }
        }
        return Node.fallback(pred);
    }

    private static Class<?> tryLoadClass(String name) {
        try {
            return Class.forName(name, false, DiskFeatureOptimizer.class.getClassLoader());
        } catch (Throwable t) {
            return null;
        }
    }

    private static Field findField(Class<?> owner, String srgName, String devName) {
        if (owner == null) return null;
        for (String name : new String[]{srgName, devName}) {
            try {
                return Reflect.field(owner, name);
            } catch (NoSuchFieldException ignored) {
            }
        }
        return null;
    }

    public static final class CompiledDisk {
        final Node target;
        final CompiledRule[] rules;
        final BlockStateProvider fallback;

        CompiledDisk(Node target, CompiledRule[] rules, BlockStateProvider fallback) {
            this.target = target;
            this.rules = rules;
            this.fallback = fallback;
        }
    }

    private static final class CompiledRule {
        final Node condition;
        final BlockStateProvider then;

        CompiledRule(Node condition, BlockStateProvider then) {
            this.condition = condition;
            this.then = then;
        }
    }

    private static final class Node {
        static final Node TRUE_NODE = new Node(OP_TRUE, 0, 0, 0);

        final int op;
        final int dx;
        final int dy;
        final int dz;
        Node[] children;
        Node child;
        Block block0;
        Block[] blocks;
        HolderSet<Block> blockSet;
        TagKey<Block> blockTag;
        Fluid fluid0;
        Fluid[] fluids;
        HolderSet<Fluid> fluidSet;
        Direction direction;
        BlockState blockState;
        BlockPredicate fallback;

        private Node(int op, int dx, int dy, int dz) {
            this.op = op;
            this.dx = dx;
            this.dy = dy;
            this.dz = dz;
        }

        static Node combining(int op, Node[] children) {
            Node n = new Node(op, 0, 0, 0);
            n.children = children;
            return n;
        }

        static Node not(Node child) {
            Node n = new Node(OP_NOT, 0, 0, 0);
            n.child = child;
            return n;
        }

        static Node singleBlock(Vec3i off, Block b) {
            Node n = new Node(OP_MATCH_SINGLE_BLOCK, off.getX(), off.getY(), off.getZ());
            n.block0 = b;
            return n;
        }

        static Node smallBlocks(Vec3i off, Block[] blocks) {
            Node n = new Node(OP_MATCH_SMALL_BLOCKS, off.getX(), off.getY(), off.getZ());
            n.blocks = blocks;
            return n;
        }

        static Node blockHolderSet(Vec3i off, HolderSet<Block> set) {
            Node n = new Node(OP_MATCH_BLOCK_HOLDER_SET, off.getX(), off.getY(), off.getZ());
            n.blockSet = set;
            return n;
        }

        static Node blockTag(Vec3i off, TagKey<Block> tag) {
            Node n = new Node(OP_MATCH_BLOCK_TAG, off.getX(), off.getY(), off.getZ());
            n.blockTag = tag;
            return n;
        }

        static Node singleFluid(Vec3i off, Fluid f) {
            Node n = new Node(OP_MATCH_SINGLE_FLUID, off.getX(), off.getY(), off.getZ());
            n.fluid0 = f;
            return n;
        }

        static Node smallFluids(Vec3i off, Fluid[] fluids) {
            Node n = new Node(OP_MATCH_SMALL_FLUIDS, off.getX(), off.getY(), off.getZ());
            n.fluids = fluids;
            return n;
        }

        static Node fluidHolderSet(Vec3i off, HolderSet<Fluid> set) {
            Node n = new Node(OP_MATCH_FLUID_HOLDER_SET, off.getX(), off.getY(), off.getZ());
            n.fluidSet = set;
            return n;
        }

        static Node simpleOffset(int op, Vec3i off) {
            return new Node(op, off.getX(), off.getY(), off.getZ());
        }

        static Node sturdyFace(Vec3i off, Direction dir) {
            Node n = new Node(OP_HAS_STURDY_FACE, off.getX(), off.getY(), off.getZ());
            n.direction = dir;
            return n;
        }

        static Node wouldSurvive(Vec3i off, BlockState state) {
            Node n = new Node(OP_WOULD_SURVIVE, off.getX(), off.getY(), off.getZ());
            n.blockState = state;
            return n;
        }

        static Node fallback(BlockPredicate pred) {
            Node n = new Node(OP_FALLBACK, 0, 0, 0);
            n.fallback = pred;
            return n;
        }
    }

    private static final class ColumnStateCache {
        private static final int INITIAL_CAP = 64;
        private BlockState[] states = new BlockState[INITIAL_CAP];
        private int[] stamps = new int[INITIAL_CAP];
        private int stamp;
        private int baseY;
        private int span;

        WorldGenLevel level;
        ChunkAccess chunk;
        private LevelChunkSection[] sections;
        private int x;
        private int z;
        private int lx;
        private int lz;
        private final BlockPos.MutableBlockPos scratch = new BlockPos.MutableBlockPos();

        void reset(WorldGenLevel level, int x, int z, int minY, int maxY) {
            this.level = level;
            this.x = x;
            this.z = z;
            this.lx = x & 15;
            this.lz = z & 15;
            this.chunk = level.getChunk(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z));
            this.sections = this.chunk.getSections();

            int low = Math.min(minY, maxY) - 16;
            int high = Math.max(minY, maxY) + 16;
            int needed = (high - low) + 1;
            if (needed > this.states.length) {
                int cap = Math.max(needed, this.states.length << 1);
                this.states = new BlockState[cap];
                this.stamps = new int[cap];
                this.stamp = 0;
            }
            this.baseY = low;
            this.span = needed;
            if (++this.stamp == Integer.MAX_VALUE) {
                java.util.Arrays.fill(this.stamps, 0);
                this.stamp = 1;
            }
        }

        void clear() {
            this.level = null;
            this.chunk = null;
            this.sections = null;
        }

        BlockPos setScratch(int x, int y, int z) {
            return this.scratch.set(x, y, z);
        }

        void putZeroOffset(int y, BlockState state) {
            int idx = y - this.baseY;
            if (idx >= 0 && idx < this.span) {
                this.states[idx] = state;
                this.stamps[idx] = this.stamp;
            }
        }

        BlockState getState(int dx, int y, int dy, int dz) {
            if (dx == 0 && dz == 0) {
                int qy = y + dy;
                int idx = qy - this.baseY;
                if (idx >= 0 && idx < this.span && this.stamps[idx] == this.stamp) {
                    return this.states[idx];
                }
                BlockState state = readFromColumnChunk(qy);
                if (idx >= 0 && idx < this.span) {
                    this.states[idx] = state;
                    this.stamps[idx] = this.stamp;
                }
                return state;
            }
            this.scratch.set(this.x + dx, y + dy, this.z + dz);
            return this.level.getBlockState(this.scratch);
        }

        private BlockState readFromColumnChunk(int y) {
            if (this.chunk.isOutsideBuildHeight(y)) {
                return VOID_AIR;
            }
            int secIdx = this.chunk.getSectionIndex(y);
            if (secIdx < 0 || secIdx >= this.sections.length) {
                return AIR;
            }
            LevelChunkSection section = this.sections[secIdx];
            if (section == null || section.hasOnlyAir()) {
                return AIR;
            }
            return section.getBlockState(this.lx, y & 15, this.lz);
        }
    }
}
