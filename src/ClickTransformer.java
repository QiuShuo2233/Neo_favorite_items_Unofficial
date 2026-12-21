package mycraft.yuyears.neofavoriteitems.bootstrap;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import static org.objectweb.asm.Opcodes.*;

// Exact descriptors only. Leave the target and all downstream transformations intact.
public final class ClickTransformer implements IClassTransformer {
    private static final String PKG="mycraft/yuyears/neofavoriteitems/legacy/";
    private static final String CLIENT=PKG+"ClickGuard", SERVER=PKG+"ServerLocks";
    private static final String STACK="Lnet/minecraft/item/ItemStack;", TYPE="Lnet/minecraft/inventory/ClickType;";
    private static final String PLAYER="Lnet/minecraft/entity/player/EntityPlayer;", MP="Lnet/minecraft/entity/player/EntityPlayerMP;";
    private static final String GUI="(Lnet/minecraft/inventory/Slot;II"+TYPE+")V";
    private static final String PACKET="(Lnet/minecraft/network/play/client/CPacket";
    private static boolean match(MethodNode m,String srg,String mcp,String desc){
        return (m.name.equals(srg)||m.name.equals(mcp)) && m.desc.equals(desc);
    }
    private static final String INV="Lnet/minecraft/entity/player/InventoryPlayer;",HOOK=PKG+"InventoryHooks";
    // Forestry tops off the player's stacks during EntityItemPickupEvent,
    // before vanilla asks InventoryPlayer for a destination. Restrict the
    // view to this one scan. Its later backpack pass must see the real items.
    private static boolean forestry(MethodNode m){
        if((m.access&ACC_STATIC)==0||!m.name.equals("topOffPlayerInventory")
            ||!m.desc.equals("("+PLAYER+STACK+")V"))return false;
        MethodInsnNode read=null;
        for(AbstractInsnNode n:m.instructions.toArray())if(n instanceof MethodInsnNode){
            MethodInsnNode k=(MethodInsnNode)n;
            if(k.getOpcode()==INVOKEVIRTUAL&&k.owner.equals("net/minecraft/entity/player/InventoryPlayer")
                &&(k.name.equals("func_70301_a")||k.name.equals("getStackInSlot"))&&k.desc.equals("(I)"+STACK)){
                if(read!=null)return false;
                read=k;
            }
        }
        if(read==null)return false;
        m.instructions.set(read,new MethodInsnNode(INVOKESTATIC,HOOK,"topOffCandidate","("+INV+"I)"+STACK,false));
        return true;
    }
    private static boolean ground(MethodNode m){
        if(!match(m,"func_70100_b_","onCollideWithPlayer","("+PLAYER+")V"))return false;
        for(AbstractInsnNode n:m.instructions.toArray())if(n instanceof MethodInsnNode){
            MethodInsnNode call=(MethodInsnNode)n;
            if(call.getOpcode()==INVOKEVIRTUAL && call.owner.equals("net/minecraft/entity/player/InventoryPlayer")
                && (call.name.equals("func_70441_a")||call.name.equals("addItemStackToInventory"))
                && call.desc.equals("("+STACK+")Z")){
                m.instructions.set(call,new MethodInsnNode(INVOKESTATIC,HOOK,"pickup","("+INV+STACK+")Z",false));
                return true;
            }
        }
        return false;
    }
    private static boolean inventory(MethodNode m){
        if(match(m,"func_191973_d","addResource","(I"+STACK+")I")){
            // This method returns the uninserted count, not a success flag.
            InsnList code=new InsnList();LabelNode pass=new LabelNode();
            code.add(new VarInsnNode(ALOAD,0));code.add(new VarInsnNode(ILOAD,1));code.add(new VarInsnNode(ALOAD,2));
            code.add(new MethodInsnNode(INVOKESTATIC,PKG+"UseGuard","rejectExplicit","("+INV+"I"+STACK+")Z",false));
            code.add(new JumpInsnNode(IFEQ,pass));code.add(new VarInsnNode(ALOAD,2));
            code.add(new MethodInsnNode(INVOKEVIRTUAL,"net/minecraft/item/ItemStack","func_190916_E","()I",false));
            code.add(new InsnNode(IRETURN));code.add(pass);code.add(new FrameNode(F_SAME,0,null,0,null));
            m.instructions.insert(code);m.maxStack=Math.max(m.maxStack,3);return true;
        }
        if(match(m,"func_70436_m","dropAllItems","()V")){
            for(AbstractInsnNode n:m.instructions.toArray())if(n instanceof MethodInsnNode){
                MethodInsnNode call=(MethodInsnNode)n;
                if(!call.name.equals("func_190926_b")&&!call.name.equals("isEmpty"))continue;
                if(n.getPrevious().getOpcode()!=ALOAD||n.getNext().getOpcode()!=IFNE)continue;
                InsnList code=new InsnList();
                code.add(new VarInsnNode(ALOAD,0));code.add(new VarInsnNode(ALOAD,((VarInsnNode)n.getPrevious()).var));
                code.add(new MethodInsnNode(INVOKESTATIC,PKG+"DeathGuard","skip","(Z"+INV+STACK+")Z",false));
                m.instructions.insert(n,code);m.maxStack+=2;return true;
            }
            return false;
        }
        if(match(m,"func_70432_d","storeItemStack","("+STACK+")I")){
            for(AbstractInsnNode n:m.instructions.toArray())if(n.getOpcode()==IRETURN){
                InsnList code=new InsnList();
                code.add(new VarInsnNode(ALOAD,0));code.add(new VarInsnNode(ALOAD,1));code.add(new InsnNode(ICONST_0));
                code.add(new MethodInsnNode(INVOKESTATIC,HOOK,"choose","(I"+INV+STACK+"Z)I",false));
                m.instructions.insertBefore(n,code);
            }
            m.maxStack+=3;return true;
        }
        boolean fixed=match(m,"func_191971_c","add","(I"+STACK+")Z");
        if(fixed)access(m,"rejectExplicit","("+INV+"I"+STACK+")Z",IRETURN);
        int arg=match(m,"func_70452_e","storePartialItemStack","("+STACK+")I")?1:
            (match(m,"func_191971_c","add","(I"+STACK+")Z")||match(m,"func_191975_a","placeItemBackInInventory","(Lnet/minecraft/world/World;"+STACK+")V"))?2:0;
        if(arg==0)return false;
        int count=fixed?1:0;
        for(AbstractInsnNode n:m.instructions.toArray())if(n instanceof MethodInsnNode){
            MethodInsnNode call=(MethodInsnNode)n;
            boolean empty=call.name.equals("func_70447_i")||call.name.equals("getFirstEmptyStack");
            if(!empty)continue;
            if(!call.owner.equals("net/minecraft/entity/player/InventoryPlayer")||!call.desc.endsWith(")I"))continue;
            InsnList code=new InsnList();
            code.add(new VarInsnNode(ALOAD,0));code.add(new VarInsnNode(ALOAD,arg));code.add(new InsnNode(empty?ICONST_1:ICONST_0));
            code.add(new MethodInsnNode(INVOKESTATIC,HOOK,"choose","(I"+INV+STACK+"Z)I",false));
            m.instructions.insert(n,code);count++;
        }
        m.maxStack+=3;return count>0;
    }
    // The two passes of mergeItemStack share the existing loop continuation labels.
    private static boolean collect(MethodNode m){
        if(!match(m,"func_184996_a","slotClick","(II"+TYPE+PLAYER+")"+STACK))return false;
        for(AbstractInsnNode n:m.instructions.toArray())if(n instanceof MethodInsnNode){
            MethodInsnNode k=(MethodInsnNode)n;
            if((k.name.equals("func_94530_a")||k.name.equals("canMergeSlot"))&&k.desc.equals("("+STACK+"Lnet/minecraft/inventory/Slot;)Z")){
                m.instructions.insertBefore(n,new VarInsnNode(ALOAD,4));
                m.instructions.set(n,new MethodInsnNode(INVOKESTATIC,HOOK,"collect","(Lnet/minecraft/inventory/Container;"+STACK+"Lnet/minecraft/inventory/Slot;"+PLAYER+")Z",false));
                m.maxStack++;return true;
            }
        }
        return false;
    }
    private static boolean merge(MethodNode m){
        if(!match(m,"func_75135_a","mergeItemStack","("+STACK+"IIZ)Z"))return false;
        int count=0;
        for(AbstractInsnNode n:m.instructions.toArray())if(n instanceof MethodInsnNode){
            MethodInsnNode call=(MethodInsnNode)n;
            if(!call.name.equals("func_75211_c")&&!call.name.equals("getStack"))continue;
            if(!(n.getPrevious() instanceof VarInsnNode)||n.getPrevious().getOpcode()!=ALOAD)continue;
            AbstractInsnNode store=n.getNext();
            if(store==null||store.getOpcode()!=ASTORE)continue;
            AbstractInsnNode check=store.getNext();
            for(int j=0;j<10&&check!=null&&!(check instanceof JumpInsnNode);j++)check=check.getNext();
            if(!(check instanceof JumpInsnNode)||check.getOpcode()!=(count==0?IFNE:IFEQ))continue;
            InsnList code=new InsnList();
            code.add(new VarInsnNode(ALOAD,((VarInsnNode)n.getPrevious()).var));code.add(new VarInsnNode(ALOAD,1));
            code.add(new MethodInsnNode(INVOKESTATIC,HOOK,"skip","(Lnet/minecraft/inventory/Slot;"+STACK+")Z",false));
            code.add(new JumpInsnNode(IFNE,((JumpInsnNode)check).label));m.instructions.insert(store,code);
            count++;
        }
        if(count!=2)throw new IllegalStateException("Unrecognized merge loop");
        m.maxStack+=2;return true;
    }
    private static boolean euMerge(MethodNode m){
        if(!m.name.equals("mergeItemStack")||!m.desc.equals("("+STACK+"Lfi/dy/masa/enderutilities/inventory/container/base/MergeSlotRange;ZZ)"+STACK))return false;
        int matches=0;
        for(AbstractInsnNode n:m.instructions.toArray())if(n instanceof MethodInsnNode){
            MethodInsnNode k=(MethodInsnNode)n;
            if(!k.name.equals("getSlotItemHandler")||!k.desc.startsWith("(I)L"))continue;
            InsnList code=new InsnList();code.add(new VarInsnNode(ALOAD,0));
            code.add(new MethodInsnNode(INVOKESTATIC,PKG+"HandyView","destination","(Lnet/minecraft/inventory/Slot;Lnet/minecraft/inventory/Container;)Lnet/minecraft/inventory/Slot;",false));
            code.add(new TypeInsnNode(CHECKCAST,Type.getReturnType(k.desc).getInternalName()));
            m.instructions.insert(n,code);matches++;
        }
        if(matches!=2)throw new IllegalStateException("EU merge passes "+matches);
        m.maxStack++;return true;
    }
    private static boolean shortcut(MethodNode m){
        if(!(m.name.equals("moveAllItems")||m.name.equals("moveItemStack")||m.name.equals("dropItems"))||
           !m.desc.startsWith("("+PLAYER+"Lnet/minecraft/inventory/Container;Lcom/cleanroommc/bogosorter/api/ISlot;"))return false;
        for(AbstractInsnNode n:m.instructions.toArray())if(n instanceof MethodInsnNode){
            MethodInsnNode call=(MethodInsnNode)n;
            if(call.name.equals("getSlots")&&call.owner.endsWith("/SlotGroup")&&call.desc.equals("()Ljava/util/List;")){
                InsnList list=new InsnList();list.add(new VarInsnNode(ALOAD,0));list.add(new VarInsnNode(ALOAD,1));
                list.add(new MethodInsnNode(INVOKESTATIC,HOOK,"shortcut","(Ljava/util/List;"+PLAYER+"Lnet/minecraft/inventory/Container;)Ljava/util/List;",false));
                m.instructions.insert(n,list);
            }
        }
        m.maxStack+=2;
        if(m.name.equals("moveItemStack"))return add(m,HOOK,"blocked","("+PLAYER+"Lnet/minecraft/inventory/Container;Ljava/lang/Object;)Z",0,false);
        return true;
    }
    private static boolean bogoHotbarSwap(MethodNode m,String target){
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
        if (lastWrite != null) {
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
    private static boolean bogo(MethodNode m,String target){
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
    private static boolean access(MethodNode m,String hook,String args,int result){
        InsnList pre=new InsnList();int n=0;
        for(Type arg:Type.getArgumentTypes(args))pre.add(new VarInsnNode(arg.getOpcode(ILOAD),n++));
        pre.add(new MethodInsnNode(INVOKESTATIC,PKG+"UseGuard",hook,args,false));
        LabelNode pass=new LabelNode();pre.add(new JumpInsnNode(IFEQ,pass));
        if(result==ARETURN){
            if(hook.equals("insert"))pre.add(new VarInsnNode(ALOAD,2));
            else if(hook.equals("extract"))pre.add(new FieldInsnNode(GETSTATIC,"net/minecraft/item/ItemStack","field_190927_a",STACK));
            else pre.add(new InsnNode(ACONST_NULL));
        }else if(result==IRETURN)pre.add(new InsnNode(ICONST_0));
        pre.add(new InsnNode(result));pre.add(pass);pre.add(new FrameNode(F_SAME,0,null,0,null));
        m.instructions.insert(pre);m.maxStack=Math.max(m.maxStack,n);return true;
    }
    // Bind before EU composes its enabled sections, so original card indices survive.
    private static boolean handy(MethodNode m){
        String mod="Lnet/minecraftforge/items/IItemHandlerModifiable;",handler="Lnet/minecraftforge/items/IItemHandler;";
        int sorts=0,players=0,bags=0;
        for(AbstractInsnNode n:m.instructions.toArray()){
            if(n instanceof MethodInsnNode){
                MethodInsnNode k=(MethodInsnNode)n;
                if(k.name.equals("getWrappedEnabledInv")&&k.desc.equals("("+STACK+mod+")"+handler)){
                    InsnList code=new InsnList();code.add(new VarInsnNode(ALOAD,0));
                    code.add(new MethodInsnNode(INVOKESTATIC,PKG+"HandyView","bag","("+mod+PLAYER+")"+mod,false));
                    m.instructions.insertBefore(n,code);bags++;
                }else if(k.name.equals("sortInventoryWithinRange")){
                    m.instructions.insertBefore(n,new VarInsnNode(ALOAD,0));
                    m.instructions.set(n,new MethodInsnNode(INVOKESTATIC,PKG+"HandyView","sort","("+mod+"Ljava/lang/Object;"+PLAYER+")V",false));sorts++;
                }
            }else if(sorts==0&&n instanceof VarInsnNode&&n.getOpcode()==ALOAD&&((VarInsnNode)n).var==9){
                InsnList code=new InsnList();code.add(new VarInsnNode(ALOAD,0));
                code.add(new MethodInsnNode(INVOKESTATIC,PKG+"HandyView","player","("+handler+PLAYER+")"+handler,false));
                m.instructions.insert(n,code);players++;
            }
        }
        if(sorts!=2||players!=8||bags!=1)throw new IllegalStateException("EU layout "+sorts+"/"+players+"/"+bags);
        m.maxStack+=2;return add(m,SERVER,"handy","("+PLAYER+"II)Z",0,false);
    }
    // Supergiant groups by SlotSemantic. Keep its own iteration, validity
    // checks, storage/energy logic and native disabled-slot protection.
    private static boolean supergiant(MethodNode m){
        // Filter the shared candidate list before storage extraction, for both
        // physical slots and virtual terminal entries. Keep AE's own validation.
        if(match(m,"getQuickMoveDestinationSlots","getQuickMoveDestinationSlots","("+STACK+"Z)Ljava/util/List;")){
            for(AbstractInsnNode n:m.instructions.toArray())if(n instanceof MethodInsnNode){
                MethodInsnNode call=(MethodInsnNode)n;
                if(!call.name.equals("isValidQuickMoveDestination")||
                    !call.desc.equals("(Lnet/minecraft/inventory/Slot;"+STACK+"Z)Z"))continue;
                // Save the candidate and stack without assuming any local variable layout.
                int flag=m.maxLocals++;
                InsnList save=new InsnList();
                save.add(new VarInsnNode(ISTORE,flag));
                save.add(new InsnNode(DUP2_X1));
                save.add(new VarInsnNode(ILOAD,flag));
                m.instructions.insertBefore(n,save);
                m.instructions.insert(n,new MethodInsnNode(INVOKESTATIC,HOOK,"validDestination",
                    "(Lnet/minecraft/inventory/Slot;"+STACK+"Z)Z",false));
                m.maxStack+=2;
                return true;
            }
        }
        if(!match(m,"doAction","doAction","("+MP+"Lae2/helpers/InventoryAction;IJ)V"))return false;
        int checks=0;
        for(AbstractInsnNode n:m.instructions.toArray())if(n instanceof MethodInsnNode){
            MethodInsnNode call=(MethodInsnNode)n;
            if(call.getOpcode()!=INVOKEVIRTUAL||!call.owner.equals("ae2/container/AEBaseContainer")
                ||!call.name.equals("isValidQuickMoveSource")
                ||!call.desc.equals("(Lnet/minecraft/inventory/Slot;"+PLAYER+")Z"))continue;
            // [container,slot,player] -> [slot,player,container,slot,player]
            m.instructions.insertBefore(n,new InsnNode(DUP2_X1));
            m.instructions.insert(n,new MethodInsnNode(INVOKESTATIC,SERVER,"aeSource",
                "(Lnet/minecraft/inventory/Slot;"+PLAYER+"Z)Z",false));
            checks++;
        }
        if(checks==0)return false;
        m.maxStack+=2;
        return true;
    }

    private static final String SORTER = PKG + "SorterCompat";
    private static final String HANDLER = "Lnet/minecraftforge/items/IItemHandler;";
    private static final String SECTION = "Linvtweaks/api/container/ContainerSection;";

    private static void scopeClick(MethodNode method) {
        for (AbstractInsnNode ins : method.instructions.toArray()) {
            if (!(ins instanceof MethodInsnNode)) continue;
            MethodInsnNode call = (MethodInsnNode)ins;
            if (call.getOpcode() != INVOKEVIRTUAL || !call.owner.equals("net/minecraft/inventory/Container")
                || !call.name.equals("func_184996_a") || !call.desc.equals("(II" + TYPE + PLAYER + ")" + STACK)) continue;
            method.instructions.set(ins, new MethodInsnNode(INVOKESTATIC, PKG + "InventoryOperation", "click",
                "(Lnet/minecraft/inventory/Container;" + call.desc.substring(1), false));
        }
    }

    private static void aeOwner(ClassNode c) {
        for (Object field : c.fields) {
            FieldNode f = (FieldNode)field;
            if (!f.name.equals("inventory") || !f.desc.equals(INV)) continue;
            c.interfaces.add(PKG + "InventoryOperation$PlayerView");
            MethodVisitor mv = c.visitMethod(ACC_PUBLIC | ACC_SYNTHETIC, "nfi152$owner", "()" + INV, null, null);
            mv.visitCode();
            mv.visitVarInsn(ALOAD, 0);
            mv.visitFieldInsn(GETFIELD, c.name, f.name, INV);
            mv.visitInsn(ARETURN);
            mv.visitMaxs(1, 1);
            mv.visitEnd();
            return;
        }
    }

    private static boolean quarkSwap(MethodNode m, boolean offhand) {
        String args = offhand ? "(" + PLAYER + "I)" : "(Lnet/minecraft/inventory/IInventory;II)";
        if (!m.name.equals(offhand ? "switchItems" : "swap") || !m.desc.equals(args + "V")) return false;
        int writes = 0;
        for (AbstractInsnNode ins : m.instructions.toArray()) {
            if (!(ins instanceof MethodInsnNode)) continue;
            MethodInsnNode call = (MethodInsnNode)ins;
            if (!call.name.equals("func_70299_a") || !call.desc.equals("(I" + STACK + ")V") || ++writes != 2) continue;
            InsnList done = new InsnList();
            done.add(new VarInsnNode(ALOAD, offhand ? 0 : 1));
            done.add(new VarInsnNode(ILOAD, offhand ? 1 : 2));
            if (!offhand) done.add(new VarInsnNode(ILOAD, 3));
            done.add(new MethodInsnNode(INVOKESTATIC, PKG + "FavoriteMove", offhand ? "offhand" : "swapped", args + "V", false));
            m.instructions.insert(ins, done);
            m.maxStack = Math.max(m.maxStack, 3);
        }
        return add(m, SORTER, offhand ? "offhand" : "hotbar", args + "Z", offhand ? 0 : 1, false);
    }

    private static boolean quarkRange(MethodNode m) {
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

    private static boolean quarkDropoff(MethodNode m, String target) {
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

    private static boolean invTweaks(MethodNode m, String target) {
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

    private static boolean apply(MethodNode m,String target){
        switch(target){
        case "yalter.mousetweaks.Main":
            return m.name.equals("onMouseInput") && m.desc.equals("()V") &&
                add(m, CLIENT, "capturingMouse", "()Z", 0, false);
        case "ae2.util.inv.PlayerInternalInventory":
            return m.name.equals("setItemDirect") && m.desc.equals("(I" + STACK + ")V") &&
                access(m, "write", "(Ljava/lang/Object;I" + STACK + ")Z", RETURN);
        case "vazkii.quark.base.handler.SortingHandler": return quarkRange(m);
        case "vazkii.quark.base.handler.DropoffHandler$Dropoff": return quarkDropoff(m, target);
        case "vazkii.quark.management.feature.FToSwitchItems":
            return quarkSwap(m, true);
        case "vazkii.quark.base.network.message.MessageChangeHotbar":
            return quarkSwap(m, false);
        case "invtweaks.InvTweaksHandlerSorting":
            if (!m.name.equals("sort") || !m.desc.equals("()V")) return false;
            InsnList freeze = new InsnList();
            freeze.add(new VarInsnNode(ALOAD, 0));
            freeze.add(new MethodInsnNode(INVOKESTATIC, SORTER, "freeze", "(Ljava/lang/Object;)V", false));
            m.instructions.insert(freeze);
            m.maxStack = Math.max(m.maxStack, 1);
            return true;
        case "invtweaks.container.DirectContainerManager":
        case "invtweaks.container.MirroredContainerManager": return invTweaks(m, target);
        case "ae2.api.inventories.InternalInventory":
        case "net.minecraftforge.items.wrapper.InvWrapper":
            if (m.name.equals("setStackInSlot") && m.desc.equals("(I" + STACK + ")V"))
                return access(m, "write", "(Ljava/lang/Object;I" + STACK + ")Z", RETURN);
            if(match(m,"insertItem","insertItem","(I"+STACK+"Z)"+STACK))return access(m,"insert","(Ljava/lang/Object;I"+STACK+")Z",ARETURN);
            if(match(m,"extractItem","extractItem","(IIZ)"+STACK))return access(m,"extract","(Ljava/lang/Object;I)Z",ARETURN);
            return false;
        case "net.minecraft.item.ItemStack":
            if(match(m,"func_96631_a","attemptDamageItem","(ILjava/util/Random;"+MP+")Z"))return access(m,"wear","(Ljava/lang/Object;)Z",IRETURN);
            if(match(m,"func_77982_d","setTagCompound","(Lnet/minecraft/nbt/NBTTagCompound;)V"))return access(m,"data","(Ljava/lang/Object;)Z",RETURN);
            return false;
        case "net.minecraftforge.energy.EnergyStorage":
            if(match(m,"receiveEnergy","receiveEnergy","(IZ)I"))return access(m,"charge","(Ljava/lang/Object;)Z",IRETURN);
            if(match(m,"extractEnergy","extractEnergy","(IZ)I"))return access(m,"power","(Ljava/lang/Object;)Z",IRETURN);
            return false;
        case "net.minecraftforge.fluids.capability.templates.FluidHandlerItemStack":
            if((m.name.equals("drain")&&m.desc.endsWith(")Lnet/minecraftforge/fluids/FluidStack;"))||m.name.equals("fill")&&m.desc.endsWith(")I")){
                boolean ok=access(m,"fluid","(Ljava/lang/Object;)Z",m.name.equals("fill")?IRETURN:ARETURN);
                m.instructions.insert(m.instructions.getFirst(),new FieldInsnNode(GETFIELD,target.replace('.','/'),"container",STACK));return ok;
            }
            return false;

        case "forestry.storage.PickupHandlerStorage":return forestry(m);
        case "net.minecraft.entity.item.EntityItem":return ground(m);
        case "net.minecraft.entity.player.InventoryPlayer":return inventory(m);
        case "net.minecraft.inventory.Container":return merge(m)||collect(m);
        case "fi.dy.masa.enderutilities.inventory.container.base.ContainerEnderUtilities":return euMerge(m);
        case "com.cleanroommc.bogosorter.ShortcutHandler":return shortcut(m);
        case "com.cleanroommc.bogosorter.common.network.NetworkHandler":
            return m.name.equals("sendToServer")&&m.desc.equals("(Lcom/cleanroommc/bogosorter/common/network/IPacket;)V")&&add(m,CLIENT,"bogoPacket","(Ljava/lang/Object;)Z",0,false);
        case "com.cleanroommc.bogosorter.common.network.CHotbarSwap":return bogoHotbarSwap(m,target);
        case "com.cleanroommc.bogosorter.common.refill.RefillHandler":return bogo(m,target);
        case "com.cleanroommc.bogosorter.common.sort.SortHandler":return bogo(m,target);

        case "net.minecraft.client.multiplayer.PlayerControllerMP":
            if (m.name.equals("func_187098_a")) scopeClick(m);
            if(match(m,"func_187098_a","windowClick","(III"+TYPE+PLAYER+")"+STACK))
                return add(m,CLIENT,"window","(III"+TYPE+PLAYER+")Z",1,true);
            if(match(m,"func_78761_a","sendSlotPacket","("+STACK+"I)V"))
                return add(m,CLIENT,"creative","("+STACK+"I)Z",1,false);
            break;
        case "net.minecraft.network.NetHandlerPlayServer":
            if (m.name.equals("func_147351_a")) scopeClick(m);
            if(match(m,"func_194308_a","func_194308_a",PACKET+"PlaceRecipe;)V") || match(m,"func_147351_a","processClickWindow",PACKET+"ClickWindow;)V") ||
               match(m,"func_147344_a","processCreativeInventoryAction",PACKET+"CreativeInventoryAction;)V") ||
               match(m,"func_147345_a","processPlayerDigging",PACKET+"PlayerDigging;)V"))
                return add(m,SERVER,"packet","(Lnet/minecraft/network/NetHandlerPlayServer;Ljava/lang/Object;)Z",0,false);
            break;
        case "ae2.container.AEBaseContainer":return supergiant(m);
        case "appeng.container.AEBaseContainer":
            if(match(m,"doAction","doAction","("+MP+"Lappeng/helpers/InventoryAction;IJ)V"))
                return add(m,SERVER,"ae","(Lnet/minecraft/inventory/Container;"+MP+"Ljava/lang/Object;I)Z",0,false);
            break;
        case "fi.dy.masa.enderutilities.item.ItemHandyBag":
            if((m.access&ACC_STATIC)!=0 && match(m,"performGuiAction","performGuiAction","("+PLAYER+"II)V"))
                return handy(m);
            break;
        default:
            if(match(m,"func_184098_a","handleMouseClick",GUI))
                return add(m,CLIENT,"gui","(Lnet/minecraft/client/gui/inventory/GuiContainer;"+GUI.substring(1,GUI.length()-1)+"Z",0,false);
        }
        return false;
    }
    private static boolean add(MethodNode m,String owner,String hook,String desc,int local,boolean returnsStack){
        for(AbstractInsnNode i=m.instructions.getFirst();i!=null;i=i.getNext())
            if(i instanceof MethodInsnNode && owner.equals(((MethodInsnNode)i).owner)&&hook.equals(((MethodInsnNode)i).name))return false;
        InsnList code=new InsnList();
        for(Type arg:Type.getArgumentTypes(desc))code.add(new VarInsnNode(arg.getOpcode(ILOAD),local++));
        code.add(new MethodInsnNode(INVOKESTATIC,owner,hook,desc,false));
        LabelNode pass=new LabelNode();
        code.add(new JumpInsnNode(IFEQ,pass));
        if(returnsStack)code.add(new FieldInsnNode(GETSTATIC,"net/minecraft/item/ItemStack","field_190927_a",STACK));
        code.add(new InsnNode(returnsStack?ARETURN:RETURN));
        code.add(pass);
        code.add(new FrameNode(F_SAME,0,null,0,null));
        m.instructions.insert(code);
        m.maxStack=Math.max(m.maxStack,local);
        return true;
    }
    public byte[] transform(String raw,String name,byte[] bytes){
        if(bytes==null||name==null)return bytes;
        switch(name){
            case "yalter.mousetweaks.Main":
            case "ae2.util.inv.PlayerInternalInventory":
            case "vazkii.quark.base.handler.SortingHandler":
            case "vazkii.quark.base.handler.DropoffHandler$Dropoff":
            case "vazkii.quark.management.feature.FToSwitchItems":
            case "vazkii.quark.base.network.message.MessageChangeHotbar":
            case "invtweaks.InvTweaksHandlerSorting":
            case "invtweaks.container.DirectContainerManager":
            case "invtweaks.container.MirroredContainerManager":
            case "ae2.api.inventories.InternalInventory":
            case "net.minecraftforge.items.wrapper.InvWrapper":
            case "net.minecraft.item.ItemStack":
            case "net.minecraftforge.energy.EnergyStorage":
            case "net.minecraftforge.fluids.capability.templates.FluidHandlerItemStack":

            case "forestry.storage.PickupHandlerStorage":
            case "net.minecraft.entity.item.EntityItem":
            case "net.minecraft.entity.player.InventoryPlayer":
            case "net.minecraft.inventory.Container":
            case "fi.dy.masa.enderutilities.inventory.container.base.ContainerEnderUtilities":
            case "com.cleanroommc.bogosorter.ShortcutHandler":
            case "com.cleanroommc.bogosorter.common.network.NetworkHandler":
            case "com.cleanroommc.bogosorter.common.network.CHotbarSwap":
            case "com.cleanroommc.bogosorter.common.refill.RefillHandler":
            case "com.cleanroommc.bogosorter.common.sort.SortHandler":

            case "net.minecraft.client.multiplayer.PlayerControllerMP":
            case "net.minecraft.client.gui.inventory.GuiContainerCreative":
            case "net.minecraft.network.NetHandlerPlayServer":
            case "appeng.container.AEBaseContainer":
            case "ae2.container.AEBaseContainer":
            case "ae2.client.gui.AEBaseGui":
            case "appeng.client.gui.AEBaseGui":
            case "fi.dy.masa.enderutilities.item.ItemHandyBag":
            case "fi.dy.masa.enderutilities.gui.client.base.GuiEnderUtilities":break;
            default:return bytes;
        }
        try{
            ClassNode c=new ClassNode();
            new ClassReader(bytes).accept(c,0);
            if (name.equals("ae2.util.inv.PlayerInternalInventory")) aeOwner(c);
            int count=0;
            for(Object o:c.methods)if(apply((MethodNode)o,name))count++;
            if(count==0){System.err.println("[NFI] no matched hooks: "+name);return bytes;}
            if(name.equals("net.minecraft.inventory.Container")&&count==2)c.fields.add(new FieldNode(ACC_PRIVATE|ACC_STATIC|ACC_FINAL|ACC_SYNTHETIC,"nfi15$merge","Z",null,Integer.valueOf(1)));
            if(name.equals("ae2.container.AEBaseContainer")&&count==2)
                c.fields.add(new FieldNode(ACC_PUBLIC|ACC_STATIC|ACC_FINAL|ACC_SYNTHETIC,"nfi152$destinations","Z",null,Integer.valueOf(1)));
            if(name.equals("appeng.container.AEBaseContainer")||name.equals("ae2.container.AEBaseContainer")&&count==2)c.fields.add(new FieldNode(ACC_PUBLIC|ACC_STATIC|ACC_FINAL|ACC_SYNTHETIC,"nfi151$region","Z",null,Integer.valueOf(1)));
            if(name.endsWith(".ContainerEnderUtilities"))c.fields.add(new FieldNode(ACC_PUBLIC|ACC_STATIC|ACC_FINAL|ACC_SYNTHETIC,"nfi151$merge","Z",null,Integer.valueOf(1)));
            if(name.endsWith(".ItemHandyBag"))c.fields.add(new FieldNode(ACC_PUBLIC|ACC_STATIC|ACC_FINAL|ACC_SYNTHETIC,"nfi151$handy","Z",null,Integer.valueOf(1)));
            ClassWriter w=new ClassWriter(0);
            c.accept(w);
            byte[] result=w.toByteArray();
            System.out.println("[NFI] Click guard installed on "+name+" ("+count+")");
            return result;
        }catch(RuntimeException|LinkageError ex){
            System.err.println("[NFI] Click guard skipped on "+name+" "+ex);
            return bytes;
        }
    }
}
