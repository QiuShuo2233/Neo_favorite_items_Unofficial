package mycraft.yuyears.neofavoriteitems.legacy;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.apache.logging.log4j.LogManager;

/** One bounded, synchronized history shared by the integrated client and server. */
public final class Audit {
    static final int LIMIT=32;
    private static final Deque<Event> events=new ArrayDeque<>();
    private static final String HEADER="NFI diagnostic archive v1";
    private static long serial;
    private static final class Event {
        final String what,time;
        final boolean warn;
        long last;
        boolean traced;
        int count=1;
        Event(String message,boolean warning,long now){
            what=message;warn=warning;last=now;
            time=new java.text.SimpleDateFormat("HH:mm:ss").format(new Date(now));
        }
        public String toString(){return time+"  "+what+(count==1?"":" ×"+count);}
    }
    public static synchronized void log(String what,boolean warn){log(what,warn,null);}
    public static synchronized void log(String what,boolean warn,Throwable cause){
        long now=System.currentTimeMillis();
        for(Event e:events)if(e.what.equals(what)&&e.warn==warn&&now-e.last<2000){
            // A previous silent occurrence must not swallow the first logged denial.
            if(!warn && Policy.client.trace && !e.traced)LogManager.getLogger("NFI").info(what);
            e.traced=Policy.client.trace;
            e.count++;e.last=now;events.remove(e);events.addFirst(e);return;
        }
        Event event=new Event(what,warn,now);
        event.traced=Policy.client.trace;
        events.addFirst(event);
        if(events.size()>LIMIT)events.removeLast();
        if(warn){
            LogManager.getLogger("NFI").warn(what,cause);
            if(Vault.root!=null&&Policy.client.autoReport())write("自动",cause);
        }else if(Policy.client.trace)LogManager.getLogger("NFI").info(what);
    }
    public static synchronized List<String> recent(){
        List<String> out=new ArrayList<>();for(Event e:events)out.add(e.toString());return out;
    }
    private static List<Path> archives(Path dir)throws IOException{
        List<Path> files=new ArrayList<>();
        if(!Files.isDirectory(dir,LinkOption.NOFOLLOW_LINKS))return files;
        try(DirectoryStream<Path> stream=Files.newDirectoryStream(dir,"nfi-*.txt")){
            for(Path p:stream){
                if(!p.getFileName().toString().matches("nfi-[0-9]{16}\\.txt")||!Files.isRegularFile(p,LinkOption.NOFOLLOW_LINKS))continue;
                try(BufferedReader r=Files.newBufferedReader(p,StandardCharsets.UTF_8)){
                    if(HEADER.equals(r.readLine()))files.add(p);
                }catch(IOException ignored){}
            }
        }
        Collections.sort(files);return files;
    }
    public static synchronized int count(){
        try{return archives(Vault.root.resolve("diagnostics")).size();}
        catch(IOException ex){return -1;}
    }
    public static synchronized boolean export(){return write("手动",null);}
    private static boolean write(String mode,Throwable cause){
        Path tmp=null;
        try{
            Path dir=Vault.root.resolve("diagnostics");
            Files.createDirectories(dir);
            if(!Files.isDirectory(dir,LinkOption.NOFOLLOW_LINKS))throw new IOException("Not a local diagnostics folder");
            List<Path> files=archives(dir);
            if(!files.isEmpty())serial=Math.max(serial,Long.parseLong(files.get(files.size()-1).getFileName().toString().substring(4,20)));
            serial=Math.max(serial+1,System.currentTimeMillis()*1000);
            Path dst=dir.resolve(String.format(Locale.ROOT,"nfi-%016d.txt",serial));
            StringWriter buf=new StringWriter();
            PrintWriter out=new PrintWriter(buf);
            out.println(HEADER);out.println(mode+" "+new Date());
            out.println("NFI "+Entry.VERSION+" | Minecraft 1.12.2 | Java "+System.getProperty("java.version"));
            out.println("Forge "+net.minecraftforge.common.ForgeVersion.getVersion()+" | tier="+Policy.client.tier);
            for(String line:recent())out.println(line);
            if(cause!=null)cause.printStackTrace(out);
            out.flush();
            tmp=Files.createTempFile(dir,".report-",".tmp");
            Files.write(tmp,buf.toString().getBytes(StandardCharsets.UTF_8));
            Files.move(tmp,dst);tmp=null;
            while(files.size()>=LIMIT)Files.deleteIfExists(files.remove(0));
            return true;
        }catch(IOException|RuntimeException ex){LogManager.getLogger("NFI").warn("Cannot save diagnostics",ex);return false;}
        finally{if(tmp!=null)try{Files.deleteIfExists(tmp);}catch(IOException ignored){}}
    }
}
