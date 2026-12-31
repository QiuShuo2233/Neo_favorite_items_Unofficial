package mycraft.yuyears.neofavoriteitems.bootstrap;

import org.objectweb.asm.tree.*;
import static org.objectweb.asm.Opcodes.*;

final class HookAdapter {
    interface Patch { boolean apply(MethodNode method, String target); }

    final String target;
    final int expected;
    final boolean core;
    final Patch patch;
    private final String[] flags;

    HookAdapter(String target, int expected, Patch patch, String... flags) {
        this.target = target;
        this.expected = expected;
        this.patch = patch;
        this.flags = flags;
        core = target.startsWith("net.minecraft.") || target.startsWith("net.minecraftforge.");
    }

    // The caller owns a private tree. Never add a capability until every method matched.
    int apply(ClassNode node) {
        if (!node.name.equals(target.replace('.', '/'))) throw new IllegalStateException("Different class name");
        int count = 0;
        for (Object o : node.methods) {
            MethodNode m = (MethodNode)o;
            if ((m.access & (ACC_NATIVE | ACC_ABSTRACT)) == 0 && patch.apply(m, target)) count++;
        }
        if (count != expected) return count;
        if (target.equals("ae2.util.inv.PlayerInternalInventory")) StorageHooks.aeOwner(node);
        for (String flag : flags) {
            for (Object field : node.fields)
                if (flag.equals(((FieldNode)field).name)) throw new IllegalStateException("Duplicate " + flag);
            int access = flag.equals("nfi15$merge") ? ACC_PRIVATE : ACC_PUBLIC;
            node.fields.add(new FieldNode(access | ACC_STATIC | ACC_FINAL | ACC_SYNTHETIC, flag, "Z", null, 1));
        }
        return count;
    }
}
