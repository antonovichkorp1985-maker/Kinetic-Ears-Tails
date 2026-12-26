package com.yellowfire.faradayears.client;

import net.minecraft.client.Minecraft;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.*;
import java.util.Properties;

/** Local graphics settings; never transmitted to the server or other players. */
public final class FurClientOptions {
    private static boolean loaded, dirty;
    private static boolean enabled=true, depthWrite=true, lateRendering=true, realisticStyle=false;
    private static int density=100;
    private FurClientOptions() {}
    private static Path path() { return Minecraft.getInstance().gameDirectory.toPath().resolve("config").resolve("kinetic-fur-client.properties"); }
    private static void load() {
        if(loaded) return;
        loaded=true;
        Path file=path();
        if(!Files.isRegularFile(file)) return;
        try(InputStream in=Files.newInputStream(file)) {
            Properties p=new Properties();p.load(in);
            enabled=Boolean.parseBoolean(p.getProperty("enabled","true"));
            depthWrite=Boolean.parseBoolean(p.getProperty("depthWrite","true"));
            lateRendering=Boolean.parseBoolean(p.getProperty("lateRendering","true"));
            realisticStyle="realistic".equalsIgnoreCase(p.getProperty("style","fluffy").trim());
            try { density=Math.max(0,Math.min(100,Integer.parseInt(p.getProperty("density","100")))); }
            catch(NumberFormatException ignored) { density=100; }
        } catch(Exception e) { System.err.println("[Kinetic] Cannot read client fur options: "+e.getMessage()); }
    }
    public static boolean enabled() {load();return enabled;}
    public static boolean lateRendering() {load();return lateRendering;}
    public static void setLateRendering(boolean v) {load();if(lateRendering!=v){lateRendering=v;dirty=true;}}
    public static boolean realisticStyle() {load();return realisticStyle;}
    public static void setRealisticStyle(boolean v) {load();if(realisticStyle!=v){realisticStyle=v;dirty=true;}}
    public static int density() {load();return density;}
    public static boolean depthWrite() {load();return depthWrite;}
    public static boolean drawFur() {load();return enabled && density>0;}
    public static void setEnabled(boolean v) {load();if(enabled!=v){enabled=v;dirty=true;}}
    public static void setDensity(int v) {load();v=Math.max(0,Math.min(100,v));if(density!=v){density=v;dirty=true;}}
    public static void setDepthWrite(boolean v) {load();if(depthWrite!=v){depthWrite=v;dirty=true;}}
    public static void save() {
        load();if(!dirty)return;
        try {
            Path f=path();Files.createDirectories(f.getParent());Path tmp=f.resolveSibling(f.getFileName()+".tmp");
            Properties p=new Properties();p.setProperty("enabled",Boolean.toString(enabled));p.setProperty("density",Integer.toString(density));p.setProperty("depthWrite",Boolean.toString(depthWrite));p.setProperty("lateRendering",Boolean.toString(lateRendering));p.setProperty("style",realisticStyle?"realistic":"fluffy");
            try(OutputStream out=Files.newOutputStream(tmp)){p.store(out,"Kinetic Ears & Tails local fur graphics settings");}
            try {Files.move(tmp,f,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}
            catch(AtomicMoveNotSupportedException e) {Files.move(tmp,f,StandardCopyOption.REPLACE_EXISTING);}
            dirty=false;
        } catch(Exception e) {System.err.println("[Kinetic] Cannot save client fur options: "+e.getMessage());}
    }
}
