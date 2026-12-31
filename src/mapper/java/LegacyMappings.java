import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;
import org.objectweb.asm.*;
import org.objectweb.asm.commons.*;
import org.tukaani.xz.LZMAInputStream;

/** Local compile API and inverse member mapping for Forge 1.12.2. Never shipped in the mod. */
public final class LegacyMappings {
    private static final int HEADERS = ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES;
    private final Map<String,String> stable = new HashMap<>();
    private final Map<String,String> classes = new HashMap<>();
    private final Map<String,String> srg = new HashMap<>();
    private final Map<String,String> reverse = new HashMap<>();
    private final Map<String,List<String>> parents = new HashMap<>();

    private void load(Path forge, Path mapping) throws IOException {
        try (ZipFile f = new ZipFile(forge.toFile());
             BufferedReader reader = reader(new LZMAInputStream(f.getInputStream(f.getEntry("deobfuscation_data-1.12.2.lzma"))))) {
            for (String line; (line=reader.readLine())!=null;) {
                String[] p=line.split(" ");
                if (p[0].equals("CL:")) classes.put(p[1],p[2]);
                if (p[0].equals("FD:")) srg.put(p[1],simple(p[2]));
                if (p[0].equals("MD:")) srg.put(p[1]+p[2],simple(p[3]));
            }
        }
        try (ZipFile zip=new ZipFile(mapping.toFile())) {
            for (String file:new String[]{"fields.csv","methods.csv"}) {
                try (BufferedReader reader=reader(zip.getInputStream(zip.getEntry(file)))) {
                    reader.readLine();
                    for (String line; (line=reader.readLine())!=null;) {
                        String[] p=line.split(",",3);
                        stable.put(p[0],p[1]);
                    }
                }
            }
        }
    }
    private static BufferedReader reader(InputStream in) {
        return new BufferedReader(new InputStreamReader(in,StandardCharsets.UTF_8));
    }
    private static String simple(String s) {return s.substring(s.lastIndexOf('/')+1);}

    private final Remapper toSrg = new Remapper() {
        @Override public String map(String name) {return classes.getOrDefault(name,name);}
        @Override public String mapFieldName(String owner,String name,String desc) {
            return srg.getOrDefault(owner+"/"+name,name);
        }
        @Override public String mapMethodName(String owner,String name,String desc) {
            return srg.getOrDefault(owner+"/"+name+desc,name);
        }
    };

    private final Remapper toMcp = new Remapper() {
        @Override public String mapFieldName(String owner,String name,String desc) {return stable.getOrDefault(name,name);}
        @Override public String mapMethodName(String owner,String name,String desc) {return stable.getOrDefault(name,name);}
    };

    private static byte[] remap(ClassReader input, Remapper names, int flags) {
        ClassWriter output=new ClassWriter(0);
        ClassRemapper mapped=new ClassRemapper(output,names);
        // LambdaMetafactory uses the invokedynamic name as the SAM method. The
        // descriptor of that method is bootstrap argument zero, not the factory type.
        input.accept(new ClassVisitor(Opcodes.ASM9, mapped) {
            @Override public MethodVisitor visitMethod(int access,String name,String desc,String sig,String[] exceptions) {
                MethodVisitor mv=super.visitMethod(access,name,desc,sig,exceptions);
                return new MethodVisitor(Opcodes.ASM9,mv) {
                    @Override public void visitInvokeDynamicInsn(String call,String factory,Handle linker,Object... args) {
                        if ("java/lang/invoke/LambdaMetafactory".equals(linker.getOwner())
                                && args.length>0 && args[0] instanceof Type) {
                            String owner=Type.getReturnType(factory).getInternalName();
                            call=names.mapMethodName(owner,call,((Type)args[0]).getDescriptor());
                        }
                        super.visitInvokeDynamicInsn(call,factory,linker,args);
                    }
                };
            }
        }, flags);
        return output.toByteArray();
    }
    private static void put(ZipOutputStream out,String name,byte[] data) throws IOException {
        ZipEntry entry=new ZipEntry(name+".class");
        entry.setTime(315532800000L);
        out.putNextEntry(entry);
        out.write(data);
        out.closeEntry();
    }

    // Build headers only. These methods are added by the Forge patches to vanilla.
    private void api(Path client,Path forge,Path output,Path index) throws IOException {
        Files.createDirectories(output.getParent());
        try (ZipOutputStream out=new ZipOutputStream(Files.newOutputStream(output));
             ZipOutputStream idx=new ZipOutputStream(Files.newOutputStream(index))) {
            for (Path path:Arrays.asList(client,forge)) {
                try (ZipFile zip=new ZipFile(path.toFile())) {
                    for (ZipEntry e:Collections.list(zip.entries())) {
                        if (!e.getName().endsWith(".class")) continue;
                        ClassReader r;
                        try (InputStream stream=zip.getInputStream(e)) {r=new ClassReader(stream);}
                        String type=toSrg.map(r.getClassName());
                        ClassWriter headers=new ClassWriter(0);
                        r.accept(new ClassRemapper(headers,toSrg),HEADERS);
                        if (type.equals("net/minecraft/inventory/Slot"))
                            headers.visitMethod(1,"getSlotIndex","()I",null,null).visitEnd();
                        if (type.equals("net/minecraft/client/gui/inventory/GuiContainer")) {
                            for (String n:new String[]{"getGuiLeft","getGuiTop"})
                                headers.visitMethod(1,n,"()I",null,null).visitEnd();
                            headers.visitMethod(1,"getSlotUnderMouse","()Lnet/minecraft/inventory/Slot;",null,null).visitEnd();
                        }
                        byte[] bytes=headers.toByteArray();
                        put(idx,type,bytes);
                        put(out,type,remap(new ClassReader(bytes),toMcp,HEADERS));
                    }
                }
            }
        }
    }

    private void hierarchy(ClassReader r) {
        List<String> types=new ArrayList<>();
        if (r.getSuperName()!=null) types.add(r.getSuperName());
        Collections.addAll(types,r.getInterfaces());
        parents.put(r.getClassName(),types);
    }

    private void register(ClassReader r) {
        hierarchy(r);
        String owner=r.getClassName();
        r.accept(new ClassVisitor(Opcodes.ASM9) {
            private void add(String name,String desc) {
                String key=owner+"/"+stable.getOrDefault(name,name)+desc;
                String old=reverse.put(key,name);
                if (old!=null && !old.equals(name)) throw new IllegalStateException("Ambiguous mapping "+key);
            }
            @Override public FieldVisitor visitField(int access,String name,String desc,String sig,Object value) {
                add(name,":"+desc); return null;
            }
            @Override public MethodVisitor visitMethod(int access,String name,String desc,String sig,String[] exceptions) {
                add(name,desc); return null;
            }
        },HEADERS);
    }

    // Resolve inherited fields, overrides and overloads using owner and full JVM descriptor.
    // Literal reflection names and ASM strings are deliberately left alone.
    private String lookup(String owner,String name,String signature) {
        String exact=reverse.get(owner+"/"+name+signature);
        if (exact!=null) return exact;
        for (String type:parents.getOrDefault(owner,Collections.emptyList())) {
            String inherited=lookup(type,name,signature);
            if (!name.equals(inherited)) return inherited;
        }
        return name;
    }

    private final Remapper runtime = new Remapper() {
        @Override public String mapFieldName(String owner,String name,String desc) {
            return lookup(owner,name,":"+desc);
        }
        @Override public String mapMethodName(String owner,String name,String desc) {
            return lookup(owner,name,desc);
        }
    };

    private void reobf(Path index,Path input,Path out) throws IOException {
        try (ZipFile zip=new ZipFile(index.toFile())) {
            for (ZipEntry entry:Collections.list(zip.entries()))
                try (InputStream stream=zip.getInputStream(entry)) {register(new ClassReader(stream));}
        }
        List<Path> paths=new ArrayList<>();
        try (java.util.stream.Stream<Path> files=Files.walk(input)) {
            files.filter(p->p.toString().endsWith(".class")).sorted().forEach(paths::add);
        }
        for (Path p:paths) {
            ClassReader reader=new ClassReader(Files.readAllBytes(p));
            hierarchy(reader);
            // A locally declared field hides the Minecraft field. Unlike methods, fields never override.
            reader.accept(new ClassVisitor(Opcodes.ASM9) {
                @Override public FieldVisitor visitField(int access,String name,String desc,String sig,Object value) {
                    reverse.put(reader.getClassName()+"/"+name+":"+desc,name);
                    return null;
                }
            },HEADERS);
        }
        for (Path p:paths) {
            Path file=out.resolve(input.relativize(p));
            Files.createDirectories(file.getParent());
            Files.write(file,remap(new ClassReader(Files.readAllBytes(p)),runtime,0));
        }
        System.out.println("Remapped "+paths.size()+" production classes to SRG");
    }

    public static void main(String[] args)throws IOException {
        LegacyMappings tool=new LegacyMappings();
        Path forge=Paths.get(args[1]);
        tool.load(forge,Paths.get(args[2]));
        Path a=Paths.get(args[3]), b=Paths.get(args[4]), c=Paths.get(args[5]);
        if ("api".equals(args[0])) tool.api(a,forge,b,c);
        else if ("reobf".equals(args[0])) tool.reobf(a,b,c);
        else throw new IllegalArgumentException(args[0]);
    }
}
