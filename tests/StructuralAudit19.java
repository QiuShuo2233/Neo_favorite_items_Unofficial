package mycraft.yuyears.neofavoriteitems.bootstrap;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.jar.*;
import java.util.stream.Stream;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import org.objectweb.asm.tree.analysis.*;
/** Read-only, static signature audit of the actual pack. It never loads a mod
 * or treats a matched candidate as proof of every runtime entry point. */
public final class StructuralAudit19 {
    static byte[] bytes(InputStream in)throws IOException{
        try(InputStream src=in;ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] b=new byte[8192];int n;while((n=src.read(b))>=0)out.write(b,0,n);return out.toByteArray();
        }
    }
    static boolean transformed(MethodNode method){
        for(AbstractInsnNode n:method.instructions.toArray())if(n instanceof MethodInsnNode){
            MethodInsnNode m=(MethodInsnNode)n;
            if(m.owner.equals(HookCode.HOOK)&&(m.name.equals("actualCandidate")||m.name.equals("actualSource")))return true;
            if(m.owner.equals(HookCode.PKG+"UseGuard")&&(m.name.equals("baubleCandidate")||m.name.equals("armorEligible")))return true;
        }
        return false;
    }
    public static void main(String[] args)throws Exception{
        Path mods=Paths.get(args[0]);List<Path> jars=new ArrayList<>();
        try(Stream<Path> walk=Files.walk(mods)){walk.filter(f->Files.isRegularFile(f)&&f.getFileName().toString().endsWith(".jar")&&!f.getFileName().toString().contains("neo_favorite_items")&&!f.getFileName().toString().matches("(nfi|testonly)[.]jar")).forEach(jars::add);}
        Collections.sort(jars);
        int classes=0,possible=0,registered=0,matched=0,methods=0,unproven=0,verifyFailure=0,unreadable=0;Set<String> unique=new TreeSet<>();
        for(Path file:jars)try(JarFile jar=new JarFile(file.toFile())){
            Enumeration<JarEntry> entries=jar.entries();
            while(entries.hasMoreElements()){
                JarEntry entry=entries.nextElement();if(!entry.getName().endsWith(".class"))continue;
                classes++;byte[] input=bytes(jar.getInputStream(entry));if(!GenericHooks.possible(input))continue;possible++;
                String name=entry.getName().replace('/','.').replaceFirst("\\.class$","");
                if(HookRegistry.get(name)!=null){registered++;continue;}
                ClassNode copy=new ClassNode();int n=0;
                try{new ClassReader(input).accept(copy,0);n=GenericHooks.apply(copy);}
                catch(RuntimeException|LinkageError ex){unproven++;System.out.println("UNPROVEN "+file.getFileName()+" "+name+" "+ex.getClass().getSimpleName());continue;}
                if(n==0)continue;
                try{
                    ClassWriter w=new ClassWriter(0);copy.accept(w);new ClassReader(w.toByteArray());
                    int tested=0;
                    for(Object x:copy.methods){MethodNode m=(MethodNode)x;if(transformed(m)){new Analyzer<BasicValue>(new BasicVerifier()).analyze(copy.name,m);tested++;}}
                    if(tested!=n)throw new AssertionError("transformed method count "+tested+"/"+n);
                    matched++;methods+=tested;unique.add(name);
                    System.out.println("STATIC VERIFIED "+file.getFileName()+" "+name+" methods="+tested);
                }catch(Throwable ex){verifyFailure++;System.out.println("VERIFY FAILURE "+file.getFileName()+" "+name+" "+ex);}
            }
        }catch(IOException ex){unreadable++;System.out.println("UNREADABLE "+file.getFileName()+" "+ex.getClass().getSimpleName());}
        System.out.println("STRUCTURAL TOTAL jars="+jars.size()+" classes="+classes+" prefilter="+possible+" alreadyRegistered="+registered+" matchedClasses="+matched+" distinct="+unique.size()+" methods="+methods+" unclear="+unproven+" verifyFailure="+verifyFailure+" unreadable="+unreadable);
        if(verifyFailure!=0||unreadable!=0)throw new IllegalStateException("Incomplete static verification");
    }
}