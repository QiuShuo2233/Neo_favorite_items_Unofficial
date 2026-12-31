package mycraft.yuyears.neofavoriteitems.bootstrap;

import org.objectweb.asm.tree.*;
import static org.objectweb.asm.Opcodes.*;

/** Filter ingredient candidates without changing inventory order or the recipe grid. */
final class RecipeHooks extends HookCode {
    private static final String GUARD=PKG+"RecipeGuard";
    private static final String LIST="Ljava/util/List;";
    private static final String NONNULL="Lnet/minecraft/util/NonNullList;";

    static boolean vanilla(MethodNode m){
        boolean count=match(m,"func_194016_a","fillStackedContents","(Lnet/minecraft/client/util/RecipeItemHelper;Z)V");
        if(!count && !match(m,"func_194014_c","findSlotMatchingUnusedItem","("+STACK+")I"))return false;
        int hits=0;
        for(AbstractInsnNode n:m.instructions.toArray()){
            if(!(n instanceof MethodInsnNode))continue;
            MethodInsnNode call=(MethodInsnNode)n;
            if(!call.owner.equals("net/minecraft/util/NonNullList"))continue;
            if(count && call.name.equals("iterator") && call.desc.equals("()Ljava/util/Iterator;")){
                m.instructions.insertBefore(n,new VarInsnNode(ALOAD,0));
                m.instructions.set(n,new MethodInsnNode(INVOKESTATIC,GUARD,"ingredients",
                    "("+NONNULL+INV+")Ljava/util/Iterator;",false));
                hits++;
            }else if(call.name.equals("get") && call.desc.equals("(I)Ljava/lang/Object;")){
                m.instructions.insertBefore(n,new VarInsnNode(ALOAD,0));
                m.instructions.set(n,new MethodInsnNode(INVOKESTATIC,GUARD,"ingredient",
                    "("+NONNULL+"I"+INV+")Ljava/lang/Object;",false));
                hits++;
            }
        }
        m.maxStack++;
        return hits>0;
    }

    static boolean client(MethodNode m,String target){
        if(!m.name.equals("transferRecipe"))return false;
        for(AbstractInsnNode n:m.instructions.toArray()){
            if(!(n instanceof MethodInsnNode))continue;
            MethodInsnNode call=(MethodInsnNode)n;
            if(call.name.equals("getInventorySlots") && call.owner.endsWith("/IRecipeTransferInfo")
                    && call.desc.equals("(Lnet/minecraft/inventory/Container;)"+LIST)){
                m.instructions.insert(n,new MethodInsnNode(INVOKESTATIC,GUARD,"sources","("+LIST+")"+LIST,false));
                return true;
            }
        }
        return false;
    }

    // AE2S replaces the vanilla workbench handler, and counts mainInventory directly.
    static boolean availability(MethodNode m,String target){
        if(!m.name.equals("localAvailability") || (m.access & ACC_STATIC)==0)return false;
        String amounts="Lae2/api/stacks/AEKey2LongMap;";
        int player;
        if(m.desc.equals("(Lnet/minecraft/inventory/Container;"+PLAYER+LIST+")"+amounts))player=1;
        else if(m.desc.equals("("+PLAYER+"J)"+amounts))player=0;
        else return false;
        int hits=0;
        for(AbstractInsnNode n:m.instructions.toArray()){
            if(!(n instanceof MethodInsnNode))continue;
            MethodInsnNode call=(MethodInsnNode)n;
            if(!call.owner.equals("net/minecraft/util/NonNullList") || !call.name.equals("get") ||
                    !call.desc.equals("(I)Ljava/lang/Object;"))continue;
            m.instructions.insertBefore(n,new VarInsnNode(ALOAD,player));
            m.instructions.set(n,new MethodInsnNode(INVOKESTATIC,GUARD,"localIngredient",
                "("+NONNULL+"I"+PLAYER+")Ljava/lang/Object;",false));
            hits++;
        }
        m.maxStack++;
        return hits==1;
    }

    // Native AE2S permits partial fills. Match missing GUI indices to their own
    // candidate lists only when the player has protected ingredients.
    static boolean partial(MethodNode m){
        if(!m.name.equals("transferRecipe") || !m.desc.startsWith("(Lnet/minecraft/inventory/Container;Lmezz/jei/api/gui/IRecipeLayout;"+PLAYER))return false;
        String analysis="ae2/integration/modules/hei/CraftingRecipeTransferAnalysis";
        int inputs=-1,gui=-1;
        for(AbstractInsnNode n:m.instructions.toArray()){
            if(!(n instanceof MethodInsnNode))continue;
            MethodInsnNode call=(MethodInsnNode)n;
            if(call.name.equals("analyzeAvailability") && call.desc.endsWith(")L"+analysis+";")){
                AbstractInsnNode load=n.getPrevious();
                if(call.desc.contains("[Lnet/minecraft/inventory/Slot;"))load=load.getPrevious();
                if(load.getOpcode()!=ALOAD||load.getPrevious().getOpcode()!=ALOAD)return false;
                gui=((VarInsnNode)load).var;
                inputs=((VarInsnNode)load.getPrevious()).var;
            }
            if(inputs<0 || !call.owner.equals(analysis) || !call.name.equals("canTransfer") ||
                !call.desc.equals("()Z") || n.getPrevious().getOpcode()!=ALOAD)continue;
            int info=((VarInsnNode)n.getPrevious()).var;
            InsnList patch=new InsnList();
            patch.add(new VarInsnNode(ALOAD,3));
            patch.add(new VarInsnNode(ALOAD,inputs));
            patch.add(new VarInsnNode(ALOAD,gui));
            for(String name:new String[]{"missingGuiSlots","craftableGuiSlots"}){
                patch.add(new VarInsnNode(ALOAD,info));
                patch.add(new MethodInsnNode(INVOKEVIRTUAL,analysis,name,"()Lit/unimi/dsi/fastutil/ints/IntSet;",false));
            }
            patch.add(new MethodInsnNode(INVOKESTATIC,GUARD,"partial","(Z"+PLAYER+LIST+LIST+"Ljava/util/Set;Ljava/util/Set;)Z",false));
            m.instructions.insert(n,patch);
            m.maxStack+=6;
            return true;
        }
        return false;
    }

    // Restrict only the local component. AE2S owns network selection and rollback.
    static boolean playerSource(MethodNode m,String target){
        String predicate="Ljava/util/function/IntPredicate;";
        if(!m.name.equals("forPlayer") || (m.access & ACC_STATIC)==0)return false;
        String prefix="("+MP+"Lae2/api/implementations/items/WirelessTerminalApi$TerminalContext;";
        String suffix=")Lae2/api/integrations/recipetransfer/RecipeTransferSource;";
        if(!m.desc.equals(prefix+predicate+suffix) && !m.desc.equals(prefix+"J"+suffix))return false;
        int hits=0;
        for(AbstractInsnNode n:m.instructions.toArray()){
            if(!(n instanceof MethodInsnNode))continue;
            MethodInsnNode call=(MethodInsnNode)n;
            if(!call.owner.equals("ae2/util/inv/PlayerInternalInventory") || !call.name.equals("<init>") ||
                    !call.desc.equals("("+INV+")V"))continue;
            // 1.1.3 loads an IntPredicate. 1.2.5 constructs it from a bit mask.
            AbstractInsnNode next=n.getNext();
            while(next!=null && (next.getOpcode()<0 || next.getOpcode()==ALOAD ||
                  next.getOpcode()==LLOAD || next.getOpcode()==INVOKEDYNAMIC))next=next.getNext();
            if(!(next instanceof MethodInsnNode))return false;
            MethodInsnNode source=(MethodInsnNode)next;
            if(!source.owner.equals("ae2/integration/modules/itemlists/transfer/InternalInventoryRecipeTransferSource")
                || !source.name.equals("<init>") || !source.desc.equals("(Lae2/api/inventories/InternalInventory;"+predicate+")V"))return false;
            InsnList patch=new InsnList();
            patch.add(new InsnNode(DUP));
            patch.add(new MethodInsnNode(INVOKESTATIC,GUARD,"markRecipeView","(Ljava/lang/Object;)V",false));
            m.instructions.insert(n,patch);
            InsnList filter=new InsnList();
            filter.add(new VarInsnNode(ALOAD,0));
            filter.add(new MethodInsnNode(INVOKESTATIC,GUARD,"permitted","("+predicate+PLAYER+")"+predicate,false));
            m.instructions.insertBefore(next,filter);
            hits++;
        }
        m.maxStack++;
        return hits==1;
    }

    private static final String TERM="ae2/container/me/items/ContainerCraftingTerm";
    private static final String FILL="ae2/core/network/serverbound/FillCraftingGridFromRecipePacket";

    // Only extend AE's local-slot exclusions at the three recipe call sites.
    // The grid, ME storage, auto-crafting and ordinary terminal clicks remain native.
    static boolean terminal(MethodNode m,String target){
        if(m.name.equals("transferRecipe"))return terminalButton(m);
        boolean isStatic=(m.access & ACC_STATIC)!=0;
        boolean plan=!isStatic && m.name.equals("growIngredientFromPlayerPlan")
            && m.desc.startsWith("(Lae2/container/interfaces/ICraftingGridContainer;"+MP+"[I"+LIST)
            && m.desc.endsWith(STACK+"I)"+STACK);
        boolean preview=!isStatic && m.name.equals("findMissingIngredients")
            && m.desc.equals("(Lit/unimi/dsi/fastutil/ints/Int2ObjectMap;)L"+TERM+"$MissingIngredientSlots;");
        boolean missing=isStatic && m.name.equals("getMissingInputsOnClient")
            && (m.desc.equals("(L"+TERM+";"+LIST+")"+LIST)
             || m.desc.equals("(L"+TERM+";Lit/unimi/dsi/fastutil/objects/ObjectArrayList;)"+LIST));
        if(!isStatic && m.name.equals("canApplyPlayerTakes") && m.desc.equals("("+MP+LIST+")Z"))
            return checkTakes(m);
        if(!isStatic && m.name.equals("planTransfer"))return terminalPlan(m);
        if(!plan && !preview && !missing)return false;
        int hits=0;
        for(AbstractInsnNode n:m.instructions.toArray()){
            if(!(n instanceof MethodInsnNode))continue;
            MethodInsnNode call=(MethodInsnNode)n;
            if(!call.name.equals("isPlayerInventorySlotLocked") || !call.desc.equals("(I)Z")
                || !call.owner.equals(plan?"ae2/container/interfaces/ICraftingGridContainer":TERM))continue;
            AbstractInsnNode index=n.getPrevious();
            if(!(index instanceof VarInsnNode) || index.getOpcode()!=ILOAD)return false;
            InsnList extra=new InsnList();
            extra.add(new VarInsnNode(ILOAD,((VarInsnNode)index).var));
            if(plan){
                extra.add(new VarInsnNode(ALOAD,2));
                extra.add(new FieldInsnNode(GETFIELD,"net/minecraft/entity/player/EntityPlayer",
                    member("field_71071_by","inventory"),INV));
            }else{
                extra.add(new VarInsnNode(ALOAD,0));
                extra.add(new MethodInsnNode(INVOKEVIRTUAL,TERM,"getPlayerInventory","()"+INV,false));
            }
            extra.add(new MethodInsnNode(INVOKESTATIC,GUARD,"terminalLocked","(ZI"+INV+")Z",false));
            m.instructions.insert(n,extra);
            hits++;
        }
        m.maxStack+=2;
        return hits==1;
    }

    // The terminal's two-argument error factory always re-enables the HEI button.
    // Its three-argument overload retains the native tooltip and highlights.
    private static AbstractInsnNode previousCode(AbstractInsnNode n){
        do{n=n.getPrevious();}while(n!=null && n.getOpcode()<0);
        return n;
    }

    private static boolean terminalButton(MethodNode m){
        String hei="ae2/integration/modules/hei/";
        String missing=TERM+"$MissingIngredientSlots";
        String map="Lit/unimi/dsi/fastutil/ints/Int2ObjectMap;";
        String args="(Lmezz/jei/api/gui/IRecipeLayout;L"+hei+"CraftingRecipeTransferAnalysis;";
        String result=")Lmezz/jei/api/recipe/transfer/IRecipeTransferError;";
        if(!m.desc.startsWith("(L"+TERM+";Lmezz/jei/api/gui/IRecipeLayout;"+PLAYER+"ZZ)"))return false;
        int recipe=-1,slots=-1;
        FieldInsnNode inputs=null;
        for(AbstractInsnNode n:m.instructions.toArray()){
            if(!(n instanceof MethodInsnNode))continue;
            MethodInsnNode call=(MethodInsnNode)n;
            if(call.owner.equals(TERM) && call.name.equals("findMissingIngredients")
                && call.desc.equals("("+map+")L"+missing+";")){
                AbstractInsnNode field=previousCode(n);
                if(field==null || field.getOpcode()!=GETFIELD || n.getNext().getOpcode()!=ASTORE)return false;
                inputs=(FieldInsnNode)field;
                AbstractInsnNode load=previousCode(inputs);
                if(!inputs.desc.equals(map) || load==null || load.getOpcode()!=ALOAD)return false;
                recipe=((VarInsnNode)load).var;
                slots=((VarInsnNode)n.getNext()).var;
            }
            if(inputs==null || !call.owner.equals(hei+"CraftingRecipeTransferUserError")
                || !call.name.equals("create") || !call.desc.equals(args+result))continue;
            InsnList flag=new InsnList();
            flag.add(new VarInsnNode(ALOAD,3));
            flag.add(new VarInsnNode(ALOAD,recipe));
            flag.add(new FieldInsnNode(GETFIELD,inputs.owner,inputs.name,inputs.desc));
            for(String method:new String[]{"missingSlots","craftableSlots"}){
                flag.add(new VarInsnNode(ALOAD,slots));
                flag.add(new MethodInsnNode(INVOKEVIRTUAL,missing,method,"()Lit/unimi/dsi/fastutil/ints/IntSet;",false));
            }
            flag.add(new MethodInsnNode(INVOKESTATIC,GUARD,"terminalButton",
                "("+PLAYER+"Ljava/util/Map;Ljava/util/Set;Ljava/util/Set;)Z",false));
            m.instructions.insertBefore(n,flag);
            call.desc=args+"Z"+result;
            m.maxStack+=4;
            return true;
        }
        return false;
    }

    // 1.2.5 may commit a partial grid even without an auto-crafting request.
    // Return the native no-plan value before anything has been extracted.
    private static boolean terminalPlan(MethodNode m){
        String plan=FILL+"$PlannedTransfer";
        String map="Lit/unimi/dsi/fastutil/objects/Object2ObjectMap;";
        if(!m.desc.equals("(Lae2/container/interfaces/ICraftingGridContainer;"+MP+
            "Lae2/api/inventories/InternalInventory;Lae2/api/stacks/KeyCounter;Lae2/util/prioritylist/IPartitionList;"+
            NONNULL+"ZLae2/api/networking/crafting/ICraftingService;)L"+plan+";"))return false;
        for(AbstractInsnNode n:m.instructions.toArray()){
            if(n.getOpcode()!=INVOKESPECIAL || n.getNext().getOpcode()!=ARETURN)continue;
            MethodInsnNode init=(MethodInsnNode)n;
            if(!init.owner.equals(plan) || !init.name.equals("<init>") || !init.desc.contains(map))continue;
            InsnList extra=new InsnList();
            extra.add(new InsnNode(DUP));
            extra.add(new InsnNode(DUP));
            extra.add(new FieldInsnNode(GETFIELD,plan,"grid",NONNULL));
            extra.add(new InsnNode(SWAP));
            extra.add(new FieldInsnNode(GETFIELD,plan,"toAutoCraft",map));
            extra.add(new VarInsnNode(ALOAD,2));
            extra.add(new VarInsnNode(ALOAD,6));
            extra.add(new VarInsnNode(ILOAD,7));
            extra.add(new MethodInsnNode(INVOKESTATIC,GUARD,"terminalPlan",
                "(Ljava/lang/Object;"+LIST+"Ljava/util/Map;"+PLAYER+LIST+"Z)Ljava/lang/Object;",false));
            extra.add(new TypeInsnNode(CHECKCAST,plan));
            m.instructions.insert(n,extra);
            m.maxStack+=5;
            return true;
        }
        return false;
    }

    // Recheck each planned slot at AE's own bounds check, before ME extraction.
    private static boolean checkTakes(MethodNode m){
        int hits=0;
        for(AbstractInsnNode n:m.instructions.toArray()){
            if(n.getOpcode()!=GETFIELD || n.getNext()==null || n.getNext().getOpcode()!=IFLT)continue;
            FieldInsnNode f=(FieldInsnNode)n;
            if(!f.owner.equals(FILL+"$PlayerTake") || !f.name.equals("slot") || !f.desc.equals("I"))continue;
            InsnList extra=new InsnList();
            extra.add(new VarInsnNode(ALOAD,1));
            extra.add(new MethodInsnNode(INVOKESTATIC,GUARD,"checkedTake","(I"+PLAYER+")I",false));
            m.instructions.insert(n,extra);
            hits++;
        }
        m.maxStack++;
        return hits==1;
    }

    static boolean server(MethodNode m,String target){
        if(!m.name.equals("getSlotWithStack"))return false;
        for(AbstractInsnNode n:m.instructions.toArray()){
            if(!(n instanceof MethodInsnNode))continue;
            MethodInsnNode call=(MethodInsnNode)n;
            if(call.owner.equals("net/minecraft/inventory/Slot") &&
                    (call.name.equals("canTakeStack") || call.name.equals("func_82869_a"))
                    && call.desc.equals("("+PLAYER+")Z")){
                m.instructions.set(n,new MethodInsnNode(INVOKESTATIC,GUARD,"canTake",
                    "(Lnet/minecraft/inventory/Slot;"+PLAYER+")Z",false));
                return true;
            }
        }
        return false;
    }
}
