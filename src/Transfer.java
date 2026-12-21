package mycraft.yuyears.neofavoriteitems.legacy;
import net.minecraft.inventory.*;
import net.minecraft.item.ItemStack;
final class Transfer {
    private static final boolean MERGE=hasMerge();
    static boolean aePlayer(Slot s){
        if(s==null)return false;
        String name=s.getClass().getName();
        return name.equals("appeng.container.slot.SlotPlayerInv")||name.equals("appeng.container.slot.SlotPlayerHotBar");
    }
    static boolean hasMerge(){
        try{Container.class.getDeclaredField("nfi15$merge");return true;}catch(Exception e){return false;}
    }
    static boolean collectable(Container c){
        if(!MERGE)return false;
        try{return c.getClass().getMethod("func_184996_a",int.class,int.class,ClickType.class,net.minecraft.entity.player.EntityPlayer.class).getDeclaringClass()==Container.class;}
        catch(ReflectiveOperationException e){return false;}
    }
    // Check the actual transfer implementation once per class. A custom GUI or a
    // different slot order is harmless. An override writing inventory directly is not.
    private static final ClassValue<Boolean> VANILLA_MERGE=new ClassValue<Boolean>(){
        protected Boolean computeValue(Class<?> type){
            try{
                Class<?> owner=type.getMethod("func_82846_b",net.minecraft.entity.player.EntityPlayer.class,int.class).getDeclaringClass();
                for(Class<?> k=type;k!=Container.class;k=k.getSuperclass()){
                    try{k.getDeclaredMethod("func_75135_a",ItemStack.class,int.class,int.class,boolean.class);return false;}
                    catch(NoSuchMethodException inherited){}
                }
                if(owner==Container.class)return false;
                if(type.getMethod("func_184996_a",int.class,int.class,ClickType.class,net.minecraft.entity.player.EntityPlayer.class).getDeclaringClass()!=Container.class)return false;
                return owner.getName().startsWith("net.minecraft.inventory.")||standardMove(owner);
            }catch(Exception|LinkageError unavailable){return false;}
        }
    };
    private static boolean standardMove(Class<?> owner)throws java.io.IOException{
        String path=owner.getName().replace('.','/');
        try(java.io.InputStream stream=owner.getResourceAsStream("/"+path+".class")){
            if(stream==null)return false;
            org.objectweb.asm.tree.ClassNode node=new org.objectweb.asm.tree.ClassNode();
            new org.objectweb.asm.ClassReader(stream).accept(node,org.objectweb.asm.ClassReader.SKIP_FRAMES|org.objectweb.asm.ClassReader.SKIP_DEBUG);
            for(Object method:node.methods){
                org.objectweb.asm.tree.MethodNode m=(org.objectweb.asm.tree.MethodNode)method;
                if(!m.name.equals("func_82846_b")||!m.desc.equals("(Lnet/minecraft/entity/player/EntityPlayer;I)Lnet/minecraft/item/ItemStack;"))continue;
                boolean merge=false;
                for(org.objectweb.asm.tree.AbstractInsnNode ins:m.instructions.toArray()){
                    if(!(ins instanceof org.objectweb.asm.tree.MethodInsnNode))continue;
                    org.objectweb.asm.tree.MethodInsnNode call=(org.objectweb.asm.tree.MethodInsnNode)ins;
                    if(call.name.equals("func_75135_a")&&call.desc.equals("(Lnet/minecraft/item/ItemStack;IIZ)Z")
                        &&(call.owner.equals(path)||call.owner.equals(node.superName)))merge=true;
                    if(call.name.equals("func_75215_d")){
                        // Vanilla clears the source with EMPTY. A put of a different
                        // stack could be an unfiltered write to the player instead.
                        org.objectweb.asm.tree.AbstractInsnNode prev=ins.getPrevious();
                        while(prev!=null&&prev.getOpcode()<0)prev=prev.getPrevious();
                        if(!(prev instanceof org.objectweb.asm.tree.FieldInsnNode)||
                            !((org.objectweb.asm.tree.FieldInsnNode)prev).name.equals("field_190927_a"))return false;
                    }
                    if(call.name.equals("insertItem")||call.name.equals("func_70299_a")||call.name.equals("func_70441_a")
                        ||call.name.equals("func_191971_c")||call.name.equals("func_82846_b"))return false;
                }
                return merge;
            }
        }
        return false;
    }
    private static final ClassValue<Boolean> AE_DESTINATIONS=new ClassValue<Boolean>(){
        protected Boolean computeValue(Class<?> type){
            try{return type.getField("nfi152$destinations")!=null;}
            catch(ReflectiveOperationException|LinkageError e){return false;}
        }
    };
    static boolean aeDestinations(Container c){return AE_DESTINATIONS.get(c.getClass());}
    static boolean filtered(Container c,Slot slot,boolean aeReady){
        return PlayerSlots.backing(slot)!=null&&((MERGE&&VANILLA_MERGE.get(c.getClass()))||
            (aeReady&&aeDestinations(c)));
    }
    static boolean hits(Container c,int src,int target,Slot dst,ItemStack stack,ClickType type){
            if(type==ClickType.QUICK_MOVE){
                if(c instanceof ContainerPlayer){
                    // Vanilla shifts between the hotbar and the main rows, or equips armor.
                    if(src>=0 && src<36 && target<36 && (src<9)==(target<9))return false;
                    if(target>=36 && !dst.func_75214_a(stack))return false;
                }else{
                    if(src>=0 && (src<41)==(target<41))return false;
                    if(target>=36 && target<41)return false;
                }
            }
            ItemStack there=dst.func_75211_c();
            if(there.func_190926_b()){
                if(type==ClickType.QUICK_MOVE)return true;
            }else if((stack.func_190926_b() || ItemStack.func_179545_c(there,stack)) &&
                (type==ClickType.PICKUP_ALL || there.func_190916_E()<dst.func_178170_b(there)))return true;
        return false;
    }
}
