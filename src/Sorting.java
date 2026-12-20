package mycraft.yuyears.neofavoriteitems.legacy;

import java.lang.reflect.Method;
import net.minecraftforge.fml.common.Loader;

// Optional bridge. Never reference an optional mod type in a field or method descriptor.
final class Sorting {
    private Method cap,read,write,sync;
    private boolean failed;
    boolean available() { return !failed && Loader.isModLoaded("bogosorter"); }
    void change(Favorites state,int index,boolean mirror) {
        long flag = Favorites.mask(index);
        boolean owned = (state.mirrored & flag)!=0;
        if (!available() || (!mirror && !owned)) return;
        try {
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
            boolean after=state.locked(index);
            if(before!=after && (owned || after)) {
                write.invoke(locks,index,after);
                sync.invoke(null);
                if(after)state.mirrored|=flag;
            }
            if(!after)state.mirrored&=~flag;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            failed=true;
            Nfi.LOG.warn("BogoSorter integration disabled. Local slot protection stays active.",e);
        }
    }
}
