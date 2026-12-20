package mycraft.yuyears.neofavoriteitems.bootstrap;
import net.minecraftforge.fml.relauncher.IFMLLoadingPlugin;
import java.util.Map;
@IFMLLoadingPlugin.MCVersion("1.12.2")
@IFMLLoadingPlugin.SortingIndex(1100)
@IFMLLoadingPlugin.TransformerExclusions({"mycraft.yuyears.neofavoriteitems.bootstrap."})
public final class Loading implements IFMLLoadingPlugin {
    public String[] getASMTransformerClass(){return new String[]{"mycraft.yuyears.neofavoriteitems.bootstrap.ClickTransformer"};}
    public String getModContainerClass(){return null;}
    public String getSetupClass(){return null;}
    public void injectData(Map<String,Object> data){}
    public String getAccessTransformerClass(){return null;}
}
