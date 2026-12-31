package nfitest;
import net.minecraftforge.fml.relauncher.IFMLLoadingPlugin;
import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
@IFMLLoadingPlugin.MCVersion("1.12.2")
@IFMLLoadingPlugin.SortingIndex(1200)
@IFMLLoadingPlugin.TransformerExclusions({"nfitest."})
public final class TakeKeys17 implements IFMLLoadingPlugin,IClassTransformer {
    public String[] getASMTransformerClass(){return new String[]{"nfitest.TakeKeys17"};}
    public String getModContainerClass(){return null;}
    public String getSetupClass(){return null;}
    public void injectData(java.util.Map<String,Object> data){}
    public String getAccessTransformerClass(){return null;}
    public static boolean key(int code){return code==15?Boolean.getBoolean("test.nfi.tab"):code==57&&Boolean.getBoolean("test.nfi.space");}
    public static boolean ctrl(){return Boolean.getBoolean("test.nfi.ctrl");}
    public byte[] transform(String raw,String name,byte[] bytes){
        if(bytes==null||!("ae2.integration.modules.hei.CraftingRecipeTransferHandler".equals(name)||"ae2.client.gui.me.common.TerminalGridInteraction".equals(name)||"ae2.client.gui.AEBaseGui".equals(name)||
            "mycraft.yuyears.neofavoriteitems.legacy.Nfi".equals(name)||"mycraft.yuyears.neofavoriteitems.legacy.ClickGuard".equals(name)))return bytes;
        ClassNode type=new ClassNode();
        new ClassReader(bytes).accept(type,0);
        int count=0;
        for(Object item:type.methods){
            MethodNode method=(MethodNode)item;
            for(AbstractInsnNode insn:method.instructions.toArray()){
                if(insn instanceof MethodInsnNode c && c.owner.equals("net/minecraft/client/gui/GuiScreen")&&c.name.equals("func_146271_m")&&c.desc.equals("()Z")){
                    c.owner="nfitest/TakeKeys17";c.name="ctrl";count++;
                }
                if(insn instanceof MethodInsnNode call&&call.owner.endsWith("/input/Keyboard")
                   &&call.name.equals("isKeyDown")&&call.desc.equals("(I)Z")){
                    call.owner="nfitest/TakeKeys17";call.name="key";count++;
                }
            }
        }
        System.out.println("SIM_INPUT "+name+" "+count);
        ClassWriter writer=new ClassWriter(0);
        type.accept(writer);
        return writer.toByteArray();
    }
}
