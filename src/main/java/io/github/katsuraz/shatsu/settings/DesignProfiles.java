package io.github.katsuraz.shatsu.settings;
import com.google.gson.*;
import io.github.katsuraz.shatsu.lyrics.LyricDisplay;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
/** Small portable settings-only profiles; never contain account data or library content. */
public final class DesignProfiles {
    private static final Gson GSON=new GsonBuilder().setPrettyPrinting().create();
    private final Path root;public DesignProfiles(Path root){this.root=root;}
    private record Profile(int version,LyricDisplay.Preferences settings){}
    private Path file(int slot){if(slot<0||slot>2)throw new IllegalArgumentException("slot");return root.resolve("profile-"+(slot+1)+".json");}
    public boolean exists(int slot){return Files.isRegularFile(file(slot));}
    public boolean save(int slot,LyricDisplay.Preferences settings){Path tmp=null;try{Files.createDirectories(root);tmp=Files.createTempFile(root,"profile-",".tmp");Files.writeString(tmp,GSON.toJson(new Profile(1,settings)),StandardCharsets.UTF_8);try{Files.move(tmp,file(slot),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}catch(AtomicMoveNotSupportedException e){Files.move(tmp,file(slot),StandardCopyOption.REPLACE_EXISTING);}return true;}catch(Exception e){return false;}finally{if(tmp!=null)try{Files.deleteIfExists(tmp);}catch(Exception ignored){}}}
    public boolean exportCurrent(LyricDisplay.Preferences settings){return writeExchange(settings);}
    private boolean writeExchange(LyricDisplay.Preferences settings){Path tmp=null;try{Files.createDirectories(root);tmp=Files.createTempFile(root,"export-",".tmp");Files.writeString(tmp,GSON.toJson(new Profile(1,settings)),StandardCharsets.UTF_8);try{Files.move(tmp,root.resolve("export.json"),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}catch(AtomicMoveNotSupportedException e){Files.move(tmp,root.resolve("export.json"),StandardCopyOption.REPLACE_EXISTING);}return true;}catch(Exception e){return false;}finally{if(tmp!=null)try{Files.deleteIfExists(tmp);}catch(Exception ignored){}}}
    public LyricDisplay.Preferences importCurrent(){return read(root.resolve("import.json"));}
    public LyricDisplay.Preferences load(int slot){return read(file(slot));}
    private LyricDisplay.Preferences read(Path path){if(!Files.isRegularFile(path,LinkOption.NOFOLLOW_LINKS))return null;try(var in=Files.newInputStream(path,LinkOption.NOFOLLOW_LINKS)){byte[] b=in.readNBytes(32769);if(b.length>32768)return null;var p=GSON.fromJson(new String(b,StandardCharsets.UTF_8),Profile.class);return p!=null&&p.version()==1&&p.settings()!=null&&p.settings().mode()!=null?p.settings():null;}catch(Exception e){return null;}}
}
