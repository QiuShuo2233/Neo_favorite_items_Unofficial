import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import java.nio.file.*;
import java.util.zip.*;
// Isolated test fixture. Keep the mod's transfer, layout and addInventorySlots methods.
// Replace only the tile construction with a Forge item handler (no running MMCE world).
public class PrepareBus implements Opcodes {
    public static void main(String[] args)throws Exception {
        String pkg="hellfirepvp/modularmachinery/common/container/";
        try(ZipFile jar=new ZipFile(args[0])){
            for(String type:new String[]{"ContainerBase","ContainerUpgradeBus"}){
                String path=pkg+type+".class";
                Path dest=Paths.get(args[1],path);
                Files.createDirectories(dest.getParent());
                byte[] data=jar.getInputStream(jar.getEntry(path)).readAllBytes();
                if(type.equals("ContainerUpgradeBus")){
                    ClassNode c=new ClassNode();new ClassReader(data).accept(c,0);
                    c.signature=null;
                    c.methods.removeIf(m->m.name.equals("<init>"));
                    MethodVisitor m=c.visitMethod(ACC_PUBLIC,"<init>","(Lnet/minecraft/entity/player/EntityPlayer;)V",null,null);
                    m.visitCode();m.visitVarInsn(ALOAD,0);m.visitInsn(ACONST_NULL);m.visitVarInsn(ALOAD,1);
                    m.visitMethodInsn(INVOKESPECIAL,c.superName,"<init>","(Lnet/minecraft/tileentity/TileEntity;Lnet/minecraft/entity/player/EntityPlayer;)V",false);
                    m.visitVarInsn(ALOAD,0);m.visitTypeInsn(NEW,"net/minecraftforge/items/ItemStackHandler");m.visitInsn(DUP);m.visitIntInsn(BIPUSH,18);
                    m.visitMethodInsn(INVOKESPECIAL,"net/minecraftforge/items/ItemStackHandler","<init>","(I)V",false);
                    m.visitIntInsn(BIPUSH,18);
                    m.visitMethodInsn(INVOKESPECIAL,c.name,"addInventorySlots","(Lnet/minecraftforge/items/IItemHandlerModifiable;I)V",false);
                    m.visitInsn(RETURN);m.visitMaxs(4,2);m.visitEnd();
                    ClassWriter w=new ClassWriter(0);c.accept(w);data=w.toByteArray();
                }
                Files.write(dest,data);
            }
        }
    }
}