package io.github.katsuraz.shatsu.artwork;

import java.io.*;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.nio.charset.StandardCharsets;

/** Only normalized, bounded public cover pixels, keyed by an opaque hash of the URL. Worker-thread IO. */
public final class CoverCache {
    private static final int MAGIC=0x53484332,COUNT=128, LENGTH=8+Artwork.SIZE*Artwork.SIZE*4;
    private static final long TTL=14L*24*60*60*1000;
    private final Path root;
    private long nextTrim;
    public CoverCache(Path root){this.root=root.toAbsolutePath();}
    private Path file(String raw){String url=Artwork.allowed(raw);if(url.isEmpty())return null;try{return root.resolve(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(url.getBytes(StandardCharsets.UTF_8)))+".cover");}catch(Exception e){return null;}}
    public synchronized Artwork.Image get(String url){
        Path p=file(url);if(p==null)return null;
        try{if(!Files.isRegularFile(p,LinkOption.NOFOLLOW_LINKS)||Files.size(p)!=LENGTH||System.currentTimeMillis()-Files.getLastModifiedTime(p,LinkOption.NOFOLLOW_LINKS).toMillis()>TTL)return null;
            try(var in=new DataInputStream(new BufferedInputStream(Files.newInputStream(p,LinkOption.NOFOLLOW_LINKS)))){if(in.readInt()!=MAGIC)return null;int accent=in.readInt();int[] pixels=new int[Artwork.SIZE*Artwork.SIZE];for(int i=0;i<pixels.length;i++)pixels[i]=in.readInt();return new Artwork.Image(pixels,accent);}
        }catch(Exception e){return null;}
    }
    public synchronized void put(String url,Artwork.Image image){
        Path p=file(url),tmp=null;if(p==null||image==null)return;
        try{Files.createDirectories(root);tmp=Files.createTempFile(root,"cover-", ".tmp");
            try(var out=new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(tmp)))){out.writeInt(MAGIC);out.writeInt(image.accent());for(int value:image.pixels())out.writeInt(value);}
            try{Files.move(tmp,p,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}catch(AtomicMoveNotSupportedException e){Files.move(tmp,p,StandardCopyOption.REPLACE_EXISTING);}
            trim();
        }catch(Exception ignored){}finally{if(tmp!=null)try{Files.deleteIfExists(tmp);}catch(IOException ignored){}}
    }
    private void trim()throws IOException{long now=System.currentTimeMillis();if(now<nextTrim)return;nextTrim=now+2000;
        var entries=new ArrayList<Path>();try(var list=Files.newDirectoryStream(root,"*.cover")){for(Path p:list)if(p.getFileName().toString().matches("[0-9a-f]{64}[.]cover")&&Files.isRegularFile(p,LinkOption.NOFOLLOW_LINKS)){if(Files.size(p)!=LENGTH||now-Files.getLastModifiedTime(p,LinkOption.NOFOLLOW_LINKS).toMillis()>TTL)Files.deleteIfExists(p);else entries.add(p);}}
        entries.sort(Comparator.comparingLong(p->{try{return Files.getLastModifiedTime(p,LinkOption.NOFOLLOW_LINKS).toMillis();}catch(IOException e){return 0L;}}));for(int i=0;i<entries.size()-COUNT;i++)Files.deleteIfExists(entries.get(i));
    }
}
