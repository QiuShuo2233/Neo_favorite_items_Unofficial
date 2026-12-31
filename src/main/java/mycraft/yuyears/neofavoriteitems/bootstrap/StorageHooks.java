package mycraft.yuyears.neofavoriteitems.bootstrap;

import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import static org.objectweb.asm.Opcodes.*;

final class StorageHooks extends HookCode {
    // Farming for Blockheads 3.1.28 accepts emeralds before an entry is
    // selected. SlotMarketBuy queries this even on an ordinary mouse release.
    static boolean market(MethodNode m, String target) {
        if (!m.name.equals("isReadyToBuy") || !m.desc.equals("()Z") || (m.access & ACC_STATIC)!=0)
            return false;
        String owner=target.replace('.', '/');
        String entry="net/blay09/mods/farmingforblockheads/api/IMarketEntry";
        for (AbstractInsnNode n:m.instructions.toArray()) {
            if (!(n instanceof MethodInsnNode)) continue;
            MethodInsnNode call=(MethodInsnNode)n;
            if (!call.owner.equals(entry) || !call.name.equals("getCostItem") ||
                    !call.desc.equals("()"+STACK)) continue;
            AbstractInsnNode prev=n.getPrevious();
            while (prev!=null && prev.getOpcode()<0) prev=prev.getPrevious();
            if (!(prev instanceof FieldInsnNode) || prev.getOpcode()!=GETFIELD) continue;
            FieldInsnNode field=(FieldInsnNode)prev;
            if (!field.owner.equals(owner) || !field.name.equals("selectedEntry") ||
                    !field.desc.equals("L"+entry+";")) continue;
            InsnList check=new InsnList();
            LabelNode selected=new LabelNode();
            check.add(new VarInsnNode(ALOAD,0));
            check.add(new FieldInsnNode(GETFIELD,owner,field.name,field.desc));
            check.add(new JumpInsnNode(IFNONNULL,selected));
            check.add(new InsnNode(ICONST_0));
            check.add(new InsnNode(IRETURN));
            check.add(selected);
            check.add(new FrameNode(F_SAME,0,null,0,null));
            m.instructions.insert(check);
            m.maxStack=Math.max(1,m.maxStack);
            return true;
        }
        return false;
    }

    // Forestry tops off the player's stacks during EntityItemPickupEvent,
    // before vanilla asks InventoryPlayer for a destination. Restrict the
    // view to this one scan. Its later backpack pass must see the real items.
    static boolean forestry(MethodNode m){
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
    static boolean euMerge(MethodNode m){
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
    // Bind before EU composes its enabled sections, so original card indices survive.
    static boolean handy(MethodNode m){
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
    static boolean supergiant(MethodNode m){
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

    static void aeOwner(ClassNode c) {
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
            // Each local recipe source constructs a fresh view, never shared with automation.
            c.visitField(ACC_PRIVATE | ACC_SYNTHETIC,"nfiRecipe","Z",null,null).visitEnd();
            mv=c.visitMethod(ACC_PUBLIC|ACC_SYNTHETIC,"nfiRecipeView","()Z",null,null);
            mv.visitCode();mv.visitVarInsn(ALOAD,0);mv.visitFieldInsn(GETFIELD,c.name,"nfiRecipe","Z");
            mv.visitInsn(IRETURN);mv.visitMaxs(1,1);mv.visitEnd();
            mv=c.visitMethod(ACC_PUBLIC|ACC_SYNTHETIC,"nfiRecipeView","(Z)V",null,null);
            mv.visitCode();mv.visitVarInsn(ALOAD,0);mv.visitVarInsn(ILOAD,1);
            mv.visitFieldInsn(PUTFIELD,c.name,"nfiRecipe","Z");
            mv.visitInsn(RETURN);mv.visitMaxs(2,2);mv.visitEnd();
            return;
        }
        throw new IllegalStateException("Missing inventory field");
    }

    static boolean playerView(MethodNode m, String target) {
        return m.name.equals("setItemDirect") && m.desc.equals("(I" + STACK + ")V") &&
            access(m, "write", "(Ljava/lang/Object;I" + STACK + ")Z", RETURN);
    }
    static boolean wrapper(MethodNode m, String target) {
        if (m.name.equals("setStackInSlot") && m.desc.equals("(I" + STACK + ")V"))
            return access(m, "write", "(Ljava/lang/Object;I" + STACK + ")Z", RETURN);
        if(match(m,"insertItem","insertItem","(I"+STACK+"Z)"+STACK))return access(m,"insert","(Ljava/lang/Object;I"+STACK+"Z)Z",ARETURN);
        if(match(m,"extractItem","extractItem","(IIZ)"+STACK))return access(m,"extract","(Ljava/lang/Object;I)Z",ARETURN);
        return false;
    }
    static boolean uel(MethodNode m, String target) {
        if(match(m,"doAction","doAction","("+MP+"Lappeng/helpers/InventoryAction;IJ)V"))
            return add(m,SERVER,"ae","(Lnet/minecraft/inventory/Container;"+MP+"Ljava/lang/Object;I)Z",0,false);
        return false;
    }
    static boolean bag(MethodNode m, String target) {
        if((m.access&ACC_STATIC)!=0 && match(m,"performGuiAction","performGuiAction","("+PLAYER+"II)V"))
            return handy(m);
        return false;
    }
}
