package mycraft.yuyears.neofavoriteitems.legacy;

import static mycraft.yuyears.neofavoriteitems.legacy.Nfi.*;
import net.minecraft.client.Minecraft;

final class ClientLifecycle {
    private static final long PLAYER_MASK=(1L<<41)-1;
    private final Nfi owner;
    ClientLifecycle(Nfi owner){this.owner=owner;}
    private Object mirrorWorld;
    void refreshMirrors(){
        Minecraft m=Minecraft.getMinecraft();
        if(m.player==null || !m.isIntegratedServerRunning() || !owner.sorting.available())return;
        owner.sorting.changeAll(owner.favorites,owner.favorites.bits|owner.favorites.mirrored,owner.options.sync);
    }
    void remember(boolean save){
        Minecraft mc=Minecraft.getMinecraft();if(mc.player==null)return;
        boolean dirty=false;
        for(long b=owner.favorites.bits&PLAYER_MASK;b!=0;b&=b-1){
            int i=Long.numberOfTrailingZeros(b);
            if(!Policy.client.allow(i,Policy.Action.MEMORY)){if(Policy.client.memory[i]!=null){Policy.client.memory[i]=null;Policy.client.version++;dirty=true;}continue;}
            dirty|=Policy.client.remembers(i,mc.player.inventory.getStackInSlot(i));
        }
        if(save && dirty)owner.favorites.save();
    }
    private long keptAfterDeath;
    void tick(Minecraft mc){
        owner.favorites.update(mc);Batch.tick(owner,mc);
        if(mc.world==null){
            if(mirrorWorld!=null){owner.ender.reset(owner.favorites);mirrorWorld=null;}
        }
        else if(mc.player!=null && mc.player.ticksExisted>=20 && mc.world!=mirrorWorld){
            mirrorWorld=mc.world;
            long before=owner.favorites.mirrored;
            refreshMirrors();
            if(before!=owner.favorites.mirrored)owner.favorites.save();
        }
        if(mc.player==null)keptAfterDeath=0;
        else if(mc.player.getHealth()<=0)keptAfterDeath=owner.favorites.bits;
        else if(keptAfterDeath!=0&&mc.player.ticksExisted>40){
            keptAfterDeath&=owner.favorites.bits;
            for(long mask=keptAfterDeath&PLAYER_MASK;mask!=0;mask&=mask-1){
                int i=Long.numberOfTrailingZeros(mask);
                if(!mc.player.inventory.getStackInSlot(i).isEmpty())keptAfterDeath&=~(1L<<i);
            }
        }
        if(mc.player!=null&&mc.player.ticksExisted%10==0)remember(true);
        if(mc.player!=null && mc.player.ticksExisted>40 && mc.player.getHealth()>0 && rules().general.autoUnlockEmptySlots){
            long exempt=death()==0?0:keptAfterDeath;
            for(long mask=owner.favorites.bits&PLAYER_MASK&~exempt;mask!=0;mask&=mask-1){
                int i=Long.numberOfTrailingZeros(mask);
                if(mc.player.inventory.getStackInSlot(i).isEmpty())owner.set(i,false);
            }
        }
    }
}
