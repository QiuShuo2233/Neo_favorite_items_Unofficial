package mycraft.yuyears.neofavoriteitems.bootstrap;

import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import static org.objectweb.asm.Opcodes.*;

final class BogoHooks extends HookCode {
    static boolean shortcut(MethodNode m){
        if(!(m.name.equals("moveAllItems")||m.name.equals("moveItemStack")||m.name.equals("dropItems"))||
           (m.access & ACC_STATIC)==0 || !m.desc.equals("("+PLAYER+"Lnet/minecraft/inventory/Container;Lcom/cleanroommc/bogosorter/api/ISlot;" +
                (m.name.equals("moveItemStack") ? "ZI)V" : "Z)V")))return false;
        int lists = 0;
        for(AbstractInsnNode n:m.instructions.toArray())if(n instanceof MethodInsnNode){
            MethodInsnNode call=(MethodInsnNode)n;
            if(call.name.equals("getSlots")&&call.owner.endsWith("/SlotGroup")&&call.desc.equals("()Ljava/util/List;")){
                lists++;
                InsnList list=new InsnList();list.add(new VarInsnNode(ALOAD,0));list.add(new VarInsnNode(ALOAD,1));
                list.add(new MethodInsnNode(INVOKESTATIC,HOOK,"shortcut","(Ljava/util/List;"+PLAYER+"Lnet/minecraft/inventory/Container;)Ljava/util/List;",false));
                m.instructions.insert(n,list);
            }
        }
        m.maxStack+=2;
        if (lists == 0) return false;
        if(m.name.equals("moveItemStack"))return add(m,HOOK,"blocked","("+PLAYER+"Lnet/minecraft/inventory/Container;Ljava/lang/Object;)Z",0,false);
        return true;
    }
    static boolean bogoHotbarSwap(MethodNode m,String target){
        if(!m.name.equals("executeServer")||!m.desc.equals("(Lnet/minecraft/network/NetHandlerPlayServer;)Lcom/cleanroommc/bogosorter/common/network/IPacket;"))return false;
        InsnList code=new InsnList();LabelNode pass=new LabelNode();
        code.add(new VarInsnNode(ALOAD,1));
        for(String field:new String[]{"hotbarIndex","swapIndex"}){
            code.add(new VarInsnNode(ALOAD,0));
            code.add(new FieldInsnNode(GETFIELD,target.replace('.','/'),field,"I"));
        }
        AbstractInsnNode lastWrite = null;
        for (AbstractInsnNode ins : m.instructions.toArray()) {
            if (ins instanceof MethodInsnNode && ((MethodInsnNode)ins).name.equals("set")) lastWrite = ins;
        }
        if (lastWrite == null) return false;
        {
            InsnList done = new InsnList();
            for (AbstractInsnNode ins : code.toArray()) done.add(ins.clone(null));
            done.add(new MethodInsnNode(INVOKESTATIC, PKG + "FavoriteMove", "bogo",
                "(Lnet/minecraft/network/NetHandlerPlayServer;II)V", false));
            m.instructions.insert(lastWrite, done);
            m.maxStack += 3;
        }
        code.add(new MethodInsnNode(INVOKESTATIC,SERVER,"bogoHotbarSwap","(Lnet/minecraft/network/NetHandlerPlayServer;II)Z",false));
        code.add(new JumpInsnNode(IFEQ,pass));code.add(new InsnNode(ACONST_NULL));code.add(new InsnNode(ARETURN));
        code.add(pass);code.add(new FrameNode(F_SAME,0,null,0,null));
        m.instructions.insert(code);m.maxStack=Math.max(m.maxStack,3);return true;
    }
    static boolean bogo(MethodNode m,String target){
        if(m.name.equals("getSortableSlots")&&m.desc.endsWith(")Ljava/util/List;")){
            for(AbstractInsnNode n:m.instructions.toArray())if(n.getOpcode()==ARETURN){
                InsnList code=new InsnList();
                code.add(new VarInsnNode(ALOAD,0));
                code.add(new FieldInsnNode(GETFIELD,target.replace('.','/'),"player",PLAYER));
                code.add(new VarInsnNode(ALOAD,0));
                code.add(new FieldInsnNode(GETFIELD,target.replace('.','/'),"container","Lnet/minecraft/inventory/Container;"));
                code.add(new MethodInsnNode(INVOKESTATIC,HOOK,"sortable","(Ljava/util/List;"+PLAYER+"Lnet/minecraft/inventory/Container;)Ljava/util/List;",false));
                m.instructions.insertBefore(n,code);
            }
            m.maxStack+=2;return true;
        }
        if(!m.name.equals("handleRefill")||!m.desc.equals("()Z"))return false;
        InsnList code=new InsnList();
        String[] names={"inventory","hotbarIndex","slots"},types={INV,"I","Lit/unimi/dsi/fastutil/ints/IntList;"};
        for(int i=0;i<3;i++){
            code.add(new VarInsnNode(ALOAD,0));code.add(new FieldInsnNode(GETFIELD,target.replace('.','/'),names[i],types[i]));
        }
        code.add(new MethodInsnNode(INVOKESTATIC,HOOK,"refill","("+INV+"ILjava/util/List;)Z",false));
        LabelNode pass=new LabelNode();code.add(new JumpInsnNode(IFEQ,pass));code.add(new InsnNode(ICONST_0));code.add(new InsnNode(IRETURN));
        code.add(pass);code.add(new FrameNode(F_SAME,0,null,0,null));m.instructions.insert(code);m.maxStack=Math.max(3,m.maxStack);return true;
    }
    // Capture the exact slot at getStackInSlot, including empty locks. Reuse native screen coordinates.
    static boolean extraHud(MethodNode m) {
        if (!m.name.equals("render") || (m.access & ACC_STATIC) == 0) return false;
        for (AbstractInsnNode node : m.instructions.toArray()) {
            if (!(node instanceof MethodInsnNode) || !(node.getPrevious() instanceof MethodInsnNode)) continue;
            MethodInsnNode draw = (MethodInsnNode)node;
            MethodInsnNode read = (MethodInsnNode)node.getPrevious();
            if (!draw.name.equals("renderHotbarItem") || !draw.desc.equals("(IIF" + PLAYER + STACK + ")V") ||
                    !read.owner.equals("net/minecraft/entity/player/InventoryPlayer") ||
                    !(read.name.equals("func_70301_a") || read.name.equals("getStackInSlot")) ||
                    !read.desc.equals("(I)" + STACK)) continue;
            int base = m.maxLocals;
            m.maxLocals += 6;
            InsnList save = new InsnList();
            save.add(new InsnNode(DUP));
            save.add(new VarInsnNode(ISTORE, base + 5));
            m.instructions.insertBefore(read, save);
            InsnList args = new InsnList();
            Type[] types = Type.getArgumentTypes(draw.desc);
            for (int i = 4; i >= 0; i--) args.add(new VarInsnNode(types[i].getOpcode(ISTORE), base+i));
            for (int i = 0; i < 5; i++) args.add(new VarInsnNode(types[i].getOpcode(ILOAD), base+i));
            m.instructions.insertBefore(draw, args);
            InsnList after = new InsnList();
            after.add(new VarInsnNode(ILOAD, base));
            after.add(new VarInsnNode(ILOAD, base+1));
            after.add(new VarInsnNode(ILOAD, base+5));
            after.add(new MethodInsnNode(INVOKESTATIC, PKG+"BogoClient", "draw", "(III)V", false));
            m.instructions.insert(draw, after);
            m.maxStack++;
            return true;
        }
        return false;
    }

    static boolean network(MethodNode m, String target) {
        if (!m.name.equals("sendToServer") || !m.desc.equals("(Lcom/cleanroommc/bogosorter/common/network/IPacket;)V")) return false;
        for (AbstractInsnNode node : m.instructions.toArray()) {
            if (!(node instanceof MethodInsnNode)) continue;
            MethodInsnNode call = (MethodInsnNode)node;
            if (!call.owner.equals("net/minecraftforge/fml/common/network/simpleimpl/SimpleNetworkWrapper") ||
                    !call.name.equals("sendToServer") || !call.desc.equals("(Lnet/minecraftforge/fml/common/network/simpleimpl/IMessage;)V")) continue;
            m.instructions.set(node, new MethodInsnNode(INVOKESTATIC, PKG + "BogoClient", "send",
                "(L" + call.owner + ";" + call.desc.substring(1), false));
            return true;
        }
        // Incompatible versions keep the conservative packet check.
        return add(m, CLIENT, "bogoPacket", "(Ljava/lang/Object;)Z", 0, false);
    }
}
