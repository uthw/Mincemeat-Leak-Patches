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
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.spongepowered.asm.mixin.transformer.IMixinTransformer;
import org.spongepowered.asm.mixin.transformer.meta.MixinMerged;
import org.spongepowered.asm.util.Annotations;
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
                || mixin.endsWith(".IrisAtlasPBRLoaderMixin")) {
            return hasMod("oculus");
        }
        if (mixin.endsWith(".IrisTransformPatcherVersionMixin")) {
            // Swiftboot's TransformPatcherVersionMixin already redirects the same #version regex scan.
            return hasMod("oculus") && !hasMod("swiftboot");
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
        if (mixin.endsWith(".AlexsMobsFlyGoalMixin")
                || mixin.endsWith(".AlexsMobsGazelleMixin")
                || mixin.endsWith(".AlexsMobsHerdPanicMixin")) {
            return hasMod("alexsmobs");
        }
        if (mixin.endsWith(".AlexsCavesMovingBlockEntityMixin")
                || mixin.endsWith(".AlexsCavesMagnetUtilMixin")) {
            return hasMod("alexscaves");
        }
        if (mixin.endsWith(".BetterMobCombatGeckolibHelperMixin")) {
            return hasMod("bettermobcombat") && hasMod("geckolib");
        }
        if (mixin.endsWith(".GalosphereBiomeReagentHandlerMixin")) return hasMod("galosphere");
        if (mixin.endsWith(".LodestoneBlockHelperMixin")) return hasMod("lodestone");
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
        if (mixin.endsWith(".XaeroImprovedFramebufferMixin")) {
            return hasMod("xaerominimap") && hasMod("gnetum");
        }
        if (mixin.endsWith(".XaeroWorldMapImprovedFramebufferMixin")) {
            return hasMod("xaeroworldmap") && hasMod("gnetum");
        }
        if (mixin.endsWith(".DhVanillaFadeRendererMixin")) {
            return hasMod("distanthorizons");
        }
        if (mixin.endsWith(".SodiumDynamicLightsMixin")) {
            return hasMod("sodiumdynamiclights");
        }
        if (mixin.endsWith(".SdlLightDataAccessMixin")) {
            return hasMod("sodiumdynamiclights") && hasMod("embeddium");
        }
        if (mixin.endsWith(".IrisItemBlockRenderTypesFastMixin")) {
            return hasMod("oculus");
        }
        if (mixin.endsWith(".EbeBlockStateRenderShapeMixin")) {
            return hasMod("enhancedblockentities");
        }
        if (mixin.endsWith(".JumboFurnaceJeiMixin")) {
            return hasMod("jumbofurnace") && hasMod("jei");
        }
        if (mixin.endsWith(".GuardVillagersIntegrationMixin")) {
            return hasMod("villagernames") && hasMod("guardvillagers");
        }
        if (mixin.endsWith(".PetrolparkJEIMixin")) {
            return hasMod("petrolpark");
        }
        if (mixin.endsWith(".FallenGemsStepFunctionMixin")) {
            return hasMod("placebo") && hasMod("fallen_gems_affixes");
        }
        if (mixin.endsWith(".SophisticatedTransferSoundsMixin")) {
            return hasMod("sounds") && hasMod("sophisticatedcore");
        }
        if (mixin.endsWith(".ScalingHealthMultipliersMixin")) {
            return hasMod("scalinghealth");
        }
        if (mixin.endsWith(".MovingStorageItemRendererMixin")) {
            return hasMod("sophisticatedstorageinmotion");
        }
        if (mixin.endsWith(".QuarkMobCategoryMixin")) {
            return hasMod("quark");
        }
        if (mixin.endsWith(".RespawningAnimalsHandlerMixin")) {
            return hasMod("respawninganimals");
        }
        if (mixin.endsWith(".NaturalSpawnerRaCompatMixin")
                || mixin.endsWith(".AmberMonolithRaCompatMixin")) {
            return hasMod("respawninganimals") && hasMod("alexscaves");
        }
        if (mixin.endsWith(".IafDeathWormRaCompatMixin")) {
            return hasMod("respawninganimals") && hasMod("iceandfire");
        }
        if (mixin.endsWith(".SrEnclosureFeatureRaCompatMixin")) {
            return hasMod("respawninganimals") && hasMod("savage_and_ravage");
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
        } else if (mixin.endsWith(".SodiumDynamicLightsMixin")) {
            patchSodiumDynamicLights(node);
        } else if (mixin.endsWith(".SdlLightDataAccessMixin")) {
            patchSdlLightDataAccess(node);
        } else if (mixin.endsWith(".IrisItemBlockRenderTypesFastMixin")) {
            patchIrisItemBlockRenderTypes(node);
        } else if (mixin.endsWith(".EbeBlockStateRenderShapeMixin")) {
            patchEbeBlockStateRenderShape(node);
        } else if (mixin.endsWith(".PetrolparkJEIMixin")) {
            patchPetrolparkJei(node);
        } else if (mixin.endsWith(".JumboFurnaceJeiMixin")) {
            JumboFurnaceJeiPatch.apply(node);
        } else if (mixin.endsWith(".GuardVillagersIntegrationMixin")) {
            patchGuardNames(node);
        } else if (mixin.endsWith(".FallenGemsStepFunctionMixin")) {
            patchFallenGemsStepFunction(node);
        } else if (mixin.endsWith(".ScalingHealthMultipliersMixin")) {
            patchScalingHealthMultipliers(node);
        } else if (mixin.endsWith(".SophisticatedTransferSoundsMixin")) {
            patchSophisticatedTransferSounds(node);
        } else if (mixin.endsWith(".MovingStorageItemRendererMixin")) {
            patchMovingStorageItemRenderer(node);
        } else if (mixin.endsWith(".QuarkMobCategoryMixin")) {
            if (target.endsWith(".ToretoiseModule")) {
                RespawningAnimalsCompatPatch.patchQuarkModule(node, "TORETOISE");
            } else if (target.endsWith(".StonelingsModule")) {
                RespawningAnimalsCompatPatch.patchQuarkModule(node, "STONELING");
            } else if (target.endsWith(".FoxhoundModule")) {
                RespawningAnimalsCompatPatch.patchQuarkModule(node, "FOXHOUND");
            } else if (target.endsWith(".Stoneling")) {
                RespawningAnimalsCompatPatch.patchStonelingClassification(node);
            }
        } else if (mixin.endsWith(".RespawningAnimalsHandlerMixin")) {
            RespawningAnimalsCompatPatch.patchAnimalSpawningHandler(node);
        } else if (mixin.endsWith(".NaturalSpawnerRaCompatMixin")) {
            RespawningAnimalsCompatPatch.wrapMethods(
                    node, m -> m.name.contains("ac_spawnMobsForChunkGeneration"));
        } else if (mixin.endsWith(".AmberMonolithRaCompatMixin")) {
            RespawningAnimalsCompatPatch.wrapMethods(
                    node, m -> "spawnMobs".equals(m.name) && "()Z".equals(m.desc));
        } else if (mixin.endsWith(".IafDeathWormRaCompatMixin")) {
            RespawningAnimalsCompatPatch.wrapMethods(
                    node, m -> "m_142674_".equals(m.name) || "place".equals(m.name));
        } else if (mixin.endsWith(".SrEnclosureFeatureRaCompatMixin")) {
            RespawningAnimalsCompatPatch.wrapMethods(
                    node,
                    m -> "m_142674_".equals(m.name)
                            || "place".equals(m.name)
                            || "generateHole".equals(m.name)
                            || "generateDecorations".equals(m.name));
        }
        LOGGER.info("Patched {}", target);
    }

    private static void patchSophisticatedTransferSounds(ClassNode node) {
        String args = "IILnet/minecraft/world/inventory/ClickType;Lnet/minecraft/world/entity/player/Player;";
        for (MethodNode method : node.methods) {
            if (!method.name.equals("m_150430_") || !method.desc.equals("(" + args + ")V")) continue;

            // This override skips AbstractContainerMenu.doClick. Include upgrade slots in its bound.
            InsnList head = new InsnList();
            head.add(new VarInsnNode(Opcodes.ALOAD, 0));
            head.add(new VarInsnNode(Opcodes.ILOAD, 1));
            head.add(new VarInsnNode(Opcodes.ILOAD, 2));
            head.add(new VarInsnNode(Opcodes.ALOAD, 3));
            head.add(new VarInsnNode(Opcodes.ALOAD, 4));
            head.add(new VarInsnNode(Opcodes.ALOAD, 0));
            head.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, node.name, "getTotalSlotsNumber", "()I", false));
            head.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "dev/leakpatches/SophisticatedTransferSounds",
                    "play", "(Lnet/minecraft/world/inventory/AbstractContainerMenu;" + args + "I)V", false));
            method.instructions.insert(head);
            method.maxStack = Math.max(method.maxStack, 6);
            return;
        }
        LOGGER.warn("StorageContainerMenuBase.doClick not found");
    }

    private static void patchFallenGemsStepFunction(ClassNode node) {
        for (MethodNode handler : node.methods) {
            if (!handler.desc.equals("(FF)F") || !handler.name.endsWith("modifyGet")) continue;
            var merged = Annotations.getVisible(handler, MixinMerged.class);
            if (merged == null || !"net.kayn.fallen_gems_affixes.mixin.StepFunctionMixin"
                    .equals(Annotations.getValue(merged, "mixin"))) continue;

            for (MethodNode method : node.methods) {
                if (!method.name.equals("get") || !method.desc.equals("(F)F")) continue;
                for (AbstractInsnNode insn : method.instructions) {
                    if (!(insn instanceof MethodInsnNode call) || !call.owner.equals(node.name)
                            || !call.name.equals(handler.name) || !call.desc.equals(handler.desc)) continue;

                    // ModifyReturnValue leaves the original float below this four-instruction sequence.
                    var level = call.getPrevious();
                    if (!(level instanceof VarInsnNode load) || load.getOpcode() != Opcodes.FLOAD || load.var != 1) break;
                    var swap = level.getPrevious();
                    if (swap == null || swap.getOpcode() != Opcodes.SWAP
                            || !(swap.getPrevious() instanceof VarInsnNode self)
                            || self.getOpcode() != Opcodes.ALOAD || self.var != 0) break;

                    method.instructions.remove(self);
                    method.instructions.remove(swap);
                    method.instructions.remove(level);
                    method.instructions.remove(call);
                    node.methods.remove(handler);
                    return;
                }
            }
            LOGGER.warn("Unexpected Fallen Gems modifyGet call in StepFunction, leaving it intact");
            return;
        }
    }

    private static void patchGuardNames(ClassNode node) {
        for (MethodNode method : node.methods) {
            if ("createGuardVillagerNames".equals(method.name)
                    && "(Lnet/minecraft/world/entity/Entity;)V".equals(method.desc)) {
                method.instructions.clear();
                method.localVariables = null;
                method.tryCatchBlocks.clear();
                method.visitVarInsn(Opcodes.ALOAD, 0);
                method.visitMethodInsn(Opcodes.INVOKESTATIC, "dev/leakpatches/GuardNamesPatch",
                        "apply", method.desc, false);
                method.visitInsn(Opcodes.RETURN);
                // The original private helpers also expose the absent Fabric type to reflection.
                node.methods.removeIf(m -> (m.access & Opcodes.ACC_PRIVATE) != 0
                        && m.desc.contains("Ldev/sterner/guardvillagers/common/entity/GuardEntity;"));
                return;
            }
        }
        LOGGER.warn("GuardVillagersIntegration.createGuardVillagerNames not found");
    }

    /**
     * Fixes Petrolpark JEI's reload leak by updating {@code PetrolparkCategoryBuilder.helpers}
     * (and clearing stale {@code ITickableCategory.TICKING_CATEGORIES} entries) before
     * {@code loadCategories()} runs inside {@code registerCategories}.
     */
    private static void patchPetrolparkJei(ClassNode node) {
        for (MethodNode m : node.methods) {
            if (!"registerCategories".equals(m.name)
                    || !"(Lmezz/jei/api/registration/IRecipeCategoryRegistration;)V".equals(m.desc)) {
                continue;
            }
            InsnList head = new InsnList();
            head.add(new VarInsnNode(Opcodes.ALOAD, 1));
            head.add(new MethodInsnNode(
                    Opcodes.INVOKESTATIC,
                    "dev/leakpatches/PetrolparkJeiPatch",
                    "beforeRegisterCategories",
                    "(Ljava/lang/Object;)V",
                    false));
            m.instructions.insert(head);
            m.maxStack = Math.max(m.maxStack, 1);
            LOGGER.info("Patched PetrolparkJEI.registerCategories to update helpers before loadCategories");
            return;
        }
        LOGGER.warn("PetrolparkJEI.registerCategories not found; skipping patch");
    }

    /**
     * Replaces Scaling Health's {@code DifficultyMechanics$Multipliers.getScale(Level, Biome)}
     * to cache by {@code ResourceLocation} keys instead of pinning {@code Level}/{@code ServerLevel}.
     */
    private static void patchScalingHealthMultipliers(ClassNode node) {
        for (MethodNode m : node.methods) {
            if (!"getScale".equals(m.name)
                    || !"(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/level/biome/Biome;)D".equals(m.desc)) {
                continue;
            }
            m.instructions.clear();
            m.tryCatchBlocks.clear();
            if (m.localVariables != null) m.localVariables.clear();
            m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
            m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 2));
            m.instructions.add(new MethodInsnNode(
                    Opcodes.INVOKESTATIC,
                    "dev/leakpatches/ScalingHealthPatch",
                    "getScale",
                    "(Ljava/lang/Object;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/level/biome/Biome;)D",
                    false));
            m.instructions.add(new InsnNode(Opcodes.DRETURN));
            m.maxStack = 3;
            m.maxLocals = 3;
            LOGGER.info("Patched DifficultyMechanics$Multipliers.getScale to avoid retaining Level instances");
            return;
        }
        LOGGER.warn("DifficultyMechanics$Multipliers.getScale not found; skipping patch");
    }

    /**
     * Replaces Sophisticated Storage in Motion's {@code MovingStorageItemRenderer.getMovingStorage}
     * to recreate the cached entity whenever {@code mc.level} changes.
     */
    private static void patchMovingStorageItemRenderer(ClassNode node) {
        final String owner = "net/p3pp3rf1y/sophisticatedstorageinmotion/client/MovingStorageItemRenderer";
        final String entityDesc = "Lnet/minecraft/world/entity/Entity;";
        final String getDesc = "(Lnet/minecraft/client/Minecraft;)" + entityDesc;
        boolean hasField = false;
        boolean hasInstantiate = false;
        for (FieldNode f : node.fields) {
            if ("movingStorage".equals(f.name) && entityDesc.equals(f.desc)) hasField = true;
        }
        for (MethodNode m : node.methods) {
            if ("instantiateMovingStorage".equals(m.name) && getDesc.equals(m.desc)) hasInstantiate = true;
        }
        if (!hasField || !hasInstantiate) {
            LOGGER.warn("MovingStorageItemRenderer members changed; skipping patch");
            return;
        }
        for (MethodNode m : node.methods) {
            if (!"getMovingStorage".equals(m.name) || !getDesc.equals(m.desc)) continue;
            m.instructions.clear();
            m.tryCatchBlocks.clear();
            if (m.localVariables != null) m.localVariables.clear();
            LabelNode keep = new LabelNode();
            m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            m.instructions.add(new FieldInsnNode(Opcodes.GETFIELD, owner, "movingStorage", entityDesc));
            m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
            m.instructions.add(new MethodInsnNode(
                    Opcodes.INVOKESTATIC,
                    "dev/leakpatches/MovingStorageItemRendererPatch",
                    "needsRecreate",
                    "(Ljava/lang/Object;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/Minecraft;)Z",
                    false));
            m.instructions.add(new JumpInsnNode(Opcodes.IFEQ, keep));
            m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
            m.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, owner, "instantiateMovingStorage", getDesc, false));
            m.instructions.add(new FieldInsnNode(Opcodes.PUTFIELD, owner, "movingStorage", entityDesc));
            m.instructions.add(keep);
            m.instructions.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
            m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            m.instructions.add(new FieldInsnNode(Opcodes.GETFIELD, owner, "movingStorage", entityDesc));
            m.instructions.add(new InsnNode(Opcodes.ARETURN));
            m.maxStack = 3;
            m.maxLocals = 2;
            LOGGER.info("Patched MovingStorageItemRenderer.getMovingStorage to recreate entity on level change");
            return;
        }
        LOGGER.warn("MovingStorageItemRenderer.getMovingStorage not found; skipping patch");
    }

    /**
     * Replaces {@code SodiumDynamicLights.getDynamicLightLevel(BlockPos)}'s locked
     * {@code HashMap$KeyIterator} loop with a lock-free volatile array snapshot rebuilt on write.
     */
    private static void patchSodiumDynamicLights(ClassNode node) {
        final String owner = "toni/sodiumdynamiclights/SodiumDynamicLights";
        final String srcType = "toni/sodiumdynamiclights/DynamicLightSource";
        final String snapField = "leakpatches$sourcesSnapshot";
        final String snapDesc = "[Ltoni/sodiumdynamiclights/DynamicLightSource;";
        final String rebuildName = "leakpatches$rebuildSnapshot";

        boolean hasSet = false;
        boolean hasLock = false;
        for (FieldNode f : node.fields) {
            if ("dynamicLightSources".equals(f.name) && "Ljava/util/Set;".equals(f.desc)) hasSet = true;
            if ("lightSourcesLock".equals(f.name)
                    && "Ljava/util/concurrent/locks/ReentrantReadWriteLock;".equals(f.desc)) hasLock = true;
            if (snapField.equals(f.name)) return;
        }
        if (!hasSet || !hasLock) {
            LOGGER.warn("SodiumDynamicLights fields changed; skipping snapshot patch");
            return;
        }

        MethodNode getter = null;
        int mutators = 0;
        for (MethodNode m : node.methods) {
            if ("getDynamicLightLevel".equals(m.name)
                    && "(Lnet/minecraft/core/BlockPos;)D".equals(m.desc)) {
                getter = m;
            } else if (("addLightSource".equals(m.name) || "removeLightSource".equals(m.name)
                    || "clearLightSources".equals(m.name))) {
                mutators++;
            }
        }
        if (getter == null || mutators < 3) {
            LOGGER.warn("SodiumDynamicLights methods changed; skipping snapshot patch");
            return;
        }

        node.fields.add(new FieldNode(Opcodes.ACC_PRIVATE | Opcodes.ACC_VOLATILE, snapField, snapDesc, null, null));

        MethodNode rebuild = new MethodNode(Opcodes.ACC_PRIVATE, rebuildName, "()V", null, null);
        LabelNode nonEmpty = new LabelNode();
        InsnList ri = rebuild.instructions;
        ri.add(new VarInsnNode(Opcodes.ALOAD, 0));
        ri.add(new FieldInsnNode(Opcodes.GETFIELD, owner, "dynamicLightSources", "Ljava/util/Set;"));
        ri.add(new VarInsnNode(Opcodes.ASTORE, 1));
        ri.add(new VarInsnNode(Opcodes.ALOAD, 1));
        ri.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE, "java/util/Set", "size", "()I", true));
        ri.add(new VarInsnNode(Opcodes.ISTORE, 2));
        ri.add(new VarInsnNode(Opcodes.ILOAD, 2));
        ri.add(new JumpInsnNode(Opcodes.IFNE, nonEmpty));
        ri.add(new VarInsnNode(Opcodes.ALOAD, 0));
        ri.add(new InsnNode(Opcodes.ACONST_NULL));
        ri.add(new FieldInsnNode(Opcodes.PUTFIELD, owner, snapField, snapDesc));
        ri.add(new InsnNode(Opcodes.RETURN));
        ri.add(nonEmpty);
        ri.add(new FrameNode(Opcodes.F_APPEND, 2, new Object[] {"java/util/Set", Opcodes.INTEGER}, 0, null));
        ri.add(new VarInsnNode(Opcodes.ALOAD, 0));
        ri.add(new VarInsnNode(Opcodes.ALOAD, 1));
        ri.add(new VarInsnNode(Opcodes.ILOAD, 2));
        ri.add(new TypeInsnNode(Opcodes.ANEWARRAY, srcType));
        ri.add(new MethodInsnNode(
                Opcodes.INVOKEINTERFACE, "java/util/Set", "toArray", "([Ljava/lang/Object;)[Ljava/lang/Object;", true));
        ri.add(new TypeInsnNode(Opcodes.CHECKCAST, snapDesc));
        ri.add(new FieldInsnNode(Opcodes.PUTFIELD, owner, snapField, snapDesc));
        ri.add(new InsnNode(Opcodes.RETURN));
        rebuild.maxLocals = 3;
        rebuild.maxStack = 3;
        node.methods.add(rebuild);

        int hooked = 0;
        for (MethodNode m : node.methods) {
            if (!"addLightSource".equals(m.name)
                    && !"removeLightSource".equals(m.name)
                    && !"clearLightSources".equals(m.name)) {
                continue;
            }
            for (AbstractInsnNode insn = m.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (insn instanceof MethodInsnNode mi
                        && "java/util/concurrent/locks/ReentrantReadWriteLock$WriteLock".equals(mi.owner)
                        && "unlock".equals(mi.name)
                        && "()V".equals(mi.desc)) {
                    // Insert right before the read-lock/write-lock reload sequence: find aload_0 preceding unlock
                    AbstractInsnNode anchor = insn;
                    for (int k = 0; k < 6 && anchor != null; k++) {
                        anchor = anchor.getPrevious();
                        if (anchor instanceof VarInsnNode vi && vi.getOpcode() == Opcodes.ALOAD && vi.var == 0) {
                            break;
                        }
                    }
                    if (anchor instanceof VarInsnNode vi
                            && vi.getOpcode() == Opcodes.ALOAD
                            && vi.var == 0) {
                        InsnList call = new InsnList();
                        call.add(new VarInsnNode(Opcodes.ALOAD, 0));
                        call.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, owner, rebuildName, "()V", false));
                        m.instructions.insertBefore(anchor, call);
                        hooked++;
                    }
                    break;
                }
            }
        }
        if (hooked < 3) {
            LOGGER.warn("Only hooked {} SodiumDynamicLights mutator unlock site(s); leaving getter untouched", hooked);
            return;
        }

        getter.instructions.clear();
        getter.tryCatchBlocks.clear();
        getter.localVariables = null;
        LabelNode loopInit = new LabelNode();
        LabelNode loopCond = new LabelNode();
        LabelNode loopDone = new LabelNode();
        InsnList gi = getter.instructions;
        gi.add(new VarInsnNode(Opcodes.ALOAD, 0));
        gi.add(new FieldInsnNode(Opcodes.GETFIELD, owner, snapField, snapDesc));
        gi.add(new VarInsnNode(Opcodes.ASTORE, 2));
        gi.add(new VarInsnNode(Opcodes.ALOAD, 2));
        gi.add(new JumpInsnNode(Opcodes.IFNONNULL, loopInit));
        gi.add(new InsnNode(Opcodes.DCONST_0));
        gi.add(new InsnNode(Opcodes.DRETURN));
        gi.add(loopInit);
        gi.add(new FrameNode(Opcodes.F_APPEND, 1, new Object[] {snapDesc}, 0, null));
        gi.add(new InsnNode(Opcodes.DCONST_0));
        gi.add(new VarInsnNode(Opcodes.DSTORE, 3));
        gi.add(new InsnNode(Opcodes.ICONST_0));
        gi.add(new VarInsnNode(Opcodes.ISTORE, 5));
        gi.add(loopCond);
        gi.add(new FrameNode(Opcodes.F_APPEND, 2, new Object[] {Opcodes.DOUBLE, Opcodes.INTEGER}, 0, null));
        gi.add(new VarInsnNode(Opcodes.ILOAD, 5));
        gi.add(new VarInsnNode(Opcodes.ALOAD, 2));
        gi.add(new InsnNode(Opcodes.ARRAYLENGTH));
        gi.add(new JumpInsnNode(Opcodes.IF_ICMPGE, loopDone));
        gi.add(new VarInsnNode(Opcodes.ALOAD, 1));
        gi.add(new VarInsnNode(Opcodes.ALOAD, 2));
        gi.add(new VarInsnNode(Opcodes.ILOAD, 5));
        gi.add(new InsnNode(Opcodes.AALOAD));
        gi.add(new VarInsnNode(Opcodes.DLOAD, 3));
        gi.add(new MethodInsnNode(
                Opcodes.INVOKESTATIC,
                owner,
                "maxDynamicLightLevel",
                "(Lnet/minecraft/core/BlockPos;Ltoni/sodiumdynamiclights/DynamicLightSource;D)D",
                false));
        gi.add(new VarInsnNode(Opcodes.DSTORE, 3));
        gi.add(new IincInsnNode(5, 1));
        gi.add(new JumpInsnNode(Opcodes.GOTO, loopCond));
        gi.add(loopDone);
        gi.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
        gi.add(new VarInsnNode(Opcodes.DLOAD, 3));
        gi.add(new InsnNode(Opcodes.DCONST_0));
        gi.add(new LdcInsnNode(Double.valueOf(15.0)));
        gi.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "net/minecraft/util/Mth", "m_14008_", "(DDD)D", false));
        gi.add(new InsnNode(Opcodes.DRETURN));
        getter.maxLocals = 6;
        getter.maxStack = 6;
        LOGGER.info("Installed lock-free snapshot array on SodiumDynamicLights ({} mutators hooked)", hooked);
    }

    /**
     * Replaces SodiumDynamicLights's cancellable {@code CallbackInfoReturnable<Integer>} return
     * inject on {@code LightDataAccess.getLightmap(int)} with a direct primitive {@code int} call.
     */
    private static void patchSdlLightDataAccess(ClassNode node) {
        final String owner = "me/jellysquid/mods/sodium/client/model/light/data/LightDataAccess";
        for (MethodNode m : node.methods) {
            if (!"getLightmap".equals(m.name) || !"(I)I".equals(m.desc)) {
                continue;
            }
            boolean hasSdl = false;
            boolean hasOtherHandler = false;
            for (AbstractInsnNode insn = m.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (insn instanceof MethodInsnNode mi && mi.name.contains("handler$")) {
                    if (mi.name.contains("sodiumdynamiclights$getLightmap")) {
                        hasSdl = true;
                    } else {
                        hasOtherHandler = true;
                    }
                }
            }
            if (!hasSdl || hasOtherHandler) {
                return;
            }
            m.instructions.clear();
            m.tryCatchBlocks.clear();
            m.localVariables = null;
            LabelNode retLabel = new LabelNode();
            InsnList il = m.instructions;
            il.add(new VarInsnNode(Opcodes.ILOAD, 0));
            il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, owner, "unpackBL", "(I)I", false));
            il.add(new VarInsnNode(Opcodes.ILOAD, 0));
            il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, owner, "unpackLU", "(I)I", false));
            il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "java/lang/Math", "max", "(II)I", false));
            il.add(new VarInsnNode(Opcodes.ILOAD, 0));
            il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, owner, "unpackSL", "(I)I", false));
            il.add(new MethodInsnNode(
                    Opcodes.INVOKESTATIC, "net/minecraft/client/renderer/LightTexture", "m_109885_", "(II)I", false));
            il.add(new VarInsnNode(Opcodes.ISTORE, 1));
            il.add(new MethodInsnNode(
                    Opcodes.INVOKESTATIC,
                    "toni/sodiumdynamiclights/SodiumDynamicLights",
                    "get",
                    "()Ltoni/sodiumdynamiclights/SodiumDynamicLights;",
                    false));
            il.add(new VarInsnNode(Opcodes.ASTORE, 2));
            il.add(new VarInsnNode(Opcodes.ALOAD, 2));
            il.add(new FieldInsnNode(
                    Opcodes.GETFIELD,
                    "toni/sodiumdynamiclights/SodiumDynamicLights",
                    "config",
                    "Ltoni/sodiumdynamiclights/DynamicLightsConfig;"));
            il.add(new MethodInsnNode(
                    Opcodes.INVOKEVIRTUAL,
                    "toni/sodiumdynamiclights/DynamicLightsConfig",
                    "getDynamicLightsMode",
                    "()Ltoni/sodiumdynamiclights/DynamicLightsMode;",
                    false));
            il.add(new MethodInsnNode(
                    Opcodes.INVOKEVIRTUAL,
                    "toni/sodiumdynamiclights/DynamicLightsMode",
                    "isEnabled",
                    "()Z",
                    false));
            il.add(new JumpInsnNode(Opcodes.IFEQ, retLabel));
            il.add(new VarInsnNode(Opcodes.ILOAD, 0));
            il.add(new IntInsnNode(Opcodes.BIPUSH, 30));
            il.add(new InsnNode(Opcodes.IUSHR));
            il.add(new InsnNode(Opcodes.ICONST_1));
            il.add(new InsnNode(Opcodes.IAND));
            il.add(new JumpInsnNode(Opcodes.IFNE, retLabel));
            il.add(new FieldInsnNode(
                    Opcodes.GETSTATIC,
                    "toni/sodiumdynamiclights/util/SodiumDynamicLightHandler",
                    "POS",
                    "Ljava/lang/ThreadLocal;"));
            il.add(new MethodInsnNode(
                    Opcodes.INVOKEVIRTUAL, "java/lang/ThreadLocal", "get", "()Ljava/lang/Object;", false));
            il.add(new TypeInsnNode(Opcodes.CHECKCAST, "net/minecraft/core/BlockPos"));
            il.add(new VarInsnNode(Opcodes.ILOAD, 0));
            il.add(new VarInsnNode(Opcodes.ILOAD, 1));
            il.add(new MethodInsnNode(
                    Opcodes.INVOKESTATIC,
                    "toni/sodiumdynamiclights/util/SodiumDynamicLightHandler",
                    "getLightmap",
                    "(Lnet/minecraft/core/BlockPos;II)I",
                    true));
            il.add(new InsnNode(Opcodes.IRETURN));
            il.add(retLabel);
            il.add(new FrameNode(
                    Opcodes.F_APPEND,
                    2,
                    new Object[] {Opcodes.INTEGER, "toni/sodiumdynamiclights/SodiumDynamicLights"},
                    0,
                    null));
            il.add(new VarInsnNode(Opcodes.ILOAD, 1));
            il.add(new InsnNode(Opcodes.IRETURN));
            m.maxLocals = 3;
            m.maxStack = 4;
            LOGGER.info("Removed CallbackInfoReturnable allocation from LightDataAccess.getLightmap");
            return;
        }
    }

    /**
     * Replaces Iris/Emberlens's cancellable {@code CallbackInfoReturnable} HEAD inject on
     * {@code ItemBlockRenderTypes.getRenderLayers(BlockState)} with a direct helper call.
     */
    private static void patchIrisItemBlockRenderTypes(ClassNode node) {
        final String owner = "net/minecraft/client/renderer/ItemBlockRenderTypes";
        final String helperName = "leakpatches$irisCustomLayers";
        final String helperDesc =
                "(Lnet/minecraft/world/level/block/state/BlockState;)Lnet/minecraftforge/client/ChunkRenderTypeSet;";
        for (MethodNode m : node.methods) {
            if (!"getRenderLayers".equals(m.name) || !helperDesc.equals(m.desc)) {
                continue;
            }
            if (!stripHeadCirInject(m, "iris$setCustomRenderType")) {
                return;
            }
            MethodNode helper = new MethodNode(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC, helperName, helperDesc, null, null);
            LabelNode retNull = new LabelNode();
            InsnList hi = helper.instructions;
            hi.add(new FieldInsnNode(
                    Opcodes.GETSTATIC,
                    "net/irisshaders/iris/shaderpack/materialmap/WorldRenderingSettings",
                    "INSTANCE",
                    "Lnet/irisshaders/iris/shaderpack/materialmap/WorldRenderingSettings;"));
            hi.add(new MethodInsnNode(
                    Opcodes.INVOKEVIRTUAL,
                    "net/irisshaders/iris/shaderpack/materialmap/WorldRenderingSettings",
                    "getBlockTypeIds",
                    "()Ljava/util/Map;",
                    false));
            hi.add(new VarInsnNode(Opcodes.ASTORE, 1));
            hi.add(new VarInsnNode(Opcodes.ALOAD, 1));
            hi.add(new JumpInsnNode(Opcodes.IFNULL, retNull));
            hi.add(new VarInsnNode(Opcodes.ALOAD, 1));
            hi.add(new FieldInsnNode(
                    Opcodes.GETSTATIC,
                    "net/minecraftforge/registries/ForgeRegistries",
                    "BLOCKS",
                    "Lnet/minecraftforge/registries/IForgeRegistry;"));
            hi.add(new VarInsnNode(Opcodes.ALOAD, 0));
            hi.add(new MethodInsnNode(
                    Opcodes.INVOKEVIRTUAL,
                    "net/minecraft/world/level/block/state/BlockState",
                    "m_60734_",
                    "()Lnet/minecraft/world/level/block/Block;",
                    false));
            hi.add(new MethodInsnNode(
                    Opcodes.INVOKEINTERFACE,
                    "net/minecraftforge/registries/IForgeRegistry",
                    "getDelegateOrThrow",
                    "(Ljava/lang/Object;)Lnet/minecraft/core/Holder$Reference;",
                    true));
            hi.add(new MethodInsnNode(
                    Opcodes.INVOKEINTERFACE,
                    "java/util/Map",
                    "get",
                    "(Ljava/lang/Object;)Ljava/lang/Object;",
                    true));
            hi.add(new TypeInsnNode(Opcodes.CHECKCAST, "net/minecraftforge/client/ChunkRenderTypeSet"));
            hi.add(new InsnNode(Opcodes.ARETURN));
            hi.add(retNull);
            hi.add(new FrameNode(Opcodes.F_APPEND, 1, new Object[] {"java/util/Map"}, 0, null));
            hi.add(new InsnNode(Opcodes.ACONST_NULL));
            hi.add(new InsnNode(Opcodes.ARETURN));
            helper.maxLocals = 2;
            helper.maxStack = 3;
            node.methods.add(helper);

            LabelNode skip = new LabelNode();
            InsnList head = new InsnList();
            head.add(new VarInsnNode(Opcodes.ALOAD, 0));
            head.add(new MethodInsnNode(Opcodes.INVOKESTATIC, owner, helperName, helperDesc, false));
            head.add(new InsnNode(Opcodes.DUP));
            head.add(new JumpInsnNode(Opcodes.IFNULL, skip));
            head.add(new InsnNode(Opcodes.ARETURN));
            head.add(skip);
            head.add(new FrameNode(
                    Opcodes.F_SAME1, 0, null, 1, new Object[] {"net/minecraftforge/client/ChunkRenderTypeSet"}));
            head.add(new InsnNode(Opcodes.POP));
            m.instructions.insert(head);
            m.maxStack = Math.max(m.maxStack, 3);
            LOGGER.info("Removed CallbackInfoReturnable allocation from ItemBlockRenderTypes.getRenderLayers");
            return;
        }
    }

    /**
     * Replaces Enhanced Block Entities's cancellable {@code CallbackInfoReturnable} HEAD inject on
     * {@code BlockBehaviour$BlockStateBase.getRenderShape()} with a direct {@code Set.contains} check.
     */
    private static void patchEbeBlockStateRenderShape(ClassNode node) {
        final String owner = "net/minecraft/world/level/block/state/BlockBehaviour$BlockStateBase";
        for (MethodNode m : node.methods) {
            if (!"m_60799_".equals(m.name) || !"()Lnet/minecraft/world/level/block/RenderShape;".equals(m.desc)) {
                continue;
            }
            if (!stripHeadCirInject(m, "enhanced_bes$overrideRenderType")) {
                return;
            }
            LabelNode skip = new LabelNode();
            InsnList head = new InsnList();
            head.add(new FieldInsnNode(
                    Opcodes.GETSTATIC,
                    "foundationgames/enhancedblockentities/EnhancedBlockEntityRegistry",
                    "BLOCKS",
                    "Ljava/util/Set;"));
            head.add(new VarInsnNode(Opcodes.ALOAD, 0));
            head.add(new MethodInsnNode(
                    Opcodes.INVOKEVIRTUAL, owner, "m_60734_", "()Lnet/minecraft/world/level/block/Block;", false));
            head.add(new MethodInsnNode(
                    Opcodes.INVOKEINTERFACE, "java/util/Set", "contains", "(Ljava/lang/Object;)Z", true));
            head.add(new JumpInsnNode(Opcodes.IFEQ, skip));
            head.add(new FieldInsnNode(
                    Opcodes.GETSTATIC,
                    "net/minecraft/world/level/block/RenderShape",
                    "MODEL",
                    "Lnet/minecraft/world/level/block/RenderShape;"));
            head.add(new InsnNode(Opcodes.ARETURN));
            head.add(skip);
            head.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
            m.instructions.insert(head);
            m.maxStack = Math.max(m.maxStack, 2);
            LOGGER.info("Removed CallbackInfoReturnable allocation from BlockStateBase.getRenderShape");
            return;
        }
    }

    /**
     * Strips a single leading Mixin {@code @Inject(at = HEAD, cancellable = true)} block calling
     * {@code handlerSubstring} if it is the sole handler in {@code m} and its {@code cir} local is
     * unused after the skip target. Returns {@code true} if stripped.
     */
    private static boolean stripHeadCirInject(MethodNode m, String handlerSubstring) {
        final String cirType = "org/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable";
        MethodInsnNode handlerCall = null;
        int handlerCount = 0;
        for (AbstractInsnNode insn = m.instructions.getFirst(); insn != null; insn = insn.getNext()) {
            if (insn instanceof MethodInsnNode mi && mi.name.contains("handler$")) {
                handlerCount++;
                if (mi.name.contains(handlerSubstring)) {
                    handlerCall = mi;
                }
            }
        }
        if (handlerCall == null || handlerCount != 1) {
            return false;
        }
        // Find the leading NEW CallbackInfoReturnable before handlerCall.
        AbstractInsnNode newCir = handlerCall;
        while (newCir != null) {
            if (newCir instanceof TypeInsnNode ti
                    && ti.getOpcode() == Opcodes.NEW
                    && cirType.equals(ti.desc)) {
                break;
            }
            newCir = newCir.getPrevious();
        }
        if (newCir == null) {
            return false;
        }
        // Find the IFEQ skipLabel after handlerCall following isCancelled().
        JumpInsnNode ifEq = null;
        int cirSlot = -1;
        for (AbstractInsnNode cur = handlerCall.getPrevious(); cur != null && cur != newCir; cur = cur.getPrevious()) {
            if (cur instanceof VarInsnNode vi && (vi.getOpcode() == Opcodes.ALOAD || vi.getOpcode() == Opcodes.ASTORE)) {
                cirSlot = vi.var;
                break;
            }
        }
        for (AbstractInsnNode cur = handlerCall.getNext(); cur != null; cur = cur.getNext()) {
            if (cur instanceof MethodInsnNode mi
                    && cirType.equals(mi.owner)
                    && "isCancelled".equals(mi.name)
                    && cur.getNext() instanceof JumpInsnNode ji
                    && ji.getOpcode() == Opcodes.IFEQ) {
                ifEq = ji;
                break;
            }
        }
        if (ifEq == null || cirSlot < 0) {
            return false;
        }
        LabelNode skipTarget = ifEq.label;
        // Verify skipTarget appears after ifEq and cirSlot is not referenced past skipTarget.
        boolean foundTarget = false;
        for (AbstractInsnNode cur = ifEq.getNext(); cur != null; cur = cur.getNext()) {
            if (cur == skipTarget) {
                foundTarget = true;
                continue;
            }
            if (foundTarget && cur instanceof VarInsnNode vi && vi.var == cirSlot) {
                return false;
            }
        }
        if (!foundTarget) {
            return false;
        }
        // Remove [newCir .. skipTarget) leaving skipTarget in place for any line/local metadata.
        AbstractInsnNode cur = newCir;
        while (cur != null && cur != skipTarget) {
            AbstractInsnNode next = cur.getNext();
            m.instructions.remove(cur);
            cur = next;
        }
        // Drop any FrameNode immediately at/after skipTarget (it may describe the removed cir local).
        for (AbstractInsnNode scan = skipTarget.getNext(); scan != null; ) {
            if (scan instanceof FrameNode) {
                AbstractInsnNode next = scan.getNext();
                m.instructions.remove(scan);
                scan = next;
                continue;
            }
            if (scan instanceof LabelNode) {
                scan = scan.getNext();
                continue;
            }
            break;
        }
        return true;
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
            // Patch requeue addItem calls (DH 3.3.3 debounce/rejection + DH 3.5.0 rejection).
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
                InsnList backoff = new InsnList();
                backoff.add(new VarInsnNode(Opcodes.ALOAD, 0));
                backoff.add(new FieldInsnNode(Opcodes.GETFIELD, mgrOwner, "preUpdateQueue", queueDesc));
                backoff.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, queueOwner, "isEmpty", "()Z", false));
                if (i == 0 && addCalls.size() > 1) {
                    backoff.add(new VarInsnNode(Opcodes.LLOAD, 2));
                    backoff.add(new FieldInsnNode(Opcodes.GETSTATIC, mgrOwner, "UPDATE_DEBOUNCE_NANOS", "J"));
                    backoff.add(new MethodInsnNode(
                            Opcodes.INVOKESTATIC,
                            "dev/leakpatches/DistantHorizonsPatch",
                            "parkForDebounceIfEmpty",
                            "(ZJJ)V",
                            false));
                } else {
                    backoff.add(new MethodInsnNode(
                            Opcodes.INVOKESTATIC,
                            "dev/leakpatches/DistantHorizonsPatch",
                            "parkShortIfEmpty",
                            "(Z)V",
                            false));
                }
                method.instructions.insert(call, backoff);
                patched++;
            }

            // DH 3.5.0 returns early after peekClosest() without requeuing, busy-spinning runQueueingLoop().
            int earlyReturns = 0;
            List<AbstractInsnNode> debounceReturns = new ArrayList<>();
            List<AbstractInsnNode> shortReturns = new ArrayList<>();
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (insn.getOpcode() != Opcodes.RETURN) {
                    continue;
                }
                AbstractInsnNode prev = prevRealInsn(insn);
                if (prev == null || !(prev instanceof JumpInsnNode jump)) {
                    continue;
                }
                if (jump.getOpcode() == Opcodes.IFGE) {
                    AbstractInsnNode cmp = prevRealInsn(jump);
                    AbstractInsnNode getDebounce = cmp != null ? prevRealInsn(cmp) : null;
                    if (cmp != null
                            && cmp.getOpcode() == Opcodes.LCMP
                            && getDebounce instanceof FieldInsnNode fi
                            && fi.getOpcode() == Opcodes.GETSTATIC
                            && mgrOwner.equals(fi.owner)
                            && "UPDATE_DEBOUNCE_NANOS".equals(fi.name)) {
                        debounceReturns.add(insn);
                    }
                } else if (jump.getOpcode() == Opcodes.IF_ICMPLE || jump.getOpcode() == Opcodes.IFNONNULL) {
                    shortReturns.add(insn);
                }
            }
            for (AbstractInsnNode ret : debounceReturns) {
                InsnList backoff = new InsnList();
                backoff.add(new VarInsnNode(Opcodes.ALOAD, 0));
                backoff.add(new FieldInsnNode(Opcodes.GETFIELD, mgrOwner, "preUpdateQueue", queueDesc));
                backoff.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, queueOwner, "isEmpty", "()Z", false));
                backoff.add(new VarInsnNode(Opcodes.LLOAD, 2));
                backoff.add(new FieldInsnNode(Opcodes.GETSTATIC, mgrOwner, "UPDATE_DEBOUNCE_NANOS", "J"));
                backoff.add(new MethodInsnNode(
                        Opcodes.INVOKESTATIC,
                        "dev/leakpatches/DistantHorizonsPatch",
                        "parkForDebounceIfEmpty",
                        "(ZJJ)V",
                        false));
                method.instructions.insertBefore(ret, backoff);
                earlyReturns++;
            }
            for (AbstractInsnNode ret : shortReturns) {
                InsnList backoff = new InsnList();
                backoff.add(new VarInsnNode(Opcodes.ALOAD, 0));
                backoff.add(new FieldInsnNode(Opcodes.GETFIELD, mgrOwner, "preUpdateQueue", queueDesc));
                backoff.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, queueOwner, "isEmpty", "()Z", false));
                backoff.add(new MethodInsnNode(
                        Opcodes.INVOKESTATIC,
                        "dev/leakpatches/DistantHorizonsPatch",
                        "parkShortIfEmpty",
                        "(Z)V",
                        false));
                method.instructions.insertBefore(ret, backoff);
                earlyReturns++;
            }

            method.maxStack = Math.max(method.maxStack, 6);
            int total = patched + earlyReturns;
            if (total > 0) {
                LOGGER.info(
                        "Added debounce backoff to DH ChunkUpdateQueueManager ({} requeue, {} early-return site(s))",
                        patched,
                        earlyReturns);
            } else {
                LOGGER.warn("Did not find DH ChunkUpdateQueueManager.tryDispatchReadyChunkUpdate spin sites");
            }
            return;
        }
        LOGGER.warn("Did not find DH ChunkUpdateQueueManager.tryDispatchReadyChunkUpdate");
    }

    private static AbstractInsnNode prevRealInsn(AbstractInsnNode insn) {
        AbstractInsnNode p = insn.getPrevious();
        while (p != null && (p.getOpcode() < 0)) {
            p = p.getPrevious();
        }
        return p;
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
