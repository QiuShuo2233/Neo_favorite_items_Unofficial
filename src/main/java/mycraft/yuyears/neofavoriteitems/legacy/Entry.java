package mycraft.yuyears.neofavoriteitems.legacy;

import java.util.Map;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.network.NetworkCheckHandler;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

@Mod(guiFactory="mycraft.yuyears.neofavoriteitems.legacy.Factory",modid=Entry.ID,name="Neo Favorite Items",version=Entry.VERSION,acceptedMinecraftVersions="[1.12.2]",acceptableRemoteVersions="*")
public final class Entry {
    static final String ID="neo_favorite_items", VERSION="1.12.2-2.0.0-dev";
    static volatile boolean remote;
    static SimpleNetworkWrapper network;
    @NetworkCheckHandler public boolean peer(Map<String,String> mods,Side side){
        if(side==Side.SERVER)remote=VERSION.equals(mods.get(ID));
        return true;
    }
    @Mod.EventHandler public void commands(net.minecraftforge.fml.common.event.FMLServerStartingEvent event) {
        event.registerServerCommand(new HookCommand());
    }
    @Mod.EventHandler public void start(FMLInitializationEvent event){
        java.io.File config=net.minecraftforge.fml.common.Loader.instance().getConfigDir();
        mycraft.yuyears.neofavoriteitems.bootstrap.HookReport.start(config.toPath().toAbsolutePath().getParent().resolve("logs"));
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new HookCommand());
        Vault.init(config);DeathGuard.init();net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new DeathGuard());
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new UseGuard());
        java.io.File legacy=new java.io.File(config,"NFI/client.properties");
        boolean migrate=legacy.isFile()&&!new java.io.File(config,"NFI/server/server-rules.toml").exists();
        boolean visuals=!new java.io.File(config,"NFI/client/rendering.toml").exists();
        boolean feedback=!new java.io.File(config,"NFI/client/logic.toml").exists();
        mycraft.yuyears.neofavoriteitems.ConfigManager.getInstance().initialize(config.toPath());
        if(event.getSide()==Side.CLIENT)Nfi.migrate(legacy,migrate,visuals,feedback);
        network=NetworkRegistry.INSTANCE.newSimpleChannel("nfi_lock_v2");
        network.registerMessage(ServerLocks.Receive.class,ServerLocks.class,0,Side.SERVER);
        network.registerMessage(ServerLocks.Client.class,ServerLocks.class,0,Side.CLIENT);
        network.registerMessage(Rules.Receive.class,Rules.class,1,Side.SERVER);
        network.registerMessage(Rules.Client.class,Rules.class,1,Side.CLIENT);
        network.registerMessage(CreativePick.Receive.class,CreativePick.class,2,Side.SERVER);
        if(event.getSide()==Side.CLIENT)new Nfi().init(event);
        System.out.println("[NFI] 2.0.0-dev ready on "+event.getSide());
    }
}
