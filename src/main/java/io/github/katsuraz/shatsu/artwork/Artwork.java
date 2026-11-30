package io.github.katsuraz.shatsu.artwork;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.*;
import java.net.*;
import java.util.Iterator;
import javax.imageio.*;
import javax.imageio.stream.MemoryCacheImageInputStream;

/** Bounded, credential-free artwork decoding. No Minecraft or GPU access on workers. */
public final class Artwork {
    public static final int SIZE=96, MAX_BYTES=1024*1024;
    private Artwork(){}
    public record Image(int[] pixels,int accent) {
        public Image { if(pixels.length!=SIZE*SIZE)throw new IllegalArgumentException("image size");pixels=pixels.clone(); }
        @Override public int[] pixels(){return pixels.clone();}
    }
    public static String allowed(String value){
        if(value==null||value.length()>2048)return "";
        try{
            URI u=URI.create(value);String host=u.getHost();
            if("https".equals(u.getScheme())&&u.getUserInfo()==null&&u.getFragment()==null&&
               (u.getPort()==-1||u.getPort()==443)&&host!=null&&
               (host.matches("i[0-9]*[.]ytimg[.]com")||host.matches("lh[0-9]+[.]googleusercontent[.]com")||host.equals("yt3.ggpht.com")||host.equals("yt3.googleusercontent.com")))return value;
        }catch(RuntimeException ignored){}
        return "";
    }
    public static Image download(String value)throws IOException{
        String safe=allowed(value);
        if(safe.isEmpty())throw new IOException("unsupported artwork origin");
        HttpsURLConnectionAdapter connection=new HttpsURLConnectionAdapter(safe);
        try{return decode(connection.read());}finally{connection.close();}
    }
    private static final class HttpsURLConnectionAdapter implements AutoCloseable {
        final javax.net.ssl.HttpsURLConnection connection;
        HttpsURLConnectionAdapter(String url)throws IOException{
            connection=(javax.net.ssl.HttpsURLConnection)URI.create(url).toURL().openConnection(Proxy.NO_PROXY);
            connection.setInstanceFollowRedirects(false);connection.setConnectTimeout(4000);connection.setReadTimeout(4000);
            connection.setUseCaches(false);connection.setRequestProperty("Accept","image/jpeg,image/png");
        }
        byte[] read()throws IOException{
            if(connection.getResponseCode()!=200||connection.getContentLengthLong()>MAX_BYTES)throw new IOException("image unavailable");
            String type=connection.getContentType();
            if(type==null||!(type.startsWith("image/jpeg")||type.startsWith("image/png")||type.startsWith("image/webp")))throw new IOException("unsupported media");
            long deadline=System.nanoTime()+8_000_000_000L;
            try(InputStream in=connection.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
                byte[] buf=new byte[8192];int n;
                while((n=in.read(buf))!=-1){
                    if(out.size()+n>MAX_BYTES||System.nanoTime()-deadline>=0||Thread.currentThread().isInterrupted())throw new IOException("image limit");
                    out.write(buf,0,n);
                }
                return out.toByteArray();
            }
        }
        public void close(){connection.disconnect();}
    }
    public static Image decode(byte[] bytes)throws IOException{
        if(bytes.length==0||bytes.length>MAX_BYTES)throw new IOException("image size");
        try(var input=new MemoryCacheImageInputStream(new ByteArrayInputStream(bytes))){
            Iterator<ImageReader> readers=ImageIO.getImageReaders(input);
            if(!readers.hasNext())throw new IOException("unsupported image");
            ImageReader reader=readers.next();
            try{
                reader.setInput(input,true,true);
                String format=reader.getFormatName();
                if(!format.equalsIgnoreCase("jpeg")&&!format.equalsIgnoreCase("png"))throw new IOException("unsupported image format");
                int w=reader.getWidth(0),h=reader.getHeight(0);
                if(w<1||h<1||w>2048||h>2048||(long)w*h>4_194_304)throw new IOException("image dimensions");
                BufferedImage source=reader.read(0), target=new BufferedImage(SIZE,SIZE,BufferedImage.TYPE_INT_ARGB);
                Graphics2D g=target.createGraphics();
                try{
                    g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                    int side=Math.min(w,h),x=(w-side)/2,y=(h-side)/2;
                    g.drawImage(source,0,0,SIZE,SIZE,x,y,x+side,y+side,null);
                }finally{g.dispose();}
                int[] pixels=target.getRGB(0,0,SIZE,SIZE,null,0,SIZE);
                return new Image(pixels,accent(pixels));
            }finally{reader.dispose();}
        }
    }
    /** Two separable box-blur passes on an already decoded cover, never on the render thread. */
    public static Image blur(Image image){
        int[] a=image.pixels(),b=new int[a.length];int radius=8;
        for(int pass=0;pass<2;pass++){
            for(int y=0;y<SIZE;y++)for(int x=0;x<SIZE;x++){int r=0,g=0,bl=0,n=0;for(int k=-radius;k<=radius;k++){int c=a[y*SIZE+Math.max(0,Math.min(SIZE-1,x+k))];r+=(c>>>16)&255;g+=(c>>>8)&255;bl+=c&255;n++;}b[y*SIZE+x]=0xff000000|((r/n)<<16)|((g/n)<<8)|(bl/n);}
            for(int y=0;y<SIZE;y++)for(int x=0;x<SIZE;x++){int r=0,g=0,bl=0,n=0;for(int k=-radius;k<=radius;k++){int c=b[Math.max(0,Math.min(SIZE-1,y+k))*SIZE+x];r+=(c>>>16)&255;g+=(c>>>8)&255;bl+=c&255;n++;}a[y*SIZE+x]=0xff000000|((r/n)<<16)|((g/n)<<8)|(bl/n);}
        }
        return new Image(a,image.accent());
    }
    public static int accent(int[] pixels){
        long r=0,g=0,b=0,weight=0;
        for(int c:pixels){
            int a=c>>>24,rr=(c>>>16)&255,gg=(c>>>8)&255,bb=c&255;
            if(a<180)continue;
            int max=Math.max(rr,Math.max(gg,bb)),min=Math.min(rr,Math.min(gg,bb));
            if(max<35||min>235)continue;
            int w=1+max-min;r+=(long)rr*w;g+=(long)gg*w;b+=(long)bb*w;weight+=w;
        }
        if(weight==0)return 0xffb89be6;
        return mix(0xffb89be6,0xff000000|((int)(r/weight)<<16)|((int)(g/weight)<<8)|(int)(b/weight),0.60f);
    }
    public static int mix(int a,int b,float t){
        t=Math.max(0,Math.min(1,t));int result=0xff000000;
        for(int shift=0;shift<=16;shift+=8)result|=Math.round(((a>>>shift)&255)*(1-t)+((b>>>shift)&255)*t)<<shift;
        return result;
    }
}
