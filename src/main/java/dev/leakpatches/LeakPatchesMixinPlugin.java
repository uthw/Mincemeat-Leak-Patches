package dev.leakpatches;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import net.minecraftforge.fml.loading.LoadingModList;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.IincInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.spongepowered.asm.mixin.transformer.IMixinTransformer;
import org.spongepowered.asm.mixin.transformer.ext.IExtension;
import org.spongepowered.asm.mixin.transformer.ext.IExtensionRegistry;
import org.spongepowered.asm.mixin.transformer.ext.ITargetClassContext;

public final class LeakPatchesMixinPlugin implements IMixinConfigPlugin {
    private static final Logger LOGGER = LoggerFactory.getLogger("leakpatches");
    private static final String COLD_SWEAT_ON_BLOCK_UPDATE_DESC =
            "(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;"
                    + "Lnet/minecraft/world/level/block/state/BlockState;"
                    + "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V";
    private static final String THREAD_UTIL_INTERNAL =
            "forge/fun/qu_an/minecraft/asyncparticles/client/util/ThreadUtil";
    private static final String BMC_PRE_GET_ITEM_DESC =
            "(Lnet/minecraft/world/entity/EquipmentSlot;"
                    + "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;)V";
    private static final String AC_COLLIDE_DESC =
            "(Lnet/minecraft/world/phys/Vec3;"
                    + "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;)V";
    private static volatile boolean asyncParticlesExtRegistered;
    private static volatile boolean hotPatchExtRegistered;

    @Override public void onLoad(String mixinPackage) {}
    @Override public String getRefMapperConfig() { return null; }

    @Override
    public boolean shouldApplyMixin(String target, String mixin) {
        if (!hotPatchExtRegistered) {
            registerHotPatchExtension();
        }
        if (mixin.endsWith(".BlueprintTreeFeatureMixin")
                || mixin.endsWith(".BlueprintModdedBiomeSourceMixin")
                || mixin.endsWith(".BlueprintSurfaceRulesSequenceRuleMixin")) {
            return hasMod("blueprint");
        }
        if (mixin.endsWith(".ColdSweatBlockTempModifierMixin")
                || mixin.endsWith(".ColdSweatHearthBlockEntityMixin")
                || mixin.endsWith(".ColdSweatRegisterModelsMixin")
                || mixin.endsWith(".ServerLevelColdSweatMixin")) {
            return hasMod("cold_sweat");
        }
        if (mixin.endsWith(".EnvironmentalSlabfishBucketOverridesMixin")) return hasMod("environmental");
        if (mixin.endsWith(".AtmosphericTetraBucketOverridesMixin")) return hasMod("atmospheric");
        if (mixin.endsWith(".IrisFlwProgramsMixin")
                || mixin.endsWith(".IrisRenderingPipelineMixin")
                || mixin.endsWith(".IrisWorldInfoUniformsMixin")
                || mixin.endsWith(".IrisDhCompatInternalMixin")
                || mixin.endsWith(".IrisJcppProcessorMixin")
                || mixin.endsWith(".IrisAtlasPBRLoaderMixin")
                || mixin.endsWith(".IrisTransformPatcherVersionMixin")) {
            return hasMod("oculus");
        }
        if (mixin.endsWith(".SupplementariesTextUtilsMixin")) return hasMod("supplementaries");
        if (mixin.endsWith(".SwayingGardenIrisAttachMixin")) return hasMod("swaying_garden");
        if (mixin.endsWith(".IrisAdditionsRealtimeSettingsMixin")
                || mixin.endsWith(".IrisAdditionsDirectiveScanMixin")) {
            return hasMod("iris_additions");
        }
        if (mixin.endsWith(".InlineMatchCacherMixin")) return hasMod("inline");
        if (mixin.endsWith(".BountifulExtMiscMixin")
                || mixin.endsWith(".BountifulBoardBlockEntityMixin")) {
            return hasMod("bountiful");
        }
        if (mixin.endsWith(".LevelChunkSectionAsyncParticlesMixin")) {
            return hasMod("asyncparticles");
        }
        if (mixin.endsWith(".CavernsRatMixin")) return hasMod("caverns_and_chasms");
        if (mixin.endsWith(".AlexsMobsFlyGoalMixin")) return hasMod("alexsmobs");
        if (mixin.endsWith(".AlexsCavesMovingBlockEntityMixin")
                || mixin.endsWith(".AlexsCavesMagnetUtilMixin")) {
            return hasMod("alexscaves");
        }
        if (mixin.endsWith(".BetterMobCombatGeckolibHelperMixin")) {
            return hasMod("bettermobcombat") && hasMod("geckolib");
        }
        if (mixin.endsWith(".GalosphereBiomeReagentHandlerMixin")) return hasMod("galosphere");
        if (mixin.endsWith(".LodestoneBlockHelperMixin")) return hasMod("lodestone");
        if (mixin.endsWith(".DhAbstractChunkyAccessorMixin")) {
            return hasMod("distanthorizons") && hasMod("chunky");
        }
        if (mixin.endsWith(".DhAbstractLodRequestStateMixin")
                || mixin.endsWith(".DhChunkUpdateQueueManagerMixin")) {
            return hasMod("distanthorizons");
        }
        if (mixin.endsWith(".FtfBiomeSelectionExecutableMixin")
                || mixin.endsWith(".FtfHeightmapMixin")
                || mixin.endsWith(".FtfUpliftRiverCarverMixin")) {
            return hasMod("freeterraforged");
        }
        if (mixin.endsWith(".FtfFastStrataSequenceRuleMixin")) {
            return hasMod("freeterraforged") && hasMod("terrablender");
        }
        if (mixin.endsWith(".FallenGemsUniversalBossLootMixin")) {
            return hasMod("fallen_gems_affixes") && hasMod("apotheosis");
        }
        if (mixin.endsWith(".XaeroImprovedFramebufferMixin")) {
            return hasMod("xaerominimap") && hasMod("gnetum");
        }
        if (mixin.endsWith(".XaeroWorldMapImprovedFramebufferMixin")) {
            return hasMod("xaeroworldmap") && hasMod("gnetum");
        }
        if (mixin.endsWith(".EnderIOEnchantmentsMixin")) {
            return hasMod("enderio");
        }
        if (mixin.endsWith(".DhVanillaFadeRendererMixin")) {
            return hasMod("distanthorizons");
        }
        return true;
    }

    private static boolean hasMod(String modId) {
        return LoadingModList.get().getModFileById(modId) != null;
    }

    @Override
    public void acceptTargets(Set<String> mine, Set<String> others) {
        if (!hotPatchExtRegistered) {
            registerHotPatchExtension();
        }
    }
    @Override public List<String> getMixins() { return null; }

    @Override
    public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) {
        if (mixin.endsWith(".BlueprintTreeFeatureMixin")) {
            for (MethodNode method : node.methods) {
                if ("m_142674_".equals(method.name) || "place".equals(method.name)) {
                    method.access |= Opcodes.ACC_SYNCHRONIZED;
                }
            }
        }
    }

    @Override
    public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) {
        if (mixin.endsWith(".BlueprintSurfaceRulesSequenceRuleMixin")) {
            optimizeBlueprintSequenceRule(node);
        } else if (mixin.endsWith(".ServerLevelColdSweatMixin")) {
            guardColdSweatBlockUpdate(node);
        } else if (mixin.endsWith(".LevelChunkSectionAsyncParticlesMixin")) {
            registerAsyncParticlesFastPathExtension();
        } else if (mixin.endsWith(".CavernsRatMixin")) {
            stripRatPackStream(node);
        } else if (mixin.endsWith(".DhChunkUpdateQueueManagerMixin")) {
            addDhDebounceBackoff(node);
        } else if (mixin.endsWith(".SupplementariesTextUtilsMixin")) {
            skipTextUtilsClinitSplit(node);
        } else if (mixin.endsWith(".EnderIOEnchantmentsMixin")) {
            skipEnderIoShimmerRegistration(node);
        }
        LOGGER.info("Patched {}", target);
    }

    private static void skipEnderIoShimmerRegistration(ClassNode node) {
        for (MethodNode method : node.methods) {
            if (!"<clinit>".equals(method.name) || !"()V".equals(method.desc)) {
                continue;
            }
            AbstractInsnNode start = null;
            AbstractInsnNode end = null;
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (insn instanceof org.objectweb.asm.tree.LdcInsnNode ldc && "shimmer".equals(ldc.cst)) {
                    start = insn;
                } else if (start != null
                        && insn instanceof MethodInsnNode mi
                        && "register".equals(mi.name)
                        && "com/tterrag/registrate/builders/EnchantmentBuilder".equals(mi.owner)) {
                    end = insn;
                    break;
                }
            }
            if (start != null && end != null) {
                AbstractInsnNode cur = start;
                while (cur != end) {
                    AbstractInsnNode next = cur.getNext();
                    method.instructions.remove(cur);
                    cur = next;
                }
                method.instructions.set(end, new InsnNode(Opcodes.ACONST_NULL));
                LOGGER.info("Skipped EnderIO shimmer enchantment registration in EIOEnchantments.<clinit>");
                return;
            }
        }
        LOGGER.warn("Did not find shimmer registration block in EIOEnchantments.<clinit>");
    }

    private static void skipTextUtilsClinitSplit(ClassNode node) {
        int replaced = 0;
        for (MethodNode method : node.methods) {
            if (!"<clinit>".equals(method.name) || !"()V".equals(method.desc)) {
                continue;
            }
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; ) {
                AbstractInsnNode next = insn.getNext();
                if (insn instanceof MethodInsnNode mi
                        && "net/minecraft/client/gui/Font".equals(mi.owner)
                        && ("m_92923_".equals(mi.name) || "split".equals(mi.name))
                        && "(Lnet/minecraft/network/chat/FormattedText;I)Ljava/util/List;".equals(mi.desc)) {
                    InsnList repl = new InsnList();
                    repl.add(new InsnNode(Opcodes.POP)); // width
                    repl.add(new InsnNode(Opcodes.POP)); // formattedText
                    repl.add(new InsnNode(Opcodes.POP)); // font instance
                    repl.add(new MethodInsnNode(
                            Opcodes.INVOKESTATIC,
                            "java/util/Collections",
                            "emptyList",
                            "()Ljava/util/List;",
                            false));
                    method.instructions.insertBefore(insn, repl);
                    method.instructions.remove(insn);
                    replaced++;
                }
                insn = next;
            }
        }
        if (replaced > 0) {
            LOGGER.info("Skipped {} eager Font.split calls in Supplementaries TextUtils.<clinit>", replaced);
        } else {
            LOGGER.warn("Did not find Font.split calls in Supplementaries TextUtils.<clinit>");
        }
    }

    private static void stripRatPackStream(ClassNode node) {
        final String ratOwner = "com/teamabnormals/caverns_and_chasms/common/entity/animal/rat/Rat";
        for (MethodNode method : node.methods) {
            if (!"m_8107_".equals(method.name) || !"()V".equals(method.desc)) {
                continue;
            }
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (!(insn instanceof MethodInsnNode mi)
                        || !"java/util/List".equals(mi.owner)
                        || !"stream".equals(mi.name)
                        || !"()Ljava/util/stream/Stream;".equals(mi.desc)) {
                    continue;
                }
                AbstractInsnNode cursor = mi;
                AbstractInsnNode putPack = null;
                while (cursor != null) {
                    if (cursor instanceof FieldInsnNode fi
                            && fi.getOpcode() == Opcodes.PUTFIELD
                            && ratOwner.equals(fi.owner)
                            && "pack".equals(fi.name)
                            && "Ljava/util/List;".equals(fi.desc)) {
                        putPack = fi;
                        break;
                    }
                    cursor = cursor.getNext();
                }
                if (putPack == null) {
                    continue;
                }
                // Check straight-line code (no labels/jumps between stream() and putfield pack).
                boolean safe = true;
                for (AbstractInsnNode p = mi.getNext(); p != putPack; p = p.getNext()) {
                    if (p instanceof LabelNode || p instanceof JumpInsnNode || p instanceof FrameNode) {
                        safe = false;
                        break;
                    }
                }
                if (!safe) {
                    LOGGER.warn("Skipped Rat.aiStep stream strip: unexpected control flow");
                    return;
                }
                AbstractInsnNode p = mi;
                while (p != putPack) {
                    AbstractInsnNode next = p.getNext();
                    method.instructions.remove(p);
                    p = next;
                }
                LOGGER.info("Stripped Rat.aiStep pack stream/sort/limit/collect pipeline");
                return;
            }
        }
        LOGGER.warn("Did not find Rat.aiStep pack stream pipeline to strip");
    }

    private static void addDhDebounceBackoff(ClassNode node) {
        final String mgrOwner = "com/seibel/distanthorizons/core/api/internal/chunkUpdating/ChunkUpdateQueueManager";
        final String queueOwner = "com/seibel/distanthorizons/core/api/internal/chunkUpdating/ChunkPosQueue";
        final String queueDesc = "Lcom/seibel/distanthorizons/core/api/internal/chunkUpdating/ChunkPosQueue;";
        final String addDesc =
                "(Lcom/seibel/distanthorizons/core/pos/DhChunkPos;"
                        + "Lcom/seibel/distanthorizons/core/api/internal/chunkUpdating/ChunkUpdateData;)V";
        for (MethodNode method : node.methods) {
            if (!"tryDispatchReadyChunkUpdate".equals(method.name) || !"()V".equals(method.desc)) {
                continue;
            }
            int patched = 0;
            List<MethodInsnNode> addCalls = new ArrayList<>();
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (insn instanceof MethodInsnNode mi
                        && queueOwner.equals(mi.owner)
                        && "addItem".equals(mi.name)
                        && addDesc.equals(mi.desc)) {
                    addCalls.add(mi);
                }
            }
            for (int i = 0; i < addCalls.size(); i++) {
                MethodInsnNode call = addCalls.get(i);
                LabelNode skip = new LabelNode();
                InsnList backoff = new InsnList();
                backoff.add(new VarInsnNode(Opcodes.ALOAD, 0));
                backoff.add(new FieldInsnNode(Opcodes.GETFIELD, mgrOwner, "preUpdateQueue", queueDesc));
                backoff.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, queueOwner, "isEmpty", "()Z", false));
                backoff.add(new JumpInsnNode(Opcodes.IFEQ, skip));
                if (i == 0) {
                    backoff.add(new VarInsnNode(Opcodes.LLOAD, 2));
                    backoff.add(new FieldInsnNode(Opcodes.GETSTATIC, mgrOwner, "UPDATE_DEBOUNCE_NANOS", "J"));
                    backoff.add(new MethodInsnNode(
                            Opcodes.INVOKESTATIC,
                            "dev/leakpatches/DistantHorizonsPatch",
                            "parkForDebounce",
                            "(JJ)V",
                            false));
                } else {
                    backoff.add(new MethodInsnNode(
                            Opcodes.INVOKESTATIC,
                            "dev/leakpatches/DistantHorizonsPatch",
                            "parkShort",
                            "()V",
                            false));
                }
                backoff.add(skip);
                backoff.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
                method.instructions.insert(call, backoff);
                patched++;
            }
            method.maxStack = Math.max(method.maxStack, 4);
            if (patched > 0) {
                LOGGER.info("Added debounce backoff to {} DH ChunkUpdateQueueManager requeue site(s)", patched);
            } else {
                LOGGER.warn("Did not find DH ChunkUpdateQueueManager.tryDispatchReadyChunkUpdate addItem calls");
            }
            return;
        }
        LOGGER.warn("Did not find DH ChunkUpdateQueueManager.tryDispatchReadyChunkUpdate");
    }

    @SuppressWarnings("unchecked")
    private static void registerHotPatchExtension() {
        if (hotPatchExtRegistered) return;
        try {
            Object transformer = MixinEnvironment.getCurrentEnvironment().getActiveTransformer();
            if (!(transformer instanceof IMixinTransformer mixinTransformer)) return;
            IExtensionRegistry registry = mixinTransformer.getExtensions();
            Field extField = Reflect.inheritedField(registry.getClass(), "extensions");
            Field activeField = Reflect.inheritedField(registry.getClass(), "activeExtensions");
            IExtension ext = new ThirdPartyMixinHotPatchExtension();
            List<IExtension> extensions = (List<IExtension>) extField.get(registry);
            extensions.add(ext);
            List<IExtension> currentActive = (List<IExtension>) activeField.get(registry);
            List<IExtension> updatedActive = new ArrayList<>(currentActive);
            updatedActive.add(ext);
            activeField.set(registry, Collections.unmodifiableList(updatedActive));
            hotPatchExtRegistered = true;
            LOGGER.info("Registered BetterMobCombat/AlexsCaves mixin hot-patch extension");
        } catch (Throwable t) {
            LOGGER.warn("Failed to register hot-patch extension", t);
        }
    }

    private static final class ThirdPartyMixinHotPatchExtension implements IExtension {
        @Override
        public boolean checkActive(MixinEnvironment environment) {
            return true;
        }

        @Override
        public void preApply(ITargetClassContext context) {}

        @Override
        public void postApply(ITargetClassContext context) {
            ClassNode node = context.getClassNode();
            if ("net/minecraft/world/entity/Mob".equals(node.name)) {
                patchBetterMobCombatPreGetItemBySlot(node);
            } else if ("net/minecraft/world/entity/Entity".equals(node.name)) {
                patchAlexsCavesCollide(node);
            } else if ("net/minecraft/world/item/ItemStack".equals(node.name)) {
                patchQuarkOverrideAttributeTooltips(node);
            } else if ("net/minecraft/world/level/storage/loot/functions/EnchantRandomlyFunction".equals(node.name)) {
                patchAlexsCavesEnchantRandomly(node);
            }
        }

        private static void patchAlexsCavesEnchantRandomly(ClassNode node) {
            if (!hasMod("apotheosis") || !hasMod("alexscaves")) {
                return;
            }
            int replaced = 0;
            for (MethodNode method : node.methods) {
                if (!method.name.contains("ac_enchantItem")) {
                    continue;
                }
                for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                    if (insn instanceof InvokeDynamicInsnNode indy) {
                        for (int i = 0; i < indy.bsmArgs.length; i++) {
                            if (indy.bsmArgs[i] instanceof Handle h
                                    && "net/minecraft/world/item/enchantment/Enchantment".equals(h.getOwner())
                                    && ("m_6592_".equals(h.getName()) || "isDiscoverable".equals(h.getName()))
                                    && "()Z".equals(h.getDesc())) {
                                indy.bsmArgs[i] = new Handle(
                                        Opcodes.H_INVOKESTATIC,
                                        "dev/leakpatches/EnchantLootPatch",
                                        "isLootable",
                                        "(Lnet/minecraft/world/item/enchantment/Enchantment;)Z",
                                        false);
                                replaced++;
                            }
                        }
                    }
                }
            }
            if (replaced > 0) {
                LOGGER.info("Redirected {} Enchantment.isDiscoverable reference(s) in Alex's Caves ac_enchantItem to Apotheosis isLootable", replaced);
            }
        }

        @Override
        public void export(MixinEnvironment env, String name, boolean force, ClassNode classNode) {}

        private static void patchBetterMobCombatPreGetItemBySlot(ClassNode node) {
            for (MethodNode method : node.methods) {
                if (method.name.startsWith("handler$")
                        && method.name.endsWith("$bettermobcombat$pre_getItemBySlot")
                        && BMC_PRE_GET_ITEM_DESC.equals(method.desc)) {
                    LabelNode continueLabel = new LabelNode();
                    InsnList guard = new InsnList();
                    guard.add(new VarInsnNode(Opcodes.ALOAD, 1));
                    guard.add(new FieldInsnNode(
                            Opcodes.GETSTATIC,
                            "net/minecraft/world/entity/EquipmentSlot",
                            "OFFHAND",
                            "Lnet/minecraft/world/entity/EquipmentSlot;"));
                    guard.add(new JumpInsnNode(Opcodes.IF_ACMPEQ, continueLabel));
                    guard.add(new InsnNode(Opcodes.RETURN));
                    guard.add(continueLabel);
                    guard.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
                    method.instructions.insert(guard);
                    method.maxStack = Math.max(method.maxStack, 2);
                    LOGGER.info("Added OFFHAND early-out to BetterMobCombat Mob.pre_getItemBySlot");
                    return;
                }
            }
        }

        private static void patchAlexsCavesCollide(ClassNode node) {
            for (MethodNode method : node.methods) {
                if (method.name.startsWith("handler$")
                        && method.name.endsWith("$alexscaves$ac_collide")
                        && AC_COLLIDE_DESC.equals(method.desc)) {
                    for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                        if (!(insn instanceof MethodInsnNode m0)
                                || m0.getOpcode() != Opcodes.INVOKESTATIC
                                || !"com/google/common/collect/ImmutableList".equals(m0.owner)
                                || !"builder".equals(m0.name)) {
                            continue;
                        }
                        AbstractInsnNode n1 = nextReal(m0);
                        AbstractInsnNode n2 = nextReal(n1);
                        AbstractInsnNode n3 = nextReal(n2);
                        AbstractInsnNode n4 = nextReal(n3);
                        AbstractInsnNode n5 = nextReal(n4);
                        if (n1 instanceof VarInsnNode v1 && v1.getOpcode() == Opcodes.ALOAD
                                && n2 instanceof MethodInsnNode m2 && "addAll".equals(m2.name)
                                && n3 instanceof VarInsnNode v2 && v2.getOpcode() == Opcodes.ALOAD
                                && n4 instanceof MethodInsnNode m4 && "addAll".equals(m4.name)
                                && n5 instanceof MethodInsnNode m5 && "build".equals(m5.name)) {
                            InsnList replacement = new InsnList();
                            replacement.add(new VarInsnNode(Opcodes.ALOAD, v1.var));
                            replacement.add(new VarInsnNode(Opcodes.ALOAD, v2.var));
                            replacement.add(new MethodInsnNode(
                                    Opcodes.INVOKESTATIC,
                                    "dev/leakpatches/AlexsCavesPatch",
                                    "combineCollisions",
                                    "(Ljava/util/List;Ljava/util/List;)Ljava/util/List;",
                                    false));
                            method.instructions.insertBefore(m0, replacement);
                            method.instructions.remove(m0);
                            method.instructions.remove(n1);
                            method.instructions.remove(n2);
                            method.instructions.remove(n3);
                            method.instructions.remove(n4);
                            method.instructions.remove(n5);
                            method.maxStack = Math.max(method.maxStack, 2);
                            LOGGER.info("Optimized Alex's Caves Entity.ac_collide ImmutableList allocation");
                            return;
                        }
                    }
                }
            }
        }

        private static void patchQuarkOverrideAttributeTooltips(ClassNode node) {
            final String expectedDesc =
                    "(Lcom/google/common/collect/Multimap;Lnet/minecraft/world/entity/EquipmentSlot;)"
                            + "Lcom/google/common/collect/Multimap;";
            for (MethodNode method : node.methods) {
                if ((method.access & Opcodes.ACC_STATIC) != 0
                        || !method.name.contains("overrideAttributeTooltips")
                        || !expectedDesc.equals(method.desc)) {
                    continue;
                }
                boolean hasCapturedField = false;
                boolean hasLinkedHashMultimapCreate = false;
                for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                    if (insn instanceof FieldInsnNode fi
                            && fi.getOpcode() == Opcodes.GETFIELD
                            && "net/minecraft/world/item/ItemStack".equals(fi.owner)
                            && "capturedAttributes".equals(fi.name)) {
                        hasCapturedField = true;
                    } else if (insn instanceof MethodInsnNode mi
                            && mi.getOpcode() == Opcodes.INVOKESTATIC
                            && "com/google/common/collect/LinkedHashMultimap".equals(mi.owner)
                            && "create".equals(mi.name)) {
                        hasLinkedHashMultimapCreate = true;
                    }
                }
                if (!hasCapturedField || !hasLinkedHashMultimapCreate) {
                    continue;
                }
                LabelNode continueLabel = new LabelNode();
                InsnList guard = new InsnList();
                guard.add(new VarInsnNode(Opcodes.ALOAD, 1));
                guard.add(new MethodInsnNode(
                        Opcodes.INVOKEINTERFACE,
                        "com/google/common/collect/Multimap",
                        "isEmpty",
                        "()Z",
                        true));
                guard.add(new JumpInsnNode(Opcodes.IFEQ, continueLabel));
                guard.add(new VarInsnNode(Opcodes.ALOAD, 0));
                guard.add(new VarInsnNode(Opcodes.ALOAD, 2));
                guard.add(new MethodInsnNode(
                        Opcodes.INVOKESTATIC,
                        "dev/leakpatches/QuarkPatch",
                        "needsMutableEmptyMainhand",
                        "(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/EquipmentSlot;)Z",
                        false));
                guard.add(new JumpInsnNode(Opcodes.IFNE, continueLabel));
                guard.add(new VarInsnNode(Opcodes.ALOAD, 1));
                guard.add(new InsnNode(Opcodes.ARETURN));
                guard.add(continueLabel);
                guard.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
                method.instructions.insert(guard);
                method.maxStack = Math.max(method.maxStack, 2);
                LOGGER.info("Added empty-slot fast path to Quark ItemStack.{} (skips LinkedHashMultimap allocation)", method.name);
                return;
            }
        }

        private static AbstractInsnNode nextReal(AbstractInsnNode node) {
            if (node == null) return null;
            AbstractInsnNode cur = node.getNext();
            while (cur != null && (cur.getOpcode() == -1)) {
                cur = cur.getNext();
            }
            return cur;
        }
    }

    private static void optimizeBlueprintSequenceRule(ClassNode node) {
        final String owner = "com/teamabnormals/blueprint/core/registry/BlueprintSurfaceRules$SequenceRule";
        final String surfaceRule = "net/minecraft/world/level/levelgen/SurfaceRules$SurfaceRule";
        final String tryApplyDesc = "(III)Lnet/minecraft/world/level/block/state/BlockState;";
        for (MethodNode method : node.methods) {
            if (!"m_183550_".equals(method.name) || !tryApplyDesc.equals(method.desc)) {
                continue;
            }
            LabelNode slowPath = new LabelNode();
            LabelNode loopHead = new LabelNode();
            LabelNode loopNext = new LabelNode();
            LabelNode loopEnd = new LabelNode();

            InsnList fast = new InsnList();
            fast.add(new VarInsnNode(Opcodes.ALOAD, 0));
            fast.add(new FieldInsnNode(Opcodes.GETFIELD, owner, "rules", "Ljava/util/List;"));
            fast.add(new InsnNode(Opcodes.DUP));
            fast.add(new VarInsnNode(Opcodes.ASTORE, 4));
            fast.add(new TypeInsnNode(Opcodes.INSTANCEOF, "java/util/RandomAccess"));
            fast.add(new JumpInsnNode(Opcodes.IFEQ, slowPath));

            fast.add(new VarInsnNode(Opcodes.ALOAD, 4));
            fast.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE, "java/util/List", "size", "()I", true));
            fast.add(new VarInsnNode(Opcodes.ISTORE, 5));
            fast.add(new InsnNode(Opcodes.ICONST_0));
            fast.add(new VarInsnNode(Opcodes.ISTORE, 6));

            fast.add(loopHead);
            fast.add(new FrameNode(
                    Opcodes.F_FULL,
                    7,
                    new Object[]{owner, Opcodes.INTEGER, Opcodes.INTEGER, Opcodes.INTEGER,
                            "java/util/List", Opcodes.INTEGER, Opcodes.INTEGER},
                    0,
                    new Object[0]));
            fast.add(new VarInsnNode(Opcodes.ILOAD, 6));
            fast.add(new VarInsnNode(Opcodes.ILOAD, 5));
            fast.add(new JumpInsnNode(Opcodes.IF_ICMPGE, loopEnd));

            fast.add(new VarInsnNode(Opcodes.ALOAD, 4));
            fast.add(new VarInsnNode(Opcodes.ILOAD, 6));
            fast.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE, "java/util/List", "get", "(I)Ljava/lang/Object;", true));
            fast.add(new TypeInsnNode(Opcodes.CHECKCAST, surfaceRule));
            fast.add(new VarInsnNode(Opcodes.ILOAD, 1));
            fast.add(new VarInsnNode(Opcodes.ILOAD, 2));
            fast.add(new VarInsnNode(Opcodes.ILOAD, 3));
            fast.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE, surfaceRule, "m_183550_", tryApplyDesc, true));
            fast.add(new InsnNode(Opcodes.DUP));
            fast.add(new JumpInsnNode(Opcodes.IFNULL, loopNext));
            fast.add(new InsnNode(Opcodes.ARETURN));

            fast.add(loopNext);
            fast.add(new FrameNode(
                    Opcodes.F_SAME1,
                    0,
                    null,
                    1,
                    new Object[]{"net/minecraft/world/level/block/state/BlockState"}));
            fast.add(new InsnNode(Opcodes.POP));
            fast.add(new IincInsnNode(6, 1));
            fast.add(new JumpInsnNode(Opcodes.GOTO, loopHead));

            fast.add(loopEnd);
            fast.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
            fast.add(new InsnNode(Opcodes.ACONST_NULL));
            fast.add(new InsnNode(Opcodes.ARETURN));

            fast.add(slowPath);
            fast.add(new FrameNode(
                    Opcodes.F_FULL,
                    4,
                    new Object[]{owner, Opcodes.INTEGER, Opcodes.INTEGER, Opcodes.INTEGER},
                    0,
                    new Object[0]));

            method.instructions.insert(fast);
            method.maxStack = Math.max(method.maxStack, 4);
            method.maxLocals = Math.max(method.maxLocals, 7);
            return;
        }
    }

    private static void guardColdSweatBlockUpdate(ClassNode node) {
        int guarded = 0;
        for (MethodNode method : node.methods) {
            if (method.name.startsWith("handler$")
                    && method.name.endsWith("$onBlockUpdate")
                    && COLD_SWEAT_ON_BLOCK_UPDATE_DESC.equals(method.desc)) {
                LabelNode continueLabel = new LabelNode();
                InsnList guard = new InsnList();
                guard.add(new VarInsnNode(Opcodes.ALOAD, 0));
                guard.add(new VarInsnNode(Opcodes.ALOAD, 1));
                guard.add(new MethodInsnNode(
                        Opcodes.INVOKESTATIC,
                        "dev/leakpatches/ColdSweatPatch",
                        "shouldDispatchBlockUpdate",
                        "(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;)Z",
                        false));
                guard.add(new JumpInsnNode(Opcodes.IFNE, continueLabel));
                guard.add(new InsnNode(Opcodes.RETURN));
                guard.add(continueLabel);
                guard.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
                method.instructions.insert(guard);
                method.maxStack = Math.max(method.maxStack, 2);
                guarded++;
            }
        }
        if (guarded > 0) {
            LOGGER.info("Guarded {} Cold Sweat ServerLevel block-update hook(s)", guarded);
        } else {
            LOGGER.warn("Did not find Cold Sweat ServerLevel onBlockUpdate hook to guard");
        }
    }

    @SuppressWarnings("unchecked")
    private static void registerAsyncParticlesFastPathExtension() {
        if (asyncParticlesExtRegistered) return;
        asyncParticlesExtRegistered = true;
        try {
            Object transformer = MixinEnvironment.getCurrentEnvironment().getActiveTransformer();
            if (!(transformer instanceof IMixinTransformer mixinTransformer)) return;
            IExtensionRegistry registry = mixinTransformer.getExtensions();
            Field extField = Reflect.inheritedField(registry.getClass(), "extensions");
            Field activeField = Reflect.inheritedField(registry.getClass(), "activeExtensions");
            IExtension ext = new AsyncParticlesLevelChunkSectionExtension();
            List<IExtension> extensions = (List<IExtension>) extField.get(registry);
            extensions.add(ext);
            List<IExtension> currentActive = (List<IExtension>) activeField.get(registry);
            List<IExtension> updatedActive = new ArrayList<>(currentActive);
            updatedActive.add(ext);
            activeField.set(registry, Collections.unmodifiableList(updatedActive));
        } catch (Throwable t) {
            LOGGER.warn("Failed to register AsyncParticles LevelChunkSection fast-path extension", t);
        }
    }

    private static final class AsyncParticlesLevelChunkSectionExtension implements IExtension {
        @Override
        public boolean checkActive(MixinEnvironment environment) {
            return true;
        }

        @Override
        public void preApply(ITargetClassContext context) {}

        @Override
        public void postApply(ITargetClassContext context) {
            ClassNode node = context.getClassNode();
            if (!"net/minecraft/world/level/chunk/LevelChunkSection".equals(node.name)) {
                return;
            }
            int patched = 0;
            for (MethodNode method : node.methods) {
                if (!isAsyncParticlesSectionTarget(method)) {
                    continue;
                }
                if (!invokesAsyncParticlesWrapper(node.name, method)) {
                    continue;
                }
                MethodInsnNode wrappedTarget = findWrappedTarget(node, method);
                if (wrappedTarget == null) {
                    LOGGER.warn("Could not locate wrapped inner target for AsyncParticles {}", method.name);
                    continue;
                }
                LabelNode slowPath = new LabelNode();
                InsnList fast = new InsnList();
                fast.add(new MethodInsnNode(
                        Opcodes.INVOKESTATIC,
                        THREAD_UTIL_INTERNAL,
                        "isOnParticleThread",
                        "()Z",
                        false));
                fast.add(new JumpInsnNode(Opcodes.IFNE, slowPath));
                fast.add(new VarInsnNode(Opcodes.ALOAD, 0));
                fast.add(new VarInsnNode(Opcodes.ILOAD, 1));
                fast.add(new VarInsnNode(Opcodes.ILOAD, 2));
                fast.add(new VarInsnNode(Opcodes.ILOAD, 3));
                fast.add(new MethodInsnNode(
                        wrappedTarget.getOpcode(),
                        wrappedTarget.owner,
                        wrappedTarget.name,
                        wrappedTarget.desc,
                        wrappedTarget.itf));
                fast.add(new InsnNode(Opcodes.ARETURN));
                fast.add(slowPath);
                fast.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
                method.instructions.insert(fast);
                method.maxStack = Math.max(method.maxStack, 4);
                patched++;
            }
            if (patched > 0) {
                LOGGER.info("Added non-particle fast path to {} AsyncParticles LevelChunkSection method(s)", patched);
            } else {
                LOGGER.warn("Did not find AsyncParticles wrapped methods on LevelChunkSection");
            }
        }

        private static boolean isAsyncParticlesSectionTarget(MethodNode method) {
            if (!method.desc.startsWith("(III)") || !method.desc.endsWith(";")) {
                return false;
            }
            return "m_62982_".equals(method.name)
                    || "getBlockState".equals(method.name)
                    || "m_63007_".equals(method.name)
                    || "getFluidState".equals(method.name)
                    || "m_204433_".equals(method.name)
                    || "getNoiseBiome".equals(method.name);
        }

        private static boolean invokesAsyncParticlesWrapper(String owner, MethodNode method) {
            boolean hasOperationIndy = false;
            boolean hasWrapperCall = false;
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (insn instanceof InvokeDynamicInsnNode indy && "call".equals(indy.name)) {
                    hasOperationIndy = true;
                } else if (insn instanceof MethodInsnNode mi
                        && owner.equals(mi.owner)
                        && mi.name.startsWith("wrapMethod$")
                        && mi.desc.startsWith("(IIILcom/llamalad7/mixinextras/injector/wrapoperation/Operation;)")
                        && (mi.name.endsWith("$onGetBlockState")
                                || mi.name.endsWith("$onGetFluidState")
                                || mi.name.endsWith("$onGetNoiseBiome"))) {
                    hasWrapperCall = true;
                }
            }
            return hasOperationIndy && hasWrapperCall;
        }

        @Override
        public void export(MixinEnvironment env, String name, boolean force, ClassNode classNode) {}

        private static MethodInsnNode findWrappedTarget(ClassNode node, MethodNode wrapper) {
            for (AbstractInsnNode insn = wrapper.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (!(insn instanceof InvokeDynamicInsnNode indy) || !"call".equals(indy.name)) {
                    continue;
                }
                for (Object bsmArg : indy.bsmArgs) {
                    if (!(bsmArg instanceof Handle handle) || !node.name.equals(handle.getOwner())) {
                        continue;
                    }
                    MethodNode target = findMethod(node, handle.getName(), handle.getDesc());
                    if (target == null) continue;
                    if (wrapper.desc.equals(target.desc)) {
                        int opcode = (target.access & Opcodes.ACC_PRIVATE) != 0
                                ? Opcodes.INVOKESPECIAL
                                : Opcodes.INVOKEVIRTUAL;
                        return new MethodInsnNode(opcode, node.name, target.name, target.desc, false);
                    }
                    for (AbstractInsnNode tInsn = target.instructions.getFirst(); tInsn != null; tInsn = tInsn.getNext()) {
                        if (tInsn instanceof MethodInsnNode mi
                                && node.name.equals(mi.owner)
                                && wrapper.desc.equals(mi.desc)) {
                            return mi;
                        }
                    }
                }
            }
            return null;
        }

        private static MethodNode findMethod(ClassNode node, String name, String desc) {
            for (MethodNode m : node.methods) {
                if (name.equals(m.name) && desc.equals(m.desc)) {
                    return m;
                }
            }
            return null;
        }
    }
}
