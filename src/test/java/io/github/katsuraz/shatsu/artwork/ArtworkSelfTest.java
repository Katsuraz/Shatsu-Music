package io.github.katsuraz.shatsu.artwork;

import java.awt.image.BufferedImage;
import java.io.*;
import javax.imageio.ImageIO;

public final class ArtworkSelfTest {
    static int n;
    static void check(boolean b){if(!b)throw new AssertionError("artwork check "+(n+1));n++;}
    public static void main(String[] args)throws Exception{
        check(!Artwork.allowed("https://i.ytimg.com/a.jpg").isEmpty());
        check(!Artwork.allowed("https://lh3.googleusercontent.com/a").isEmpty());
        check(Artwork.allowed("https://i.ytimg.com.evil.test/a").isEmpty());
        check(Artwork.allowed("https://i.ytimg.com@evil.test/a").isEmpty());
        check(Artwork.allowed("https://i.ytimg.com:444/a").isEmpty());
        check(Artwork.allowed("http://i.ytimg.com/a").isEmpty());
        check(Artwork.allowed("file:///etc/passwd").isEmpty());
        BufferedImage input=new BufferedImage(180,100,BufferedImage.TYPE_INT_RGB);
        for(int y=0;y<100;y++)for(int x=0;x<180;x++)input.setRGB(x,y,0xffd02040);
        ByteArrayOutputStream out=new ByteArrayOutputStream();ImageIO.write(input,"png",out);
        Artwork.Image result=Artwork.decode(out.toByteArray());
        check(result.pixels().length==96*96);check(result.pixels()[0]==0xffd02040);
        check((result.accent()>>>24)==255);check(result.accent()!=0xffb89be6);
        int[] copy=result.pixels();copy[0]=0;check(result.pixels()[0]==0xffd02040);
        try{Artwork.decode(new byte[Artwork.MAX_BYTES+1]);throw new AssertionError();}catch(IOException ok){n++;}
        try{Artwork.decode(new byte[]{1,2,3});throw new AssertionError();}catch(IOException ok){n++;}
        check(Artwork.blur(result).pixels()[0]==0xffd02040);int[] stripes=new int[Artwork.SIZE*Artwork.SIZE];for(int y=0;y<Artwork.SIZE;y++)for(int x=0;x<Artwork.SIZE;x++)stripes[y*Artwork.SIZE+x]=x<48?0xff000000:0xffffffff;var blurred=Artwork.blur(new Artwork.Image(stripes,0xff888888));int middle=blurred.pixels()[48]&255;check(middle>0&&middle<255);check(stripes[48]==0xffffffff);
        check(Artwork.mix(0xff000000,0xffffffff,0.5f)==0xff808080);
        check(Artwork.accent(new int[]{0,0xff000000,0xffffffff})==0xffb89be6);
        var root=java.nio.file.Files.createTempDirectory("shatsu-cover-test");try{var cache=new CoverCache(root);String url="https://i.ytimg.com/vi/aaaaaaaaaaa/hqdefault.jpg";check(cache.get(url)==null);cache.put(url,result);var stored=new CoverCache(root).get(url);check(stored!=null&&stored.pixels()[0]==result.pixels()[0]&&stored.accent()==result.accent());check(cache.get("https://evil.test/a")==null);try(var entries=java.nio.file.Files.list(root)){for(var p:entries.toList())java.nio.file.Files.deleteIfExists(p);}}finally{java.nio.file.Files.deleteIfExists(root);}
        System.out.println("Shatsu artwork self-test: "+n+" assertions passed");
    }
}
