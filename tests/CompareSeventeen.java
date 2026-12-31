import java.util.*;
import java.util.jar.*;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

/** Check the public surface and compare classes without source line numbers. */
public final class CompareSeventeen {
    static final class Snapshot {
        final Map<String,byte[]> code=new TreeMap<>();
        final Set<String> visible=new TreeSet<>(), members=new TreeSet<>();
        Snapshot(String file)throws Exception {
            try(JarFile jar=new JarFile(file)){
                for(JarEntry entry:Collections.list(jar.entries())){
                    String name=entry.getName();
                    if(entry.isDirectory())continue;
                    byte[] bytes;
                    try(java.io.InputStream in=jar.getInputStream(entry)){bytes=in.readAllBytes();}
                    if(name.endsWith(".class")){
                        ClassNode node=new ClassNode();
                        new ClassReader(bytes).accept(node,ClassReader.SKIP_DEBUG);
                        for(FieldNode f:node.fields)add(node.name,f.access,f.name,f.desc);
                        for(MethodNode m:node.methods)add(node.name,m.access,m.name,m.desc);
                        ClassWriter writer=new ClassWriter(0);node.accept(writer);bytes=writer.toByteArray();
                    }
                    code.put(name,bytes);
                }
            }
        }
        void add(String owner,int access,String name,String desc){
            String id=owner+"."+name+" "+desc;
            members.add(id);
            if((access&Opcodes.ACC_PRIVATE)==0)visible.add(id+" "+access);
        }
    }
    public static void main(String[] args)throws Exception {
        Snapshot before=new Snapshot(args[0]),after=new Snapshot(args[1]);
        if(!before.code.keySet().equals(after.code.keySet()))throw new AssertionError("file list changed");
        if(!before.visible.equals(after.visible))throw new AssertionError("nonprivate members changed");
        System.out.println("Identical paths and nonprivate signatures: "+before.code.size()+" paths, "+after.visible.size()+" members");
        for(String key:before.code.keySet())if(!Arrays.equals(before.code.get(key),after.code.get(key)))
            System.out.println("Changed excluding debug info: "+key);
        for(String k:before.members)if(!after.members.contains(k))System.out.println("Removed: "+k);
        for(String k:after.members)if(!before.members.contains(k))System.out.println("Added: "+k);
    }
}
