package mycraft.yuyears.neofavoriteitems.bootstrap;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.ClassNode;

public final class ClickTransformer implements IClassTransformer {
    @Override public byte[] transform(String raw, String name, byte[] bytes) {
        if (name == null || bytes == null) return bytes;
        HookAdapter hook = HookRegistry.get(name);
        if (hook == null) {
            if(name.startsWith("mycraft.yuyears.neofavoriteitems.")||!GenericHooks.possible(bytes))return bytes;
            try{
                ClassNode copy=new ClassNode();
                new ClassReader(bytes).accept(copy,0);
                int n=GenericHooks.apply(copy);
                if(n==0)return bytes;
                ClassWriter w=new ClassWriter(0);copy.accept(w);byte[] result=w.toByteArray();
                HookReport.generic(name,"APPLIED "+n);
                return result;
            }catch(RuntimeException|LinkageError ex){
                HookReport.generic(name,"UNPROVEN "+ex.getClass().getSimpleName());
                return bytes;
            }
        }
        int count = 0;
        try {
            // Original input remains intact even if an adapter fails after several edits.
            ClassNode copy = new ClassNode();
            new ClassReader(bytes).accept(copy, 0);
            // Vanilla dedicated 1.12.2 omits the creative pick setter. Some
            // unified distributions retain it. Never waive any shared method.
            if (Loading.dedicated && name.equals("net.minecraft.entity.player.InventoryPlayer")
                    && !CoreHooks.hasCreativeSetter(copy))
                hook = new HookAdapter(name, 9, hook.patch);
            count = hook.apply(copy);
            if (count != hook.expected) {
                HookReport.record(hook, "SIGNATURE_MISMATCH", count, "method count");
                return bytes;
            }
            ClassWriter writer = new ClassWriter(0);
            copy.accept(writer);
            byte[] result = writer.toByteArray();
            HookReport.record(hook, "APPLIED", count, "");
            System.out.println("[NFI] Click guard installed on " + name + " (" + count + ")");
            return result;
        } catch (IllegalStateException mismatch) {
            HookReport.record(hook, "SIGNATURE_MISMATCH", count, mismatch.getMessage());
        } catch (IllegalArgumentException ex) {
            HookReport.record(hook, String.valueOf(ex.getMessage()).contains("Unsupported class file") ?
                "UNSUPPORTED_VERSION" : "ERROR", count, ex.toString());
        } catch (RuntimeException | LinkageError ex) {
            HookReport.record(hook, "ERROR", count, ex.toString());
        }
        return bytes;
    }
}
