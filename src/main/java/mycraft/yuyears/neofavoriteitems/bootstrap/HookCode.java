package mycraft.yuyears.neofavoriteitems.bootstrap;

import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import static org.objectweb.asm.Opcodes.*;

abstract class HookCode {
    static final String PKG="mycraft/yuyears/neofavoriteitems/legacy/";
    static final String CLIENT=PKG+"ClickGuard", SERVER=PKG+"ServerLocks";
    static final String STACK="Lnet/minecraft/item/ItemStack;", TYPE="Lnet/minecraft/inventory/ClickType;";
    static final String PLAYER="Lnet/minecraft/entity/player/EntityPlayer;", MP="Lnet/minecraft/entity/player/EntityPlayerMP;";
    static final String GUI="(Lnet/minecraft/inventory/Slot;II"+TYPE+")V";
    static final String PACKET="(Lnet/minecraft/network/play/client/CPacket";
    static String member(String srg,String mcp) {
        return Loading.mcpNames ? mcp : srg;
    }
    static boolean match(MethodNode m,String srg,String mcp,String desc){
        return (m.name.equals(srg)||m.name.equals(mcp)) && m.desc.equals(desc);
    }
    static final String INV="Lnet/minecraft/entity/player/InventoryPlayer;",HOOK=PKG+"InventoryHooks";
    static final String SORTER = PKG + "SorterCompat";
    static final String HANDLER = "Lnet/minecraftforge/items/IItemHandler;";
    static final String SECTION = "Linvtweaks/api/container/ContainerSection;";
    static boolean access(MethodNode m,String hook,String args,int result){
        InsnList pre=new InsnList();int n=0;
        for(Type arg:Type.getArgumentTypes(args))pre.add(new VarInsnNode(arg.getOpcode(ILOAD),n++));
        pre.add(new MethodInsnNode(INVOKESTATIC,PKG+"UseGuard",hook,args,false));
        LabelNode pass=new LabelNode();pre.add(new JumpInsnNode(IFEQ,pass));
        if(result==ARETURN){
            if(hook.equals("insert"))pre.add(new VarInsnNode(ALOAD,2));
            else if(hook.equals("extract"))pre.add(new FieldInsnNode(GETSTATIC,"net/minecraft/item/ItemStack",member("field_190927_a","EMPTY"),STACK));
            else pre.add(new InsnNode(ACONST_NULL));
        }else if(result==IRETURN)pre.add(new InsnNode(ICONST_0));
        pre.add(new InsnNode(result));pre.add(pass);pre.add(new FrameNode(F_SAME,0,null,0,null));
        m.instructions.insert(pre);m.maxStack=Math.max(m.maxStack,n);return true;
    }
    static boolean add(MethodNode m,String owner,String hook,String desc,int local,boolean returnsStack){
        for(AbstractInsnNode i=m.instructions.getFirst();i!=null;i=i.getNext())
            if(i instanceof MethodInsnNode && owner.equals(((MethodInsnNode)i).owner)&&hook.equals(((MethodInsnNode)i).name))return false;
        InsnList code=new InsnList();
        for(Type arg:Type.getArgumentTypes(desc))code.add(new VarInsnNode(arg.getOpcode(ILOAD),local++));
        code.add(new MethodInsnNode(INVOKESTATIC,owner,hook,desc,false));
        LabelNode pass=new LabelNode();
        code.add(new JumpInsnNode(IFEQ,pass));
        if(returnsStack)code.add(new FieldInsnNode(GETSTATIC,"net/minecraft/item/ItemStack",member("field_190927_a","EMPTY"),STACK));
        code.add(new InsnNode(returnsStack?ARETURN:RETURN));
        code.add(pass);
        code.add(new FrameNode(F_SAME,0,null,0,null));
        m.instructions.insert(code);
        m.maxStack=Math.max(m.maxStack,local);
        return true;
    }
    static boolean cancelBoolean(MethodNode m,String owner,String hook,String desc,int local){
        for(AbstractInsnNode i=m.instructions.getFirst();i!=null;i=i.getNext())
            if(i instanceof MethodInsnNode && owner.equals(((MethodInsnNode)i).owner)&&hook.equals(((MethodInsnNode)i).name))return false;
        InsnList code=new InsnList();
        for(Type arg:Type.getArgumentTypes(desc))code.add(new VarInsnNode(arg.getOpcode(ILOAD),local++));
        code.add(new MethodInsnNode(INVOKESTATIC,owner,hook,desc,false));
        LabelNode pass=new LabelNode();
        code.add(new JumpInsnNode(IFEQ,pass));
        code.add(new InsnNode(ICONST_0));
        code.add(new InsnNode(IRETURN));
        code.add(pass);
        code.add(new FrameNode(F_SAME,0,null,0,null));
        m.instructions.insert(code);
        m.maxStack=Math.max(m.maxStack,local);
        return true;
    }
}
