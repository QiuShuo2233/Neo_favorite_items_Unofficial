package mycraft.yuyears.neofavoriteitems.bootstrap;
import java.nio.charset.StandardCharsets;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import static org.objectweb.asm.Opcodes.*;
/** Recognize consumer mechanisms once, at class load. Never load a mod class to
 * guess ownership; the runtime hook verifies the actual Slot and click actor. */
final class GenericHooks extends HookCode {
    private static final String EQ="net/minecraft/inventory/EntityEquipmentSlot";
    private static final String BAUBLE="baubles/api/cap/IBaublesItemHandler";
    private static final String VALID="func_75214_a",TAKE="func_82869_a";
    private static final byte[][] KEYS=keys("onItemRightClick","func_77659_a",VALID,"isItemValid",TAKE,"canTakeStack","transferStackInSlot","func_82846_b","mergeItemStack","func_75135_a");
    private static byte[][] keys(String... names){
        byte[][] out=new byte[names.length][];
        for(int i=0;i<names.length;i++)out[i]=names[i].getBytes(StandardCharsets.US_ASCII);
        return out;
    }
    static boolean possible(byte[] bytes){
        for(byte[] key:KEYS){
            scan:for(int i=0;i<=bytes.length-key.length;i++){
                if(bytes[i]!=key[0])continue;
                for(int j=1;j<key.length;j++)if(bytes[i+j]!=key[j])continue scan;
                return true;
            }
        }
        return false;
    }
    private static boolean call(MethodInsnNode n,String a,String b,String desc){
        return (n.name.equals(a)||n.name.equals(b))&&n.desc.equals(desc);
    }
    private static AbstractInsnNode next(AbstractInsnNode from){
        do{from=from.getNext();}while(from!=null&&from.getOpcode()<0);return from;
    }
    private static boolean branch(MethodInsnNode call){
        AbstractInsnNode n=next(call);return n instanceof JumpInsnNode&&n.getOpcode()==IFEQ;
    }
    static int apply(ClassNode node){
        int changed=0;
        for(Object raw:node.methods){
            MethodNode m=(MethodNode)raw;
            if((m.access&(ACC_NATIVE|ACC_ABSTRACT|ACC_STATIC))!=0)continue;
            boolean right=match(m,"func_77659_a","onItemRightClick","(Lnet/minecraft/world/World;"+PLAYER+"Lnet/minecraft/util/EnumHand;)Lnet/minecraft/util/ActionResult;");
            boolean transfer=match(m,"func_82846_b","transferStackInSlot","("+PLAYER+"I)"+STACK);
            boolean click=match(m,"func_184996_a","slotClick","(II"+TYPE+PLAYER+")"+STACK);
            boolean merge=match(m,"func_75135_a","mergeItemStack","("+STACK+"IIZ)Z");
            int equipChecks=0,equipWrites=0,armorWrites=0,armorReads=0,valid=0,take=0,mutations=0,slotWrites=0;
            for(AbstractInsnNode ins:m.instructions.toArray())if(ins instanceof MethodInsnNode){
                MethodInsnNode n=(MethodInsnNode)ins;
                if(n.owner.equals(BAUBLE)&&n.name.equals("isItemValidForSlot")&&branch(n))equipChecks++;
                if(n.owner.equals(BAUBLE)&&n.name.equals("setStackInSlot")&&n.desc.equals("(I"+STACK+")V"))equipWrites++;
                if(call(n,"func_184201_a","setItemStackToSlot","(L"+EQ+";"+STACK+")V"))armorWrites++;
                if(call(n,"func_184582_a","getItemStackFromSlot","(L"+EQ+";)"+STACK))armorReads++;
                if(call(n,VALID,"isItemValid","("+STACK+")Z")&&branch(n)&&n.getOpcode()!=INVOKESTATIC)valid++;
                if(call(n,TAKE,"canTakeStack","("+PLAYER+")Z")&&branch(n)&&n.getOpcode()!=INVOKESTATIC)take++;
                if(n.owner.equals("net/minecraft/item/ItemStack")&&
                    (call(n,"func_190917_f","grow","(I)V")||call(n,"func_190918_g","shrink","(I)V")||call(n,"func_190920_e","setCount","(I)V")||
                    call(n,"func_77979_a","splitStack","(I)"+STACK)))mutations++;
                if(call(n,"func_75215_d","putStack","("+STACK+")V"))slotWrites++;
            }
            if(right && equipChecks==1&&equipWrites>0){if(CoreHooks.equipConsumer(m)){changed++;continue;}}
            if(right && armorReads==1&&armorWrites==1&&mutations>0){
                if(CoreHooks.armor(m)){changed++;continue;}
            }
            // A validity/take gate is only a candidate when the same native
            // consumer has an actual mutation path; no handler setter is cancelled.
            // Also cover private/shared independent merge helpers taking a stack.
            boolean helper=m.desc.contains(STACK)&&(m.desc.endsWith("Z")||m.desc.endsWith(STACK))&&mutations>0&&slotWrites>0;
            if(!(transfer||click||merge||helper)||mutations+slotWrites==0||valid+take==0)continue;
            int n=0;
            for(AbstractInsnNode ins:m.instructions.toArray())if(ins instanceof MethodInsnNode){
                MethodInsnNode call=(MethodInsnNode)ins;
                if(call.getOpcode()==INVOKESTATIC||!branch(call))continue;
                boolean destination=call(call,VALID,"isItemValid","("+STACK+")Z");
                if(!destination&&!call(call,TAKE,"canTakeStack","("+PLAYER+")Z"))continue;
                // Both operands are category-1 references. Preserve native
                // validation and feed its real boolean into the same guard.
                m.instructions.insertBefore(ins,new InsnNode(DUP2));
                m.instructions.insert(ins,new MethodInsnNode(INVOKESTATIC,HOOK,destination?"actualCandidate":"actualSource",
                    "(Ljava/lang/Object;"+(destination?STACK:PLAYER)+"Z)Z",false));n++;
            }
            if(n>0){m.maxStack+=2;changed++;}
        }
        return changed;
    }
}