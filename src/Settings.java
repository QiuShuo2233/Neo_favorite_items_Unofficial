package mycraft.yuyears.neofavoriteitems.legacy;
import java.io.*;
import java.util.Properties;
final class Settings {
    final File file;
    boolean guard=true,drop=true,hud=true,empty=true,sound=true,sync=false;
    int style;
    Settings(File f){
        file=f;
        if(!file.isFile()){save();return;}
        Properties p=new Properties();
        try(InputStream in=new FileInputStream(f)){
            p.load(in);
            guard=Boolean.parseBoolean(p.getProperty("guard","true"));
            drop=Boolean.parseBoolean(p.getProperty("drop","true"));
            hud=Boolean.parseBoolean(p.getProperty("hud","true"));
            empty=Boolean.parseBoolean(p.getProperty("empty","true"));
            sound=Boolean.parseBoolean(p.getProperty("sound","true"));
            sync=Boolean.parseBoolean(p.getProperty("syncBogoSingleplayer","false"));
            style=Math.max(0,Math.min(4,Integer.parseInt(p.getProperty("style","0"))));
        }catch(Exception e){Nfi.LOG.warn("Unable to load NFI settings",e);}
    }
    void save(){
        file.getParentFile().mkdirs();
        Properties p=new Properties();
        p.put("guard",""+guard);p.put("drop",""+drop);p.put("hud",""+hud);
        p.put("empty",""+empty);p.put("sound",""+sound);p.put("style",""+style);p.put("syncBogoSingleplayer",""+sync);
        try(OutputStream out=new FileOutputStream(file)){p.store(out,"Neo Favorite Items / Forge 1.12.2");}
        catch(IOException e){Nfi.LOG.warn("Could not save NFI settings",e);}
    }
}
