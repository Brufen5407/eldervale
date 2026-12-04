package net.mcreator.eldervale.client.ui.settings;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.minecraft.client.Minecraft;

/** Local cosmetic preferences; never changes the server's RPG data. */
public final class RpgPreferences {
    private static final Properties VALUES=new Properties();
    private static boolean loaded;
    private RpgPreferences(){}
    private static Path file(){return Minecraft.getInstance().gameDirectory.toPath().resolve("config").resolve("eldervale-ui.properties");}
    private static void load(){
        if(loaded)return;
        loaded=true;
        Path f=file();
        if(Files.isRegularFile(f))try(InputStream in=Files.newInputStream(f)){VALUES.load(in);}catch(IOException|IllegalArgumentException ignored){}
    }
    public static boolean flag(String key,boolean fallback){load();return Boolean.parseBoolean(VALUES.getProperty(key,Boolean.toString(fallback)));}
    public static float number(String key,float fallback,float min,float max){
        load();float v=fallback;try{v=Float.parseFloat(VALUES.getProperty(key,Float.toString(fallback)));}catch(NumberFormatException ignored){}
        return Float.isFinite(v)?Math.max(min,Math.min(max,v)):fallback;
    }
    public static void put(String key,boolean value){load();VALUES.setProperty(key,Boolean.toString(value));save();}
    public static void put(String key,float value){load();VALUES.setProperty(key,Float.toString(value));save();}
    public static void reset(String key){load();VALUES.remove(key);save();}
    public static void save(){try{Path p=file();Files.createDirectories(p.getParent());try(OutputStream out=Files.newOutputStream(p)){VALUES.store(out,"Eldervale client preferences");}}catch(IOException e){System.err.println("Eldervale: cannot save client preferences: "+e.getMessage());}}
    public static float opacity(){return number("opacity",0.86F,0.60F,1F);}
    public static float hudScale(){return number("hudScale",1F,0.8F,1.3F);}
    public static boolean animations(){return flag("animations",true);}
    public static boolean contrast(){return flag("contrast",false);}
    public static boolean partyHud(){return flag("partyHud",true);}
    public static boolean combatText(){return flag("combatText",true);}
    public static boolean notifications(){return flag("notifications",true);}
    public static float flash(){return flag("reduceFlash",false)?0.25F:1F;}
    public static float shake(){return flag("reduceShake",false)?0.15F:1F;}
    public static float skillVolume(){return number("skillVolume",1F,0F,1F);}
    public static float uiVolume(){return number("uiVolume",1F,0F,1F);}
}
