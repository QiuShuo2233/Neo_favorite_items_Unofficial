package mycraft.yuyears.neofavoriteitems.legacy;
import net.minecraft.entity.player.*;
import net.minecraft.item.ItemStack;
import net.minecraft.init.Blocks;
import net.minecraftforge.event.entity.player.PlayerEvent;

// Synchronous death/clone callbacks on disposable players. No respawn or logout.
final class DeathNine {
    static boolean exercise(EntityPlayerMP p,int expected){
        if(Vault.death!=expected||InventoryHooks.policy(p.field_71071_by,0)==null)return false;
        InventoryPlayer inv=p.field_71071_by;
        ItemStack old=inv.func_70301_a(0),next=inv.func_70301_a(1);
        float hp=p.func_110143_aJ();
        try{
            ItemStack locked=new ItemStack(Blocks.field_150348_b,3),free=new ItemStack(Blocks.field_150348_b,2);
            inv.func_70299_a(0,locked);inv.func_70299_a(1,free);
            p.func_70606_j(0);
            boolean retained=DeathGuard.skip(false,inv,locked);
            if(DeathGuard.skip(false,inv,free)||retained!=(expected==2))return false;
            if(retained){
                EntityPlayerMP clone=new EntityPlayerMP(p.func_184102_h(),p.func_71121_q(),p.func_146103_bH(),
                    new net.minecraft.server.management.PlayerInteractionManager(p.func_71121_q()));
                new DeathGuard().clonePlayer(new PlayerEvent.Clone(clone,p,true));
                return inv.func_70301_a(0).func_190926_b()&&clone.field_71071_by.func_70301_a(0)==locked&&inv.func_70301_a(1)==free;
            }
            return true;
        }finally{p.func_70606_j(hp);inv.func_70299_a(0,old);inv.func_70299_a(1,next);}
    }
}
