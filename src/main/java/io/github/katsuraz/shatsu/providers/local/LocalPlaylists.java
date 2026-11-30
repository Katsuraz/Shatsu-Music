package io.github.katsuraz.shatsu.providers.local;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
/** Offline playlist membership; only opaque song IDs are persisted, never filesystem paths. */
public final class LocalPlaylists {
    public record Playlist(String name,List<String> ids){public Playlist{ids=List.copyOf(ids);}}
    private static final int MAX=30,TRACKS=200,BYTES=256*1024;
    private LocalPlaylists(){}
    public static synchronized List<Playlist> read(Path path)throws IOException{
        if(!Files.exists(path))return List.of();
        if(!Files.isRegularFile(path,LinkOption.NOFOLLOW_LINKS))throw new IOException("Invalid playlist file");
        byte[] raw;try(var in=Files.newInputStream(path)){raw=in.readNBytes(BYTES+1);}
        if(raw.length>BYTES)throw new IOException("Playlist file too large");
        var lines=new String(raw,StandardCharsets.UTF_8).lines().toList();
        if(lines.isEmpty()||!lines.getFirst().equals("SHATSU_LOCAL_1")||lines.size()>MAX+1)throw new IOException("Invalid playlist version");
        var out=new ArrayList<Playlist>();var names=new HashSet<String>();
        for(int i=1;i<lines.size();i++){
            String[] row=lines.get(i).split("\t",-1);String name=row[0];
            if(!validName(name)||!names.add(name.toLowerCase(Locale.ROOT))||row.length>TRACKS+1)throw new IOException("Invalid playlist");
            var ids=new LinkedHashSet<String>();for(int j=1;j<row.length;j++)if(!validId(row[j])||!ids.add(row[j]))throw new IOException("Invalid song ID");
            out.add(new Playlist(name,List.copyOf(ids)));
        }return List.copyOf(out);
    }
    private static boolean validName(String name){return name!=null&&!name.isBlank()&&name.length()<=48&&!name.codePoints().anyMatch(Character::isISOControl);}
    private static boolean validId(String id){try{return UUID.fromString(id).toString().equals(id);}catch(RuntimeException e){return false;}}
    private static void write(Path path,List<Playlist> rows)throws IOException{
        StringBuilder text=new StringBuilder("SHATSU_LOCAL_1\n");
        for(var p:rows){text.append(p.name());for(String id:p.ids())text.append('\t').append(id);text.append('\n');}
        Path parent=path.toAbsolutePath().getParent();Files.createDirectories(parent);Path tmp=Files.createTempFile(parent,"local-playlists-",".tmp");
        try{Files.writeString(tmp,text,StandardCharsets.UTF_8);try{Files.move(tmp,path,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}catch(AtomicMoveNotSupportedException e){Files.move(tmp,path,StandardCopyOption.REPLACE_EXISTING);}}finally{Files.deleteIfExists(tmp);}
    }
    public static synchronized List<Playlist> create(Path path,String name)throws IOException{
        var rows=new ArrayList<>(read(path));if(rows.size()>=MAX||!validName(name)||rows.stream().anyMatch(p->p.name().equalsIgnoreCase(name)))throw new IOException("Name unavailable or playlist limit");
        rows.add(new Playlist(name,List.of()));write(path,rows);return List.copyOf(rows);
    }
    public static synchronized List<Playlist> toggle(Path path,String name,String id)throws IOException{
        if(!validId(id))throw new IOException("Invalid song ID");var rows=new ArrayList<>(read(path));
        for(int i=0;i<rows.size();i++){var p=rows.get(i);if(!p.name().equals(name))continue;var ids=new ArrayList<>(p.ids());if(!ids.remove(id)){if(ids.size()>=TRACKS)throw new IOException("Playlist full");ids.add(id);}rows.set(i,new Playlist(name,ids));write(path,rows);return List.copyOf(rows);}
        throw new IOException("Missing playlist");
    }
    public static synchronized List<Playlist> delete(Path path,String name)throws IOException{
        var rows=new ArrayList<>(read(path));if(!rows.removeIf(p->p.name().equals(name)))throw new IOException("Missing playlist");write(path,rows);return List.copyOf(rows);
    }
    public static synchronized List<Playlist> rename(Path path,String old,String name)throws IOException{
        var rows=new ArrayList<>(read(path));
        if(!validName(name)||rows.stream().anyMatch(p->!p.name().equals(old)&&p.name().equalsIgnoreCase(name)))throw new IOException("Name unavailable");
        for(int i=0;i<rows.size();i++){var p=rows.get(i);if(p.name().equals(old)){rows.set(i,new Playlist(name,p.ids()));write(path,rows);return List.copyOf(rows);}}
        throw new IOException("Missing playlist");
    }
    /** Move relative to another visible song, rejecting stale membership/order. */
    public static synchronized List<Playlist> move(Path path,String name,List<String> expected,String id,String target)throws IOException{
        var rows=new ArrayList<>(read(path));
        for(int i=0;i<rows.size();i++){var p=rows.get(i);if(!p.name().equals(name))continue;
            if(!p.ids().equals(expected))throw new IOException("Playlist changed");
            var ids=new ArrayList<>(p.ids());int from=ids.indexOf(id),to=ids.indexOf(target);
            if(from<0||to<0||from==to)throw new IOException("Invalid move");
            ids.remove(from);ids.add(to,id);rows.set(i,new Playlist(name,ids));write(path,rows);return List.copyOf(rows);
        }throw new IOException("Missing playlist");
    }
    public static List<LocalAudio.Song> resolve(Playlist playlist,List<LocalAudio.Song> songs){
        var byId=new HashMap<String,LocalAudio.Song>();for(var song:songs)byId.put(song.id(),song);var out=new ArrayList<LocalAudio.Song>();for(String id:playlist.ids()){var song=byId.get(id);if(song!=null)out.add(song);}return List.copyOf(out);
    }
}
