package mycraft.yuyears.neofavoriteitems.legacy;

import java.lang.reflect.Method;
import net.minecraftforge.fml.common.Loader;

// Optional bridge. Never reference an optional mod type in a field or method descriptor.
final class Sorting {
    private static final Policy.Action[] MIRRORED = {
        Policy.Action.DROP, Policy.Action.THROW, Policy.Action.SHIFT, Policy.Action.RIGHT,
        Policy.Action.LEFT, Policy.Action.DRAG, Policy.Action.SWAP
    };
    private Method cap,read,write,sync;
    private boolean failed, suspended;
    void bypass(Nfi client,boolean active){
        if(active==suspended)return;
        suspended=active;
        if(client.options.sync || client.favorites.mirrored!=0){
            client.refreshMirrors();
            // A save during Tab may have recorded a different set of owned locks.
            if(!active)client.favorites.persistMirrors();
        }
    }
    boolean available() { return !failed && Loader.isModLoaded("bogosorter"); }
    void change(Favorites state,int index,boolean mirror) {
        changeAll(state,Favorites.mask(index),mirror);
    }
    void changeAll(Favorites state,long mask,boolean mirror){
        if(!available())return;
        try{
            boolean changed=false;
            for(long bits=mask & ((1L<<36)-1);bits!=0;bits&=bits-1)
                changed |= update(state,Long.numberOfTrailingZeros(bits),mirror);
            if(changed)sync.invoke(null);
        }catch(ReflectiveOperationException | RuntimeException | LinkageError e){
            failed=true;
            Nfi.LOG.warn("BogoSorter integration disabled. Local slot protection stays active.",e);
        }
    }
    private boolean update(Favorites state,int index,boolean mirror) throws ReflectiveOperationException {
        long flag = Favorites.mask(index);
        // Bogo's persistent lock also disables Q and several manual actions.
        // Keep it only while those permissions agree. Never release a user-owned lock.
        Policy p=Policy.client;
        if(suspended)mirror=false;
        if (mirror) {
            mycraft.yuyears.neofavoriteitems.NeoFavoriteItemsConfig.LockBehavior r=Nfi.rules().lockBehavior;
            mirror=!p.allow(index,Policy.Action.SORT);
            for (Policy.Action action : MIRRORED) {
                if (!mirror || !p.denies(index,action,Rules.enforced(r,action),false)) {
                    mirror=false;
                    break;
                }
            }
        }
        boolean owned = (state.mirrored & flag)!=0;
        if(!mirror && !owned)return false;
        if(cap==null) {
            String base="com.cleanroommc.bogosorter.common.lock.";
            Class<?> api=Class.forName(base+"LockSlotCapability");
            Class<?> hooks=Class.forName(base+"SlotLock");
            cap=hooks.getMethod("getClientCap");
            read=api.getMethod("isSlotLocked",int.class);
            write=api.getMethod("setSlotLocked",int.class,boolean.class);
            sync=hooks.getMethod("sendChangesToServer");
        }
        Object locks=cap.invoke(null);
        boolean before=(Boolean)read.invoke(locks,index);
        boolean after=mirror && state.locked(index);
        if(before!=after && (owned || after)) {
            write.invoke(locks,index,after);
            if(after)state.mirrored|=flag;
        }
        if(!after)state.mirrored&=~flag;
        return before!=after && (owned || after);
    }
}
