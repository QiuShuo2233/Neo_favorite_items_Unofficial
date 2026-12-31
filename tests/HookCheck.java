package mycraft.yuyears.neofavoriteitems.bootstrap;

import java.io.*;
import java.util.*;
import java.util.jar.*;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import org.objectweb.asm.tree.analysis.*;

/** Transforms real class bytes without loading game classes. Run in a separate JVM. */
public final class HookCheck {
    static final ClickTransformer TRANSFORMER = new ClickTransformer();
    static int checks;
    static void check(boolean ok, String context) {
        if (!ok) throw new AssertionError(context);
        checks++;
    }
    static byte[] read(JarFile jar, JarEntry entry) throws IOException {
        try (InputStream in=jar.getInputStream(entry); ByteArrayOutputStream out=new ByteArrayOutputStream()) {
            byte[] buf=new byte[8192];
            for (int n; (n=in.read(buf))!=-1;) out.write(buf,0,n);
            return out.toByteArray();
        }
    }
    static byte[] remove(byte[] bytes, String method) {
        ClassNode node=new ClassNode();
        new ClassReader(bytes).accept(node,0);
        boolean found=node.methods.removeIf(m -> ((MethodNode)m).name.equals(method));
        if (!found) throw new AssertionError(method);
        ClassWriter writer=new ClassWriter(0);
        node.accept(writer);
        return writer.toByteArray();
    }
    public static void main(String[] args)throws Exception {
        Map<String,byte[]> originals=new LinkedHashMap<>();
        Set<String> missing=new LinkedHashSet<>();
        for (HookAdapter hook: HookRegistry.all()) missing.add(hook.target);
        int count=0;
        for (String arg:args) try (JarFile jar=new JarFile(arg)) {
            for (HookAdapter hook: HookRegistry.all()) {
                String target=hook.target;
                JarEntry entry=jar.getJarEntry(target.replace('.','/')+".class");
                if (entry==null) continue;
                byte[] original=read(jar,entry);
                originals.put(target,original);
                byte[] changed=TRANSFORMER.transform(target,target,original);
                check(changed!=original,target+" in "+new File(arg).getName());
                ClassNode checked=new ClassNode();
                new ClassReader(changed).accept(checked,0);
                for (Object item:checked.methods) {
                    MethodNode method=(MethodNode)item;
                    if ((method.access & (Opcodes.ACC_ABSTRACT|Opcodes.ACC_NATIVE))==0) {
                        try { new Analyzer<>(new BasicVerifier()).analyze(checked.name,method); }
                        catch (AnalyzerException error) {throw new AssertionError(target+"."+method.name+method.desc,error);}
                    }
                }
                missing.remove(target);
                count++;
            }
        }
        check(missing.isEmpty(),"Missing "+missing);
        check(!HookReport.degraded(),"clean core");
        System.out.println("COVERAGE "+originals.size()+" targets, "+count+" class files");
        String inv="net.minecraft.entity.player.InventoryPlayer";
        byte[] full=originals.get(inv);
        byte[] dedicated=remove(full,"func_184434_a");
        check(TRANSFORMER.transform(inv,inv,dedicated)==dedicated,"client needs creative pick setter");
        Loading.dedicated=true;
        check(TRANSFORMER.transform(inv,inv,dedicated)!=dedicated,"dedicated inventory supports nine hooks");
        byte[] missingRecipe=remove(dedicated,"func_194014_c");
        check(TRANSFORMER.transform(inv,inv,missingRecipe)==missingRecipe,"dedicated needs recipe search");
        byte[] missingShared=remove(full,"func_194014_c");
        check(TRANSFORMER.transform(inv,inv,missingShared)==missingShared,"unified needs all ten");
        check(TRANSFORMER.transform(inv,inv,full)!=full && !HookReport.degraded(),"unified restores full coverage");
        Loading.dedicated=false;
        String mod="invtweaks.container.DirectContainerManager";
        byte[] broken=remove(originals.get(mod),"moveSome");
        byte[] snapshot=broken.clone();
        check(TRANSFORMER.transform(mod,mod,broken)==broken && Arrays.equals(snapshot,broken),"partial edit discarded");
        check(HookReport.summary().contains("failed=1 ") && !HookReport.degraded(),"optional failure isolated");
        String good="invtweaks.container.MirroredContainerManager";
        check(TRANSFORMER.transform(good,good,originals.get(good))!=originals.get(good),"next adapter works");
        check(TRANSFORMER.transform("x","unregistered",broken)==broken,"unregistered untouched");
        String container="net.minecraft.inventory.Container";
        byte[] core=remove(originals.get(container),"func_184996_a");
        check(TRANSFORMER.transform(container,container,core)==core && HookReport.degraded(),"partial core signals degradation");
        System.out.println("PASS hook checks "+checks);
    }
}
