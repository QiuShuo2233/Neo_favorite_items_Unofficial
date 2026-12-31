package nfitest;
import net.minecraftforge.fml.relauncher.IFMLLoadingPlugin;
import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
@IFMLLoadingPlugin.MCVersion("1.12.2")
@IFMLLoadingPlugin.SortingIndex(1200)
@IFMLLoadingPlugin.TransformerExclusions({"nfitest."})
public final class WheelKeys implements IFMLLoadingPlugin,IClassTransformer {
    public String[] getASMTransformerClass(){return new String[]{"nfitest.WheelKeys"};}
    public String getModContainerClass(){return null;}
    public String getSetupClass(){return null;}
    public void injectData(java.util.Map<String,Object> data){}
    public String getAccessTransformerClass(){return null;}
    public static boolean key(int code){
        return (code==29||code==157)&&Boolean.getBoolean("test.wheelCtrl");
    }
    public static int wheel(){return Integer.getInteger("test.wheelDelta",0);}
    public byte[] transform(String raw,String name,byte[] bytes){
        if(bytes==null||!("net.minecraft.client.gui.GuiScreen".equals(name)||
            "yalter.mousetweaks.Main".equals(name)||
            "mycraft.yuyears.neofavoriteitems.legacy.ClientInput".equals(name)))return bytes;
        ClassNode type=new ClassNode();
        new ClassReader(bytes).accept(type,0);
        int count=0;
        for(Object item:type.methods){
            MethodNode method=(MethodNode)item;
            for(AbstractInsnNode insn:method.instructions.toArray()){
                if(insn instanceof MethodInsnNode call&&call.owner.endsWith("/input/Mouse")
                   &&call.name.equals("getEventDWheel")&&call.desc.equals("()I")){
                    call.owner="nfitest/WheelKeys";call.name="wheel";count++;
                }
                if(insn instanceof MethodInsnNode call&&call.owner.endsWith("/input/Keyboard")
                   &&call.name.equals("isKeyDown")&&call.desc.equals("(I)Z")){
                    call.owner="nfitest/WheelKeys";call.name="key";count++;
                }
            }
        }
        System.out.println("SIM_INPUT "+name+" "+count);
        ClassWriter writer=new ClassWriter(0);
        type.accept(writer);
        return writer.toByteArray();
    }
}
