package mycraft.yuyears.neofavoriteitems.legacy;

import net.minecraft.client.Minecraft;
import mycraft.yuyears.neofavoriteitems.ServerConfigAccess;

final class ClientLockSync {
    private Object lastConnection;
    private ServerLocks sent;
    private long revision,lastVersion;
    boolean extensions;
    void enable(Object handler){if(handler==lastConnection)extensions=true;}
    long revision(){return revision;}
    boolean stale(long incoming){return incoming<revision;}
    void restored(long incoming){revision=incoming;sent=null;}
    void sync(Nfi client){
        Favorites favorites=client.favorites;
        EnderSlots ender=client.ender;
        Minecraft m=Minecraft.getMinecraft();
        Object connection=m.getConnection();
        if(m.player==null || connection==null){if(lastConnection!=null)ServerConfigAccess.reset();Batch.supergiantConnection=Batch.destinationConnection=null;lastConnection=null;sent=null;extensions=false;CreativePick.Client.clear();return;}
        if(!m.isIntegratedServerRunning() && !Entry.remote)return;
        if(lastConnection!=connection){
            favorites.update(m);revision=0;extensions=false;
            CreativePick.Client.attach(connection);
            if(!m.isIntegratedServerRunning())ServerConfigAccess.request();
            else Entry.network.sendToServer(new Rules());
        }
        CreativePick.Client.renew(connection);
        int flags=Nfi.bypassHeld()?0:3;
        int window=favorites.bagBits==0?-1:m.player.openContainer.windowId;
        int page=ender.page();
        if(lastConnection==connection && sent!=null && sent.bits==favorites.bits && sent.extended==extensions && (!extensions||sent.extra==favorites.extra) &&
           sent.bag==favorites.bagBits && sent.window==window && sent.page==page && sent.flags==flags&&lastVersion==Policy.client.version&&java.util.Objects.equals(sent.bagId,ender.id()))return;
        if(m.isIntegratedServerRunning())client.sorting.bypass(client,flags==0);
        lastConnection=connection;
        sent=new ServerLocks(favorites.bits,favorites.bagBits,window,page,flags);
        sent.extended=extensions;if(extensions)sent.extra=favorites.extra;
        sent.revision=++revision;sent.bagId=ender.id();sent.policy.from(Policy.client);lastVersion=Policy.client.version;
        Entry.network.sendToServer(sent);
    }
}
