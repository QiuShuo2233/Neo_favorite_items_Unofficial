package mycraft.yuyears.neofavoriteitems.bootstrap;

import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import static org.objectweb.asm.Opcodes.*;

final class CoreHooks extends HookCode {
    static boolean ground(MethodNode m){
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
    static boolean hasCreativeSetter(ClassNode node){
        for(Object raw:node.methods){
            if(match((MethodNode)raw,"func_184434_a","setPickedItemStack","("+STACK+")V"))return true;
        }
        return false;
    }
    static boolean inventory(MethodNode m){
        if(RecipeHooks.vanilla(m))return true;
        if (match(m, "func_184430_d", "pickItem", "(I)V"))
            return add(m, SORTER, "blockPick", "(" + INV + "I)Z", 0, false);
        if (match(m, "func_184434_a", "setPickedItemStack", "(" + STACK + ")V"))
            return add(m, SORTER, "blockCreativePick", "(" + INV + STACK + ")Z", 0, false);
        if(match(m,"func_191973_d","addResource","(I"+STACK+")I")){
            // This method returns the uninserted count, not a success flag.
            InsnList code=new InsnList();LabelNode pass=new LabelNode();
            code.add(new VarInsnNode(ALOAD,0));code.add(new VarInsnNode(ILOAD,1));code.add(new VarInsnNode(ALOAD,2));
            code.add(new MethodInsnNode(INVOKESTATIC,PKG+"UseGuard","rejectExplicit","("+INV+"I"+STACK+")Z",false));
            code.add(new JumpInsnNode(IFEQ,pass));code.add(new VarInsnNode(ALOAD,2));
            code.add(new MethodInsnNode(INVOKEVIRTUAL,"net/minecraft/item/ItemStack",member("func_190916_E","getCount"),"()I",false));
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
    static boolean collect(MethodNode m){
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
    // Two independent shared-library loops: take the original "not a candidate"
    // jump before either stack is changed. Apply only to a proven bytecode shape.
    // Instrument the consumer's eligibility check, not the handler's void
    // setter. A refused ring remains in the hand and the owner tries the next.
    static boolean armor(MethodNode m){
        if(!match(m,"func_77659_a","onItemRightClick","(Lnet/minecraft/world/World;"+PLAYER+"Lnet/minecraft/util/EnumHand;)Lnet/minecraft/util/ActionResult;"))return false;
        final String eq="Lnet/minecraft/inventory/EntityEquipmentSlot;";int hits=0;
        for(AbstractInsnNode n:m.instructions.toArray()){
            if(!(n instanceof MethodInsnNode))continue;MethodInsnNode get=(MethodInsnNode)n;
            if(!matchCall(get,"getItemStackFromSlot","func_184582_a","("+eq+")"+STACK))continue;
            AbstractInsnNode eqload=opcode(n,false),receiver=opcode(eqload,false),store=opcode(n,true),reload=opcode(store,true),empty=opcode(reload,true),branch=opcode(empty,true);
            if(!(receiver instanceof VarInsnNode)||receiver.getOpcode()!=ALOAD||((VarInsnNode)receiver).var!=2)continue;
            if(!(eqload instanceof VarInsnNode)||eqload.getOpcode()!=ALOAD||!(store instanceof VarInsnNode)||store.getOpcode()!=ASTORE ||
                !(reload instanceof VarInsnNode)||reload.getOpcode()!=ALOAD||((VarInsnNode)store).var!=((VarInsnNode)reload).var ||
                !(empty instanceof MethodInsnNode)||!matchCall((MethodInsnNode)empty,"isEmpty","func_190926_b","()Z") ||
                !(branch instanceof JumpInsnNode)||branch.getOpcode()!=IFEQ)continue;
                        // Prove the original success branch sets the same player's actual
            // equipment and consumes the incoming hand stack before reporting success.
            AbstractInsnNode commit=null;
            for(AbstractInsnNode q=opcode(branch,true);q!=((JumpInsnNode)branch).label&&q!=null;q=q.getNext()){
                if(!(q instanceof MethodInsnNode))continue;
                MethodInsnNode set=(MethodInsnNode)q;
                if(!matchCall(set,"setItemStackToSlot","func_184201_a","("+eq+STACK+")V"))continue;
                AbstractInsnNode handLoad=opcode(q,true),zero=opcode(handLoad,true),count=opcode(zero,true);
                if(!(handLoad instanceof VarInsnNode)||handLoad.getOpcode()!=ALOAD||zero.getOpcode()!=ICONST_0||
                    !(count instanceof MethodInsnNode)||!matchCall((MethodInsnNode)count,"setCount","func_190920_e","(I)V"))continue;
                // Setter operands are player/equipment/copy of the same hand stack.
                AbstractInsnNode copy=opcode(q,false),item=opcode(copy,false),equipment=opcode(item,false),owner=opcode(equipment,false);
                if(!(copy instanceof MethodInsnNode)||!matchCall((MethodInsnNode)copy,"copy","func_77946_l","()"+STACK)||
                    !(item instanceof VarInsnNode)||((VarInsnNode)item).var!=((VarInsnNode)handLoad).var||
                    !(equipment instanceof VarInsnNode)||((VarInsnNode)equipment).var!=((VarInsnNode)eqload).var||
                    !(owner instanceof VarInsnNode)||((VarInsnNode)owner).var!=2)continue;
                commit=count;break;
            }
            if(commit==null)continue;
            InsnList path=new InsnList();path.add(new VarInsnNode(ALOAD,2));path.add(new VarInsnNode(ALOAD,((VarInsnNode)eqload).var));
            path.add(new VarInsnNode(ALOAD,3));

            path.add(new MethodInsnNode(INVOKESTATIC,PKG+"UseGuard","armorEligible","(Z"+PLAYER+eq+"Lnet/minecraft/util/EnumHand;)Z",false));
            m.instructions.insert(empty,path);
            InsnList after=new InsnList();after.add(new VarInsnNode(ALOAD,2));after.add(new VarInsnNode(ALOAD,((VarInsnNode)eqload).var));after.add(new VarInsnNode(ALOAD,3));
            after.add(new MethodInsnNode(INVOKESTATIC,PKG+"UseGuard","armorCommitted","("+PLAYER+eq+"Lnet/minecraft/util/EnumHand;)V",false));
            m.instructions.insert(commit,after);hits++;
        }
        if(hits!=1)throw new IllegalStateException("Unknown armor destination");
        m.maxStack+=4;return true;
    }
    static boolean equipTransfer(MethodNode m){
        if(!match(m,"func_82846_b","transferStackInSlot","("+PLAYER+"I)"+STACK))return false;
        int count=0;
        for(AbstractInsnNode n:m.instructions.toArray())if(n instanceof MethodInsnNode){
            MethodInsnNode k=(MethodInsnNode)n;
            if(!k.owner.equals("baubles/api/BaubleType")||!k.name.equals("getValidSlots")||!k.desc.equals("()[I"))continue;
            InsnList path=new InsnList();path.add(new VarInsnNode(ALOAD,1));path.add(new VarInsnNode(ALOAD,0));path.add(new VarInsnNode(ILOAD,2));
            path.add(new MethodInsnNode(INVOKESTATIC,PKG+"UseGuard","baubleTransfer","([I"+PLAYER+"Lnet/minecraft/inventory/Container;I)[I",false));
            m.instructions.insert(n,path);count++;
        }
        if(count!=1)throw new IllegalStateException("Unknown equipment candidates");
        m.maxStack+=3;return true;
    }
    static boolean equipConsumer(MethodNode m){
        if(!match(m,"func_77659_a","onItemRightClick","(Lnet/minecraft/world/World;"+PLAYER+"Lnet/minecraft/util/EnumHand;)Lnet/minecraft/util/ActionResult;"))return false;
        final String living="Lnet/minecraft/entity/EntityLivingBase;";
        int found=0;
        for(AbstractInsnNode n:m.instructions.toArray()){
            if(!(n instanceof MethodInsnNode))continue;MethodInsnNode k=(MethodInsnNode)n;
            if(!k.owner.equals("baubles/api/cap/IBaublesItemHandler")||!k.name.equals("isItemValidForSlot")||
                    !k.desc.equals("(I"+STACK+living+")Z")||k.getOpcode()!=INVOKEINTERFACE)continue;
            AbstractInsnNode wearer=opcode(n,false),guard=opcode(n,true);
            if(!(wearer instanceof VarInsnNode)||wearer.getOpcode()!=ALOAD||((VarInsnNode)wearer).var!=2||
                !(guard instanceof JumpInsnNode)||guard.getOpcode()!=IFEQ)continue;
            int loc=m.maxLocals;m.maxLocals+=4;InsnList save=new InsnList(),restore=new InsnList();
            save.add(new VarInsnNode(ASTORE,loc+3));save.add(new VarInsnNode(ASTORE,loc+2));
            save.add(new VarInsnNode(ISTORE,loc+1));save.add(new VarInsnNode(ASTORE,loc));
            for(InsnList list:new InsnList[]{save,restore}){
                list.add(new VarInsnNode(ALOAD,loc));list.add(new VarInsnNode(ILOAD,loc+1));
                list.add(new VarInsnNode(ALOAD,loc+2));list.add(new VarInsnNode(ALOAD,loc+3));
            }
            restore.add(new VarInsnNode(ALOAD,3));
            restore.add(new MethodInsnNode(INVOKESTATIC,PKG+"UseGuard","baubleCandidate",
                "(ZLnet/minecraftforge/items/IItemHandler;I"+STACK+living+"Lnet/minecraft/util/EnumHand;)Z",false));
            m.instructions.insertBefore(n,save);m.instructions.insert(n,restore);found++;
        }
        if(found==0)return false;m.maxStack+=6;return true;
    }
    static boolean splitMerge(MethodNode m){
        boolean fill=m.name.equals("mergeItemStackRefill"),empty=m.name.equals("mergeItemStackMove");
        if((!fill&&!empty)||!m.desc.equals("("+STACK+"IIZ)Z"))return false;
        int seen=0;
        for(AbstractInsnNode n:m.instructions.toArray()){
            if(!(n instanceof MethodInsnNode))continue;
            MethodInsnNode get=(MethodInsnNode)n;
            if(!get.owner.equals("net/minecraft/inventory/Slot")||!matchCall(get,"getStack","func_75211_c","()"+STACK))continue;
            AbstractInsnNode receiver=opcode(n,false), store=opcode(n,true);
            if(!(receiver instanceof VarInsnNode)||receiver.getOpcode()!=ALOAD||!(store instanceof VarInsnNode)||store.getOpcode()!=ASTORE)continue;
            AbstractInsnNode load=opcode(store,true),test=opcode(load,true),jump=opcode(test,true);
            if(!(load instanceof VarInsnNode)||load.getOpcode()!=ALOAD||((VarInsnNode)load).var!=((VarInsnNode)store).var ||
                !(test instanceof MethodInsnNode)||!matchCall((MethodInsnNode)test,"isEmpty","func_190926_b","()Z")||
                !(jump instanceof JumpInsnNode)||jump.getOpcode()!=(fill?IFNE:IFEQ))continue;
            InsnList before=new InsnList();
            before.add(new VarInsnNode(ALOAD,((VarInsnNode)receiver).var));before.add(new VarInsnNode(ALOAD,1));
            before.add(new MethodInsnNode(INVOKESTATIC,HOOK,"skip","(Lnet/minecraft/inventory/Slot;"+STACK+")Z",false));
            before.add(new JumpInsnNode(IFNE,((JumpInsnNode)jump).label));
            m.instructions.insert(store,before);seen++;
        }
        if(seen!=1)throw new IllegalStateException("Unrecognized split merge candidate branch: "+m.name);
        m.maxStack+=2;return true;
    }
    private static AbstractInsnNode opcode(AbstractInsnNode from,boolean forward){
        if(from==null)return null;
        do{from=forward?from.getNext():from.getPrevious();}while(from!=null && from.getOpcode()<0);
        return from;
    }
    private static boolean matchCall(MethodInsnNode call,String mcp,String srg,String desc){
        return (call.name.equals(mcp)||call.name.equals(srg)) && call.desc.equals(desc);
    }
    static boolean merge(MethodNode m){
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
    static void scopeClick(MethodNode method) {
        int scopes = 0;
        for (AbstractInsnNode ins : method.instructions.toArray()) {
            if (!(ins instanceof MethodInsnNode)) continue;
            MethodInsnNode call = (MethodInsnNode)ins;
            if (call.getOpcode() != INVOKEVIRTUAL || !call.owner.equals("net/minecraft/inventory/Container")
                || !(call.name.equals("func_184996_a") || call.name.equals("slotClick")) || !call.desc.equals("(II" + TYPE + PLAYER + ")" + STACK)) continue;
            scopes++;
            method.instructions.set(ins, new MethodInsnNode(INVOKESTATIC, PKG + "InventoryOperation", "click",
                "(Lnet/minecraft/inventory/Container;" + call.desc.substring(1), false));
        }
        if (scopes == 0) throw new IllegalStateException("Missing slotClick in " + method.name);
    }

    static boolean controller(MethodNode m, String target) {
        if (match(m,"func_187098_a","windowClick","(III"+TYPE+PLAYER+")"+STACK)) scopeClick(m);
        if(match(m,"func_187098_a","windowClick","(III"+TYPE+PLAYER+")"+STACK))
            return add(m,CLIENT,"window","(III"+TYPE+PLAYER+")Z",1,true);
        if(match(m,"func_78761_a","sendSlotPacket","("+STACK+"I)V"))
            return add(m,CLIENT,"creative","("+STACK+"I)Z",1,false);
        return false;
    }
    static boolean packets(MethodNode m, String target) {
        if (match(m,"func_147351_a","processClickWindow",PACKET+"ClickWindow;)V")) scopeClick(m);
        if(match(m,"func_194308_a","func_194308_a",PACKET+"PlaceRecipe;)V") || match(m,"func_147351_a","processClickWindow",PACKET+"ClickWindow;)V") ||
           match(m,"func_147344_a","processCreativeInventoryAction",PACKET+"CreativeInventoryAction;)V") ||
           match(m,"func_147345_a","processPlayerDigging",PACKET+"PlayerDigging;)V"))
            return add(m,SERVER,"packet","(Lnet/minecraft/network/NetHandlerPlayServer;Ljava/lang/Object;)Z",0,false);
        return false;
    }
    static boolean gui(MethodNode m, String target) {
        if(match(m,"func_184098_a","handleMouseClick",GUI))
            return add(m,CLIENT,"gui","(Lnet/minecraft/client/gui/inventory/GuiContainer;"+GUI.substring(1,GUI.length()-1)+"Z",0,false);
        return false;
    }
    static boolean slotProbe(MethodNode m){
        if(!m.desc.equals("("+STACK+")Z")&&!m.desc.equals("("+STACK+")I"))return false;
        final String mod="net/minecraftforge/items/IItemHandlerModifiable";
        java.util.List<MethodInsnNode> setters=new java.util.ArrayList<>();
        MethodInsnNode simulation=null;
        for(AbstractInsnNode n:m.instructions.toArray())if(n instanceof MethodInsnNode){
            MethodInsnNode call=(MethodInsnNode)n;
            if(!call.owner.equals(mod)||call.getOpcode()!=INVOKEINTERFACE)continue;
            if(call.name.equals("setStackInSlot")&&call.desc.equals("(I"+STACK+")V"))setters.add(call);
            if(call.name.equals("insertItem")&&call.desc.equals("(I"+STACK+"Z)"+STACK)&&opcode(call,false).getOpcode()==ICONST_1){
                if(simulation!=null)throw new IllegalStateException("Ambiguous slot simulation");simulation=call;
            }
        }
        if(setters.isEmpty()&&simulation==null)return false;
        if(setters.size()!=2||simulation==null||m.instructions.indexOf(setters.get(0))>=m.instructions.indexOf(simulation)||
            m.instructions.indexOf(simulation)>=m.instructions.indexOf(setters.get(1)))
            throw new IllegalStateException("Unrecognized slot simulation");
        AbstractInsnNode clear=opcode(setters.get(0),false),restore=opcode(setters.get(1),false);
        if(!(clear instanceof FieldInsnNode)||clear.getOpcode()!=GETSTATIC||
            !((FieldInsnNode)clear).desc.equals(STACK)||!(restore instanceof VarInsnNode)||restore.getOpcode()!=ALOAD)
            throw new IllegalStateException("Unrecognized slot clear/restore");
        for(MethodInsnNode setter:setters){
            InsnList drop=new InsnList();drop.add(new InsnNode(POP2));drop.add(new InsnNode(POP));
            m.instructions.insertBefore(setter,drop);m.instructions.remove(setter);
        }
        m.instructions.set(simulation,new MethodInsnNode(INVOKESTATIC,PKG+"SlotProbe","simulate",
            "(L"+mod+";I"+STACK+"Z)"+STACK,false));
        boolean validity=m.desc.endsWith("Z");
        for(AbstractInsnNode n:m.instructions.toArray())if(n.getOpcode()==IRETURN){
            InsnList guard=new InsnList();guard.add(new VarInsnNode(ALOAD,0));guard.add(new VarInsnNode(ALOAD,1));
            String result=validity?"Z":"I";
            guard.add(new MethodInsnNode(INVOKESTATIC,PKG+"SlotProbe",validity?"valid":"capacity",
                "("+result+"Lnet/minecraftforge/items/SlotItemHandler;"+STACK+")"+result,false));
            m.instructions.insertBefore(n,guard);
        }
        m.maxStack+=2;return true;
    }
    static boolean slot(MethodNode m, String target){
        if (match(m, "func_75214_a", "isItemValid", "(" + STACK + ")Z"))
            return cancelBoolean(m, PKG + "SlotGuard", "isItemValid",
                "(Lnet/minecraft/inventory/Slot;" + STACK + ")Z", 0);
        if (match(m, "func_82869_a", "canTakeStack", "(" + PLAYER + ")Z"))
            return cancelBoolean(m, PKG + "SlotGuard", "canTake",
                "(Lnet/minecraft/inventory/Slot;" + PLAYER + ")Z", 0);
        if (match(m, "func_75209_a", "decrStackSize", "(I)" + STACK))
            return add(m, PKG + "SlotGuard", "decrStackSize",
                "(Lnet/minecraft/inventory/Slot;I)Z", 0, true);
        if (match(m, "func_75215_d", "putStack", "(" + STACK + ")V"))
            return add(m, PKG + "SlotGuard", "putStack",
                "(Lnet/minecraft/inventory/Slot;" + STACK + ")Z", 0, false);
        return false;
    }
}
