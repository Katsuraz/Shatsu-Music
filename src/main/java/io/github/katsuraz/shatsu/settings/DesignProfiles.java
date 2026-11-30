package io.github.katsuraz.shatsu.settings;
import com.google.gson.*;
import io.github.katsuraz.shatsu.lyrics.LyricDisplay;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
/** Bounded portable settings-only profiles, with backward-compatible unnamed slots. */
public final class DesignProfiles {
    public static final int SLOTS=12;
    private static final Gson GSON=new GsonBuilder().setPrettyPrinting().create();
    private final Path root;public DesignProfiles(Path root){this.root=root;}
    private record Profile(int version,String name,LyricDisplay.Preferences settings){}
    public record Slot(int index,String name,boolean occupied,boolean invalid){}
    private Path file(int slot){if(slot<0||slot>=SLOTS)throw new IllegalArgumentException("slot");return root.resolve("profile-"+(slot+1)+".json");}
    private static String cleanName(String name){if(name==null)return "";String s=name.strip();return s.length()>48||s.codePoints().anyMatch(Character::isISOControl)?"":s;}
    public boolean exists(int slot){return Files.isRegularFile(file(slot),LinkOption.NOFOLLOW_LINKS);}
    public synchronized List<Slot> slots(){var out=new ArrayList<Slot>();for(int i=0;i<SLOTS;i++){Path f=file(i);var p=read(f);boolean present=Files.exists(f,LinkOption.NOFOLLOW_LINKS);out.add(new Slot(i,p==null?"Profile "+(i+1):cleanName(p.name()).isEmpty()?"Profile "+(i+1):p.name(),p!=null,present&&p==null));}return List.copyOf(out);}
    public synchronized boolean save(int slot,LyricDisplay.Preferences settings){return saveNamed(slot,"Profile "+(slot+1),settings,true);}
    public synchronized boolean saveNamed(int slot,String name,LyricDisplay.Preferences settings,boolean replace){
        Path f=file(slot);String n=cleanName(name);if(n.isEmpty()||settings==null)return false;
        if(Files.exists(f,LinkOption.NOFOLLOW_LINKS)&&(!replace||read(f)==null))return false;
        return write(f,new Profile(2,n,settings));
    }
    public synchronized boolean rename(int slot,String name){var p=read(file(slot));return p!=null&&saveNamed(slot,name,p.settings(),true);}
    public synchronized boolean delete(int slot){Path f=file(slot);if(read(f)==null)return false;try{return Files.deleteIfExists(f);}catch(Exception e){return false;}}
    public synchronized boolean exportSlot(int slot){var p=read(file(slot));return p!=null&&write(root.resolve("export.json"),p);}
    public synchronized boolean importSlot(int slot){var p=read(root.resolve("import.json"));if(p==null)return false;String name=cleanName(p.name());return saveNamed(slot,name.isEmpty()?"Imported profile":name,p.settings(),false);}
    public boolean exportCurrent(LyricDisplay.Preferences settings){return write(root.resolve("export.json"),new Profile(1,null,settings));}
    public LyricDisplay.Preferences importCurrent(){var p=read(root.resolve("import.json"));return p==null?null:p.settings();}
    public LyricDisplay.Preferences load(int slot){var p=read(file(slot));return p==null?null:p.settings();}
    private boolean write(Path target,Profile profile){Path tmp=null;try{Files.createDirectories(root);byte[] data=GSON.toJson(profile).getBytes(StandardCharsets.UTF_8);if(data.length>32768)return false;tmp=Files.createTempFile(root,"profile-",".tmp");Files.write(tmp,data);try{Files.move(tmp,target,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}catch(AtomicMoveNotSupportedException e){Files.move(tmp,target,StandardCopyOption.REPLACE_EXISTING);}return true;}catch(Exception e){return false;}finally{if(tmp!=null)try{Files.deleteIfExists(tmp);}catch(Exception ignored){}}}
    private Profile read(Path path){if(!Files.isRegularFile(path,LinkOption.NOFOLLOW_LINKS))return null;try(var in=Files.newInputStream(path,LinkOption.NOFOLLOW_LINKS)){byte[] b=in.readNBytes(32769);if(b.length>32768)return null;var p=GSON.fromJson(new String(b,StandardCharsets.UTF_8),Profile.class);return p!=null&&(p.version()==1||p.version()==2)&&p.settings()!=null&&p.settings().mode()!=null&&(p.version()==1||!cleanName(p.name()).isEmpty())?p:null;}catch(Exception e){return null;}}
}
