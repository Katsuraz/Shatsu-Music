package io.github.katsuraz.shatsu.providers.local;
import javax.sound.sampled.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.nio.charset.StandardCharsets;
/** Local files only; no network, external processes or recursive scans. */
public final class LocalAudio {
    public static final int MAX_PCM=64*1024*1024;
    private static final Set<String> EXT=Set.of("wav","aiff","aif","mp3","flac","ogg");
    public record Song(Path file,String title,String id){}
    public record Decoded(AudioFormat format,byte[] pcm){}
    private LocalAudio(){}
    public static String extension(Path p){String n=p.getFileName().toString();int i=n.lastIndexOf('.');return i<0?"":n.substring(i+1).toLowerCase(Locale.ROOT);}
    public static List<Song> scan(Path folder)throws IOException{
        Files.createDirectories(folder);if(Files.isSymbolicLink(folder))throw new IOException("Music folder cannot be a symlink");
        var out=new ArrayList<Song>();try(var files=Files.newDirectoryStream(folder)){int visited=0;for(Path p:files){if(++visited>2000||out.size()>=500)break;if(!Files.isRegularFile(p,LinkOption.NOFOLLOW_LINKS)||!EXT.contains(extension(p)))continue;
            String name=p.getFileName().toString(),title=name.substring(0,name.lastIndexOf('.'));if(!title.isBlank())out.add(new Song(p,title.substring(0,Math.min(300,title.length())),UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8)).toString()));
        }}out.sort(Comparator.comparing(Song::title,String.CASE_INSENSITIVE_ORDER));return List.copyOf(out);
    }
    /** Same basename LRC, matched using the opaque filename-derived id, never a network lookup. */
    public static Path lyricFile(Path folder,String id)throws IOException{
        if(id==null||!id.matches("[0-9a-f-]{36}"))return null;
        for(Song song:scan(folder))if(song.id().equals(id)){String name=song.file().getFileName().toString();Path lrc=folder.resolve(name.substring(0,name.lastIndexOf('.'))+".lrc");return Files.isRegularFile(lrc,LinkOption.NOFOLLOW_LINKS)?lrc:null;}
        return null;
    }
    public static Decoded decode(Song song)throws IOException,UnsupportedAudioFileException{
        Thread thread=Thread.currentThread();ClassLoader previous=thread.getContextClassLoader();
        try{thread.setContextClassLoader(LocalAudio.class.getClassLoader());return decodeFile(song);}
        finally{thread.setContextClassLoader(previous);}
    }
    private static Decoded decodeFile(Song song)throws IOException,UnsupportedAudioFileException{
        Path p=song.file();if(!Files.isRegularFile(p,LinkOption.NOFOLLOW_LINKS)||Files.size(p)>128L*1024*1024)throw new IOException("File missing or too large");
        if(extension(p).equals("ogg"))return VorbisDecoder.decode(p);
        try(var raw=AudioSystem.getAudioInputStream(p.toFile())){
            var f=raw.getFormat();float rate=f.getSampleRate();int channels=f.getChannels();if(!Float.isFinite(rate)||rate<8000||rate>96000||channels<1||channels>2)throw new IOException("Unsupported audio format");
            var pcm=new AudioFormat(AudioFormat.Encoding.PCM_SIGNED,rate,16,channels,channels*2,rate,false);
            try(var decoded=AudioSystem.getAudioInputStream(pcm,raw);var out=new ByteArrayOutputStream()){
                byte[] buffer=new byte[8192];int n;while((n=decoded.read(buffer))!=-1){if(Thread.currentThread().isInterrupted())throw new IOException("Cancelled");if(out.size()+n>MAX_PCM)throw new IOException("Decoded song exceeds 64 MiB");out.write(buffer,0,n);}
                if(out.size()==0||out.size()%pcm.getFrameSize()!=0)throw new IOException("Empty or incomplete audio frames");return new Decoded(pcm,out.toByteArray());
            }
        }
    }
}
