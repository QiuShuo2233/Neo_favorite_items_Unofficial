package mycraft.yuyears.neofavoriteitems.bootstrap;

import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import static org.objectweb.asm.Opcodes.*;

final class SorterHooks extends HookCode {
    static boolean quarkSwap(MethodNode m, boolean offhand) {
        String args = offhand ? "(" + PLAYER + "I)" : "(Lnet/minecraft/inventory/IInventory;II)";
        if (!m.name.equals(offhand ? "switchItems" : "swap") || !m.desc.equals(args + "V")) return false;
        int writes = 0;
        for (AbstractInsnNode ins : m.instructions.toArray()) {
            if (!(ins instanceof MethodInsnNode)) continue;
            MethodInsnNode call = (MethodInsnNode)ins;
            if (!(call.name.equals("func_70299_a") || call.name.equals("setInventorySlotContents")) || !call.desc.equals("(I" + STACK + ")V") || ++writes != 2) continue;
            InsnList done = new InsnList();
            done.add(new VarInsnNode(ALOAD, offhand ? 0 : 1));
            done.add(new VarInsnNode(ILOAD, offhand ? 1 : 2));
            if (!offhand) done.add(new VarInsnNode(ILOAD, 3));
            done.add(new MethodInsnNode(INVOKESTATIC, PKG + "FavoriteMove", offhand ? "offhand" : "swapped", args + "V", false));
            m.instructions.insert(ins, done);
            m.maxStack = Math.max(m.maxStack, 3);
        }
        if (writes != 2) return false;
        return add(m, SORTER, offhand ? "offhand" : "hotbar", args + "Z", offhand ? 0 : 1, false);
    }

    static boolean quarkRange(MethodNode m) {
        if (!m.name.equals("sortInventory") || !m.desc.equals("(" + HANDLER + "II)V")) return false;
        String range = SORTER + "$Range";
        InsnList code = new InsnList();
        code.add(new VarInsnNode(ALOAD, 0));
        code.add(new VarInsnNode(ILOAD, 1));
        code.add(new VarInsnNode(ILOAD, 2));
        code.add(new MethodInsnNode(INVOKESTATIC, SORTER, "range", "(" + HANDLER + "II)L" + range + ";", false));
        code.add(new InsnNode(DUP));
        code.add(new FieldInsnNode(GETFIELD, range, "handler", HANDLER));
        code.add(new VarInsnNode(ASTORE, 0));
        code.add(new InsnNode(DUP));
        code.add(new FieldInsnNode(GETFIELD, range, "start", "I"));
        code.add(new VarInsnNode(ISTORE, 1));
        code.add(new FieldInsnNode(GETFIELD, range, "end", "I"));
        code.add(new VarInsnNode(ISTORE, 2));
        m.instructions.insert(code);
        m.maxStack = Math.max(m.maxStack, 3);
        return true;
    }

    static boolean quarkDropoff(MethodNode m, String target) {
        if (!m.name.equals("insert") || !m.desc.equals("(" + STACK + "Lvazkii/quark/base/handler/DropoffHandler$DropoffPredicate;)" + STACK)) return false;
        InsnList code = new InsnList();
        code.add(new VarInsnNode(ALOAD, 0));
        code.add(new FieldInsnNode(GETFIELD, target.replace('.', '/'), "player", PLAYER));
        code.add(new VarInsnNode(ALOAD, 1));
        code.add(new MethodInsnNode(INVOKESTATIC, SORTER, "dropoff", "(" + PLAYER + STACK + ")Z", false));
        LabelNode pass = new LabelNode();
        code.add(new JumpInsnNode(IFEQ, pass));
        code.add(new VarInsnNode(ALOAD, 1));
        code.add(new InsnNode(ARETURN));
        code.add(pass);
        code.add(new FrameNode(F_SAME, 0, null, 0, null));
        m.instructions.insert(code);
        m.maxStack = Math.max(m.maxStack, 2);
        return true;
    }

    static boolean invTweaks(MethodNode m, String target) {
        String owner = target.replace('.', '/');
        if (m.name.equals("getFirstEmptyIndex") && m.desc.equals("(" + SECTION + ")I")) {
            for (AbstractInsnNode n : m.instructions.toArray()) if (n.getOpcode() == IRETURN) {
                InsnList code = new InsnList();
                code.add(new VarInsnNode(ALOAD, 0));
                code.add(new VarInsnNode(ALOAD, 0));
                code.add(new FieldInsnNode(GETFIELD, owner, "slotRefs", "Ljava/util/Map;"));
                code.add(new VarInsnNode(ALOAD, 1));
                code.add(new MethodInsnNode(INVOKESTATIC, SORTER, "nextEmpty", "(ILjava/lang/Object;Ljava/util/Map;Ljava/lang/Object;)I", false));
                m.instructions.insertBefore(n, code);
            }
            m.maxStack = Math.max(m.maxStack, 4);
            return true;
        }
        String prefix = "(" + SECTION + "I" + SECTION + "I";
        if (!(m.name.equals("move") && m.desc.equals(prefix + ")Z")) &&
            !(m.name.equals("moveSome") && m.desc.equals(prefix + "I)Z"))) return false;
        InsnList code = new InsnList();
        code.add(new VarInsnNode(ALOAD, 0));
        code.add(new FieldInsnNode(GETFIELD, owner, "slotRefs", "Ljava/util/Map;"));
        for (int i = 1; i <= 4; i++) code.add(new VarInsnNode((i & 1) == 1 ? ALOAD : ILOAD, i));
        code.add(new MethodInsnNode(INVOKESTATIC, SORTER, "blockMove", "(Ljava/util/Map;Ljava/lang/Object;ILjava/lang/Object;I)Z", false));
        LabelNode pass = new LabelNode();
        code.add(new JumpInsnNode(IFEQ, pass));
        code.add(new InsnNode(ICONST_0));
        code.add(new InsnNode(IRETURN));
        code.add(pass);
        code.add(new FrameNode(F_SAME, 0, null, 0, null));
        m.instructions.insert(code);
        m.maxStack = Math.max(m.maxStack, 5);
        return true;
    }

    static boolean mouse(MethodNode m, String target) {
        if(m.name.equals("findWheelApplicableSlot") && m.desc.equals("(Ljava/util/List;Lnet/minecraft/inventory/Slot;Z)Lnet/minecraft/inventory/Slot;")){
            InsnList path=new InsnList();
            path.add(new VarInsnNode(ALOAD,0));path.add(new VarInsnNode(ALOAD,1));path.add(new VarInsnNode(ILOAD,2));
            path.add(new MethodInsnNode(INVOKESTATIC,CLIENT,"wheelCandidates","(Ljava/util/List;Lnet/minecraft/inventory/Slot;Z)Ljava/util/List;",false));
            path.add(new VarInsnNode(ASTORE,0));m.instructions.insert(path);m.maxStack=Math.max(m.maxStack,3);return true;
        }
        return m.name.equals("onMouseInput") && m.desc.equals("()V") &&
            add(m, CLIENT, "capturingMouse", "()Z", 0, false);
    }
    static boolean sort(MethodNode m, String target) {
        if (!m.name.equals("sort") || !m.desc.equals("()V")) return false;
        InsnList freeze = new InsnList();
        freeze.add(new VarInsnNode(ALOAD, 0));
        freeze.add(new MethodInsnNode(INVOKESTATIC, SORTER, "freeze", "(Ljava/lang/Object;)V", false));
        m.instructions.insert(freeze);
        m.maxStack = Math.max(m.maxStack, 1);
        return true;
    }
}
