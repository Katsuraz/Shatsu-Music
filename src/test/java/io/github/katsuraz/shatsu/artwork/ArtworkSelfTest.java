package io.github.katsuraz.shatsu.artwork;

import java.awt.image.BufferedImage;
import java.io.*;
import javax.imageio.ImageIO;

public final class ArtworkSelfTest {
    static int n;
    private static int[] referenceBlur(int[] pixels){int size=Artwork.SIZE;int[] a=pixels.clone(),b=new int[a.length];for(int pass=0;pass<4;pass++){for(int y=0;y<size;y++)for(int x=0;x<size;x++){int r=0,g=0,blue=0;for(int k=-8;k<=8;k++){int px=pass%2==0?Math.max(0,Math.min(size-1,x+k)):x,py=pass%2==1?Math.max(0,Math.min(size-1,y+k)):y,c=a[py*size+px];r+=(c>>>16)&255;g+=(c>>>8)&255;blue+=c&255;}b[y*size+x]=0xff000000|((r/17)<<16)|((g/17)<<8)|(blue/17);}int[] swap=a;a=b;b=swap;}return a;}
    static void check(boolean b){if(!b)throw new AssertionError("artwork check "+(n+1));n++;}
    static void check(boolean b,String message){if(!b)throw new AssertionError("artwork check "+(n+1)+": "+message);n++;}
    public static void main(String[] args)throws Exception{
        check(!Artwork.allowed("https://i.ytimg.com/a.jpg").isEmpty());
        check(!Artwork.allowed("https://lh3.googleusercontent.com/a").isEmpty());
        check(Artwork.allowed("  //yt3.googleusercontent.com/a  ").equals("https://yt3.googleusercontent.com/a"));
        check(Artwork.allowed("//yt3.ggpht.com/a").equals("https://yt3.ggpht.com/a"));
        check(Artwork.allowed("//yt3.googleusercontent.com.evil.test/a").isEmpty());
        check(Artwork.allowed("//yt3.ggpht.com@evil.test/a").isEmpty());
        check(Artwork.allowed("https://yt3.googleusercontent.com/a#secret").isEmpty());
        check(Artwork.allowed("https://i.ytimg.com.evil.test/a").isEmpty());
        check(Artwork.allowed("https://i.ytimg.com@evil.test/a").isEmpty());
        check(Artwork.allowed("https://i.ytimg.com:444/a").isEmpty());
        check(Artwork.allowed("http://i.ytimg.com/a").isEmpty());
        check(Artwork.allowed("file:///etc/passwd").isEmpty());
        BufferedImage input=new BufferedImage(180,100,BufferedImage.TYPE_INT_RGB);
        for(int y=0;y<100;y++)for(int x=0;x<180;x++)input.setRGB(x,y,0xffd02040);
        ByteArrayOutputStream out=new ByteArrayOutputStream();ImageIO.write(input,"png",out);
        Artwork.Image result=Artwork.decode(out.toByteArray());
        check(Artwork.SIZE==256,"album cover textures use the high-resolution cache tier");
        check(result.pixels().length==Artwork.SIZE*Artwork.SIZE);check(result.pixels()[0]==0xffd02040);
        BufferedImage fineStripes=new BufferedImage(1024,1024,BufferedImage.TYPE_INT_RGB);
        for(int y=0;y<1024;y++)for(int x=0;x<1024;x++)fineStripes.setRGB(x,y,(x&1)==0?0xff000000:0xffffffff);
        ByteArrayOutputStream stripeBytes=new ByteArrayOutputStream();ImageIO.write(fineStripes,"png",stripeBytes);
        int[] sampled=Artwork.decode(stripeBytes.toByteArray()).pixels();int min=255,max=0;
        for(int y=24;y<Artwork.SIZE-24;y+=8)for(int x=24;x<Artwork.SIZE-24;x+=8){int value=sampled[y*Artwork.SIZE+x]&255;min=Math.min(min,value);max=Math.max(max,value);}
        check(min>=116&&max<=139,"high-frequency cover detail is filtered before texture upload");
        check((result.accent()>>>24)==255);check(result.accent()!=0xffb89be6);
        int[] copy=result.pixels();copy[0]=0;check(result.pixels()[0]==0xffd02040);
        try{Artwork.decode(new byte[Artwork.MAX_BYTES+1]);throw new AssertionError();}catch(IOException ok){n++;}
        try{Artwork.decode(new byte[]{1,2,3});throw new AssertionError();}catch(IOException ok){n++;}
        check(Artwork.blur(result).pixels()[0]==0xffd02040);int[] stripes=new int[Artwork.SIZE*Artwork.SIZE];for(int y=0;y<Artwork.SIZE;y++)for(int x=0;x<Artwork.SIZE;x++)stripes[y*Artwork.SIZE+x]=x<48?0xff000000:0xffffffff;var blurred=Artwork.blur(new Artwork.Image(stripes,0xff888888));int middle=blurred.pixels()[48]&255;check(middle>0&&middle<255);check(stripes[48]==0xffffffff);
        check(Artwork.mix(0xff000000,0xffffffff,0.5f)==0xff808080);
        int[] mosaic=new int[1000];for(int i=0;i<700;i++)mosaic[i]=0xffe03030;for(int i=700;i<900;i++)mosaic[i]=0xff3040e0;for(int i=900;i<1000;i++)mosaic[i]=0xff30c050;
        var multi=AlbumPalette.extract(mosaic);
        check(multi!=null&&multi.primaryShare()>multi.secondaryShare()&&multi.secondaryShare()>multi.tertiaryShare(),"palette shares follow cover pixel prevalence");
        check(Math.abs(multi.primaryShare()+multi.secondaryShare()+multi.tertiaryShare()-100)<.01,"palette shares normalize to 100 percent");
        check(multi.secondary()!=multi.accent()&&multi.progress()!=multi.highlight(),"semantic album colors remain distinct");
        check(AlbumPalette.contrast(multi.lyric(),multi.background())>=4.5&&AlbumPalette.contrast(multi.highlight(),multi.background())>=4.5,"body and karaoke colors retain readable contrast");
        int[] mono=new int[256];java.util.Arrays.fill(mono,0xff777777);var fallback=AlbumPalette.extract(mono);
        check(fallback!=null&&fallback.primaryShare()==100&&fallback.secondaryShare()==0&&fallback.tertiaryShare()==0,"monochrome fallback uses deterministic shares");
        check(AlbumPalette.contrast(fallback.lyric(),fallback.background())>=4.5,"monochrome fallback preserves lyric contrast");
        check(Artwork.accent(new int[]{0,0xff000000,0xffffffff})==0xffb89be6);
        var root=java.nio.file.Files.createTempDirectory("shatsu-cover-test");try{var cache=new CoverCache(root);String url="https://i.ytimg.com/vi/aaaaaaaaaaa/hqdefault.jpg";check(cache.get(url)==null);cache.put(url,result);var stored=new CoverCache(root).get(url);check(stored!=null&&stored.pixels()[0]==result.pixels()[0]&&stored.accent()==result.accent());check(cache.get("https://evil.test/a")==null);try(var entries=java.nio.file.Files.list(root)){for(var p:entries.toList())java.nio.file.Files.deleteIfExists(p);}}finally{java.nio.file.Files.deleteIfExists(root);}
        int[] random=new int[Artwork.SIZE*Artwork.SIZE];var rng=new java.util.Random(19);for(int i=0;i<random.length;i++)random[i]=rng.nextInt();
        check(java.util.Arrays.equals(Artwork.blur(new Artwork.Image(random,0xff123456)).pixels(),referenceBlur(random)));
        System.out.println("Shatsu artwork self-test: "+n+" assertions passed");
    }
}
