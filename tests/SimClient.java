package nfitest;
import net.minecraftforge.fml.relauncher.IFMLLoadingPlugin;
import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
@IFMLLoadingPlugin.MCVersion("1.12.2")
@IFMLLoadingPlugin.SortingIndex(1200)
@IFMLLoadingPlugin.TransformerExclusions({"nfitest."})
public final class SimClient implements IFMLLoadingPlugin,IClassTransformer {
    public String[] getASMTransformerClass(){return new String[]{"nfitest.SimClient"};}
    public String getModContainerClass(){return null;}
    public String getSetupClass(){return null;}
    public void injectData(java.util.Map<String,Object> data){}
    public String getAccessTransformerClass(){return null;}
    public static boolean key(int code){return code==57&&Boolean.getBoolean("test.nfi.space");}
    public byte[] transform(String raw,String name,byte[] bytes){
        if(bytes==null||!"mycraft.yuyears.neofavoriteitems.legacy.Batch".equals(name))return bytes;
        ClassNode type=new ClassNode();
        new ClassReader(bytes).accept(type,0);
        for(Object item:type.methods){
            MethodNode method=(MethodNode)item;
            if("paired".equals(method.name)&&"()Z".equals(method.desc)){
                method.instructions.clear();
                method.localVariables=null;
                method.instructions.add(new InsnNode(Opcodes.ICONST_0));
                method.instructions.add(new InsnNode(Opcodes.IRETURN));
            }
        }
        ClassWriter writer=new ClassWriter(0);
        type.accept(writer);
        return writer.toByteArray();
    }
}
