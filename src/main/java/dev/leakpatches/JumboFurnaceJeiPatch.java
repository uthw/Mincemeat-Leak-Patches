package dev.leakpatches;

import static org.objectweb.asm.Opcodes.*;

import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** Emit JEI interface calls directly so optional JEI types stay out of the plugin classpath. */
final class JumboFurnaceJeiPatch {
    private static final String GUI = "mezz/jei/api/helpers/IGuiHelper";
    private static final String STATIC = "mezz/jei/api/gui/drawable/IDrawableStatic";
    private static final String ANIMATED = "mezz/jei/api/gui/drawable/IDrawableAnimated";
    private static final String INPUT = "leakpatches$inputSlot";
    private static final String OUTPUT = "leakpatches$outputSlot";

    static void apply(ClassNode node) {
        boolean smelting = node.name.endsWith("/JumboSmeltingCategory");
        MethodNode init = null;
        MethodNode draw = null;
        for (MethodNode method : node.methods) {
            if ("<init>".equals(method.name) && ("(L" + GUI + ";)V").equals(method.desc)) init = method;
            if ("draw".equals(method.name) && method.desc.startsWith("(Lcommoble/jumbofurnace/")) draw = method;
        }
        if (init == null || draw == null) return;

        // Replace only the texture expressions. Keep the icon, config lookup and original
        // 300-tick animation over the empty flame, plus the category's text rendering.
        AbstractInsnNode texture = null;
        for (AbstractInsnNode insn : init.instructions.toArray()) {
            if (!(insn instanceof FieldInsnNode field)) continue;
            if (field.getOpcode() == GETSTATIC && field.name.equals("JEI_RECIPE_TEXTURE")) texture = field;
            if (texture == null || field.getOpcode() != PUTFIELD) continue;

            MethodNode replacement = new MethodNode();
            switch (field.name) {
                case "background" -> {
                    replacement.visitIntInsn(BIPUSH, 116);
                    replacement.visitIntInsn(BIPUSH, smelting ? 54 : 106);
                    gui(replacement, "createBlankDrawable", "II", STATIC);
                }
                case "arrow" -> {
                    // Copy the original jumboFurnaceCookTime().get().intValue() expression
                    // between drawableBuilder(...) and StartDirection.LEFT.
                    boolean copying = false;
                    for (AbstractInsnNode n = texture; n != field; n = n.getNext()) {
                        if (n instanceof MethodInsnNode call
                                && call.name.equals("drawableBuilder")) {
                            copying = true;
                        } else if (n instanceof FieldInsnNode f && f.name.equals("LEFT")) {
                            break;
                        } else if (copying && n.getOpcode() >= 0) {
                            n.accept(replacement);
                        }
                    }
                    gui(replacement, "createAnimatedRecipeArrow", "I", ANIMATED);
                }
                case "staticFlame" -> gui(replacement, "getRecipeFlameFilled", "", STATIC);
                case "backgroundFlame" -> gui(replacement, "getRecipeFlameEmpty", "", STATIC);
                default -> { return; }
            }
            while (texture != field) {
                AbstractInsnNode next = texture.getNext();
                if (texture.getOpcode() >= 0) init.instructions.remove(texture);
                texture = next;
            }
            init.instructions.insertBefore(field, replacement.instructions);
            texture = null;
        }

        // addSlot positions the 16x16 item only. Draw frames once, before the typed draw body.
        MethodNode slots = new MethodNode();
        MethodNode frames = new MethodNode();
        if (smelting) {
            slot(node, slots, INPUT, "getSlotDrawable");
            for (int y = 0; y < 54; y += 18) {
                for (int x = 0; x < 54; x += 18) frame(frames, node.name, INPUT, x, y);
            }
        }
        slot(node, slots, OUTPUT, "getOutputSlot");
        // 26x26 frame around (95,19) or (50,5), with a five-pixel inset.
        frame(frames, node.name, OUTPUT, smelting ? 90 : 45, smelting ? 14 : 0);
        AbstractInsnNode end = init.instructions.getLast();
        while (end.getOpcode() < 0) end = end.getPrevious();
        init.instructions.insertBefore(end, slots.instructions);
        draw.instructions.insert(frames.instructions);
    }

    private static void gui(MethodVisitor mv, String method, String args, String result) {
        mv.visitMethodInsn(INVOKEINTERFACE, GUI, method, "(" + args + ")L" + result + ";", true);
    }

    private static void slot(ClassNode node, MethodVisitor mv, String field, String getter) {
        node.fields.add(new FieldNode(ACC_PRIVATE | ACC_FINAL, field, "L" + STATIC + ";", null, null));
        mv.visitVarInsn(ALOAD, 0);
        mv.visitVarInsn(ALOAD, 1);
        gui(mv, getter, "", STATIC);
        mv.visitFieldInsn(PUTFIELD, node.name, field, "L" + STATIC + ";");
    }

    private static void frame(MethodVisitor mv, String owner, String field, int x, int y) {
        mv.visitVarInsn(ALOAD, 0);
        mv.visitFieldInsn(GETFIELD, owner, field, "L" + STATIC + ";");
        mv.visitVarInsn(ALOAD, 3);
        mv.visitIntInsn(BIPUSH, x);
        mv.visitIntInsn(BIPUSH, y);
        mv.visitMethodInsn(INVOKEINTERFACE, STATIC, "draw", "(Lnet/minecraft/client/gui/GuiGraphics;II)V", true);
    }
}
