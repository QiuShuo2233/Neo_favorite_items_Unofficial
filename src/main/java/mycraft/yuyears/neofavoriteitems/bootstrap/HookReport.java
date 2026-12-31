package mycraft.yuyears.neofavoriteitems.bootstrap;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** No Minecraft references here. The transformer can run before Forge initialization. */
public final class HookReport {
    private static final Map<String,String> results = new ConcurrentHashMap<>();
    private static volatile Path file;
    private static final Map<String,String> structural=new LinkedHashMap<>();
    static synchronized void generic(String name,String status){
        if(structural.size()>=128||structural.containsKey(name))return;
        structural.put(name,status);
        System.out.println("[NFI] structural consumer "+name+" "+status);
    }
    private HookReport() {}

    static void record(HookAdapter hook, String status, int count, String detail) {
        String line = status + " " + count + "/" + hook.expected +
            (detail == null || detail.isEmpty() ? "" : " " + detail.replace('\n',' ').replace('\r',' '));
        results.put(hook.target, line);
        if (!status.equals("APPLIED"))
            System.err.println("[NFI] " + (hook.core ? "ERROR " : "WARN ") + hook.target + " " + line);
        if (file != null) save();
    }

    public static void start(Path logs) {
        ClassLoader loader = HookReport.class.getClassLoader();
        for (HookAdapter h : HookRegistry.all()) {
            // Do not initialize client or optional classes just to report their state.
            boolean present = h.core || loader.getResource(h.target.replace('.', '/') + ".class") != null;
            results.putIfAbsent(h.target, present ? "PENDING" : "ABSENT");
        }
        file = logs.resolve("nfi-hooks.log");
        save();
        System.out.println("[NFI] " + summary() + " | logs/nfi-hooks.log");
    }

    private static String state(HookAdapter h) { return results.getOrDefault(h.target,"PENDING"); }
    private static boolean failed(HookAdapter h) {
        String s = state(h);
        return !s.startsWith("APPLIED ") && !s.equals("PENDING") && !s.equals("ABSENT");
    }

    public static boolean degraded() {
        for (HookAdapter h : HookRegistry.all()) if (h.core && failed(h)) return true;
        return false;
    }

    public static String summary() {
        int applied=0, pending=0, absent=0, failed=0;
        for (HookAdapter h : HookRegistry.all()) {
            String state = state(h);
            if (state.startsWith("APPLIED ")) applied++;
            else if (state.equals("PENDING")) pending++;
            else if (state.equals("ABSENT")) absent++;
            else failed++;
        }
        return "NFI hooks | applied=" + applied + " pending=" + pending + " absent=" + absent +
            " failed=" + failed + " coreDegraded=" + degraded();
    }

    public static synchronized List<String> lines() {
        List<String> lines = new ArrayList<>();
        lines.add(summary());
        for (HookAdapter h : HookRegistry.all())
            lines.add((h.core ? "CORE " : "MOD ") + h.target + " " + state(h));
        for(Map.Entry<String,String> e:structural.entrySet())lines.add("STRUCTURAL "+e.getKey()+" "+e.getValue());
        return lines;
    }

    private static synchronized void save() {
        if (file == null) return;
        try {
            Files.createDirectories(file.getParent());
            Files.write(file, lines(), StandardCharsets.UTF_8);
        } catch (IOException | SecurityException ex) {
            System.err.println("[NFI] Cannot write hook report " + ex);
            file = null;
        }
    }
}
