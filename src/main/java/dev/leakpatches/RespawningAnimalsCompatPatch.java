package dev.leakpatches;

import java.util.function.Predicate;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TryCatchBlockNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * ASM bytecode patches for Quark custom MobCategory registration and Respawning Animals
 * compatibility with Alex's Caves, Ice and Fire CE, and Savage &amp; Ravage.
 */
public final class RespawningAnimalsCompatPatch {
    private static final Logger LOGGER = LoggerFactory.getLogger("leakpatches");
    private static final String QUARK_CATS = "dev/leakpatches/QuarkMobCategories";
    private static final String RA_COMPAT = "dev/leakpatches/RespawningAnimalsCompat";
    private static final String MOB_CATEGORY_DESC = "Lnet/minecraft/world/entity/MobCategory;";
    private static final String MOB_SPAWN_TYPE_DESC = "Lnet/minecraft/world/entity/MobSpawnType;";
    private static final String ENTITY_DESC = "Lnet/minecraft/world/entity/Entity;";
    private static final String ENTITY_TYPE_DESC = "Lnet/minecraft/world/entity/EntityType;";

    private RespawningAnimalsCompatPatch() {}

    public static void patchQuarkModule(ClassNode node, String fieldName) {
        for (MethodNode method : node.methods) {
            if (!"register".equals(method.name)
                    || !"(Lorg/violetmoon/zeta/event/load/ZRegister;)V".equals(method.desc)) {
                continue;
            }
            int replaced = 0;
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (insn instanceof FieldInsnNode fi
                        && fi.getOpcode() == Opcodes.GETSTATIC
                        && "net/minecraft/world/entity/MobCategory".equals(fi.owner)
                        && MOB_CATEGORY_DESC.equals(fi.desc)
                        && ("CREATURE".equals(fi.name) || "MONSTER".equals(fi.name))) {
                    fi.owner = QUARK_CATS;
                    fi.name = fieldName;
                    replaced++;
                }
            }
            LOGGER.info("Assigned Quark category {} in {}.register ({} references updated)",
                    fieldName, node.name, replaced);
            return;
        }
        LOGGER.warn("{}.register(ZRegister) not found; skipping Quark category patch", node.name);
    }

    public static void patchStonelingClassification(ClassNode node) {
        String desc = "(Z)" + MOB_CATEGORY_DESC;
        for (MethodNode method : node.methods) {
            if (!"getClassification".equals(method.name) || !desc.equals(method.desc)) {
                continue;
            }
            int replaced = 0;
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (insn instanceof FieldInsnNode fi
                        && fi.getOpcode() == Opcodes.GETSTATIC
                        && "net/minecraft/world/entity/MobCategory".equals(fi.owner)
                        && MOB_CATEGORY_DESC.equals(fi.desc)
                        && "MONSTER".equals(fi.name)) {
                    fi.owner = QUARK_CATS;
                    fi.name = "STONELING";
                    replaced++;
                }
            }
            LOGGER.info("Assigned Quark category STONELING in {}.getClassification ({} references updated)",
                    node.name, replaced);
            return;
        }
        LOGGER.warn("{}.getClassification(boolean) not found; skipping Stoneling classification patch", node.name);
    }

    public static void patchAnimalSpawningHandler(ClassNode node) {
        boolean patchedSpawn = false;
        boolean patchedCat = false;
        for (MethodNode method : node.methods) {
            if ("onEntitySpawn".equals(method.name)
                    && ("(" + ENTITY_DESC + "Lnet/minecraft/server/level/ServerLevel;" + MOB_SPAWN_TYPE_DESC
                            + ")Lfuzs/puzzleslib/api/event/v1/core/EventResult;").equals(method.desc)) {
                patchedSpawn = patchOnEntitySpawn(method);
            } else if ("applyCorrectMobCategory".equals(method.name)
                    && ("(" + ENTITY_TYPE_DESC + ")V").equals(method.desc)) {
                patchedCat = patchApplyCorrectMobCategory(method);
            }
        }
        if (!patchedSpawn) {
            LOGGER.warn("AnimalSpawningHandler.onEntitySpawn pattern not found; skipping spawn guard");
        }
        if (!patchedCat) {
            LOGGER.warn("AnimalSpawningHandler.applyCorrectMobCategory not found; skipping recategorize guard");
        }
    }

    private static boolean patchOnEntitySpawn(MethodNode method) {
        // Matches:
        //   aload_2
        //   getstatic MobSpawnType.CHUNK_GENERATION
        //   if_acmpne <label>
        for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
            if (insn instanceof FieldInsnNode fi
                    && fi.getOpcode() == Opcodes.GETSTATIC
                    && "net/minecraft/world/entity/MobSpawnType".equals(fi.owner)
                    && ("CHUNK_GENERATION".equals(fi.name) || "f_36385_".equals(fi.name))
                    && MOB_SPAWN_TYPE_DESC.equals(fi.desc)) {
                AbstractInsnNode prev = fi.getPrevious();
                AbstractInsnNode next = fi.getNext();
                if (prev instanceof VarInsnNode loadSpawnType
                        && loadSpawnType.getOpcode() == Opcodes.ALOAD
                        && loadSpawnType.var == 2
                        && next instanceof JumpInsnNode jump
                        && jump.getOpcode() == Opcodes.IF_ACMPNE) {
                    InsnList replacement = new InsnList();
                    replacement.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    replacement.add(new VarInsnNode(Opcodes.ALOAD, 2));
                    replacement.add(new MethodInsnNode(
                            Opcodes.INVOKESTATIC,
                            RA_COMPAT,
                            "shouldInterceptChunkGen",
                            "(" + ENTITY_DESC + MOB_SPAWN_TYPE_DESC + ")Z",
                            false));
                    replacement.add(new JumpInsnNode(Opcodes.IFEQ, jump.label));
                    method.instructions.insertBefore(loadSpawnType, replacement);
                    method.instructions.remove(loadSpawnType);
                    method.instructions.remove(fi);
                    method.instructions.remove(jump);
                    method.maxStack = Math.max(method.maxStack, 3);
                    LOGGER.info("Guarded RespawningAnimals AnimalSpawningHandler.onEntitySpawn");
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean patchApplyCorrectMobCategory(MethodNode method) {
        LabelNode proceed = new LabelNode();
        InsnList head = new InsnList();
        head.add(new VarInsnNode(Opcodes.ALOAD, 0));
        head.add(new MethodInsnNode(
                Opcodes.INVOKESTATIC,
                RA_COMPAT,
                "shouldRecategorize",
                "(" + ENTITY_TYPE_DESC + ")Z",
                false));
        head.add(new JumpInsnNode(Opcodes.IFNE, proceed));
        head.add(new InsnNode(Opcodes.RETURN));
        head.add(proceed);
        head.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
        method.instructions.insert(head);
        method.maxStack = Math.max(method.maxStack, 1);
        LOGGER.info("Guarded RespawningAnimals AnimalSpawningHandler.applyCorrectMobCategory");
        return true;
    }

    public static void wrapMethods(ClassNode node, Predicate<MethodNode> matcher) {
        int wrapped = 0;
        for (MethodNode method : node.methods) {
            if (!matcher.test(method) || method.instructions.size() == 0) {
                continue;
            }
            if ((method.access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_NATIVE)) != 0) {
                continue;
            }
            wrapWithModdedChunkGen(method);
            wrapped++;
            LOGGER.info("Wrapped {}.{} with RespawningAnimals CHUNK_GENERATION guard", node.name, method.name);
        }
        if (wrapped == 0) {
            LOGGER.warn("No matching methods found to wrap in {}", node.name);
        }
    }

    private static void wrapWithModdedChunkGen(MethodNode method) {
        // Insert exit call before every original return instruction so operand stack & frames stay intact.
        for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; ) {
            AbstractInsnNode next = insn.getNext();
            int op = insn.getOpcode();
            if (op >= Opcodes.IRETURN && op <= Opcodes.RETURN) {
                method.instructions.insertBefore(
                        insn,
                        new MethodInsnNode(Opcodes.INVOKESTATIC, RA_COMPAT, "exitModdedChunkGen", "()V", false));
            }
            insn = next;
        }

        LabelNode start = new LabelNode();
        LabelNode end = new LabelNode();
        LabelNode handler = new LabelNode();

        InsnList head = new InsnList();
        head.add(new MethodInsnNode(Opcodes.INVOKESTATIC, RA_COMPAT, "enterModdedChunkGen", "()V", false));
        head.add(start);
        method.instructions.insert(head);

        InsnList tail = new InsnList();
        tail.add(end);
        tail.add(handler);
        tail.add(new FrameNode(
                Opcodes.F_FULL, 0, new Object[0], 1, new Object[] {"java/lang/Throwable"}));
        tail.add(new MethodInsnNode(Opcodes.INVOKESTATIC, RA_COMPAT, "exitModdedChunkGen", "()V", false));
        tail.add(new InsnNode(Opcodes.ATHROW));
        method.instructions.add(tail);

        // Append after existing handlers so inner try/catch blocks run first.
        method.tryCatchBlocks.add(new TryCatchBlockNode(start, end, handler, null));
        method.maxStack = Math.max(method.maxStack, 1);
    }
}
