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
    public static final int SIZE=256, MAX_BYTES=1024*1024;
    private Artwork(){}
    public record Image(int[] pixels,int accent) {
        public Image { if(pixels.length!=SIZE*SIZE)throw new IllegalArgumentException("image size");pixels=pixels.clone(); }
        @Override public int[] pixels(){return pixels.clone();}
    }
    public static String allowed(String value){
        if(value==null||value.length()>2048)return "";value=value.strip();if(value.startsWith("//"))value="https:"+value;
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
        for(int hop=0;hop<=3;hop++){
            try(var connection=new HttpsURLConnectionAdapter(safe)){
                int status=connection.connection.getResponseCode();
                if(status==301||status==302||status==303||status==307||status==308){
                    String location=connection.connection.getHeaderField("Location");
                    if(location==null)throw new IOException("missing image redirect");
                    try{safe=allowed(URI.create(safe).resolve(location).toString());}catch(IllegalArgumentException e){throw new IOException("invalid image redirect",e);}
                    if(safe.isEmpty())throw new IOException("unsupported artwork redirect");
                    continue;
                }
                return decode(connection.read());
            }
        }
        throw new IOException("image redirect limit");
    }
    private static final class HttpsURLConnectionAdapter implements AutoCloseable {
        final javax.net.ssl.HttpsURLConnection connection;
        HttpsURLConnectionAdapter(String url)throws IOException{
            connection=(javax.net.ssl.HttpsURLConnection)URI.create(url).toURL().openConnection(Proxy.NO_PROXY);
            connection.setInstanceFollowRedirects(false);connection.setConnectTimeout(4000);connection.setReadTimeout(4000);
            connection.setUseCaches(false);connection.setRequestProperty("Accept","image/jpeg,image/png");connection.setRequestProperty("User-Agent","ShatsuMusic/1.8");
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
                BufferedImage source=reader.read(0);
                int side=Math.min(w,h),x=(w-side)/2,y=(h-side)/2;
                BufferedImage sampled=source.getSubimage(x,y,side,side);
                while(sampled.getWidth()>SIZE*2)sampled=resize(sampled,Math.max(SIZE,sampled.getWidth()/2));
                BufferedImage target=sampled.getWidth()==SIZE?sampled:resize(sampled,SIZE);
                int[] pixels=target.getRGB(0,0,SIZE,SIZE,null,0,SIZE);
                return new Image(pixels,accent(pixels));
            }finally{reader.dispose();}
        }
    }
    /** Quality resampling runs only on bounded artwork workers, never during rendering. */
    private static BufferedImage resize(BufferedImage source,int size){
        BufferedImage target=new BufferedImage(size,size,BufferedImage.TYPE_INT_ARGB);
        Graphics2D g=target.createGraphics();
        try{
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setRenderingHint(RenderingHints.KEY_RENDERING,RenderingHints.VALUE_RENDER_QUALITY);
            g.setRenderingHint(RenderingHints.KEY_ALPHA_INTERPOLATION,RenderingHints.VALUE_ALPHA_INTERPOLATION_QUALITY);
            g.drawImage(source,0,0,size,size,null);
        }finally{g.dispose();}
        return target;
    }
    /** Two separable box-blur passes on an already decoded cover, never on the render thread. */
    public static Image blur(Image image){
        int[] a=image.pixels(),b=new int[a.length];int radius=8;
        for(int pass=0;pass<2;pass++){boxPass(a,b,radius,false);boxPass(b,a,radius,true);}
        return new Image(a,image.accent());
    }
    /** Sliding window, preserving the original clamped-edge integer averaging exactly. */
    private static void boxPass(int[] in,int[] out,int radius,boolean vertical){
        int count=radius*2+1;
        for(int row=0;row<SIZE;row++){
            int r=0,g=0,b=0;
            for(int k=-radius;k<=radius;k++){int at=Math.max(0,Math.min(SIZE-1,k)),c=in[vertical?at*SIZE+row:row*SIZE+at];r+=(c>>>16)&255;g+=(c>>>8)&255;b+=c&255;}
            for(int col=0;col<SIZE;col++){
                out[vertical?col*SIZE+row:row*SIZE+col]=0xff000000|((r/count)<<16)|((g/count)<<8)|(b/count);
                int lo=Math.max(0,col-radius),hi=Math.min(SIZE-1,col+radius+1),old=in[vertical?lo*SIZE+row:row*SIZE+lo],next=in[vertical?hi*SIZE+row:row*SIZE+hi];
                r+=((next>>>16)&255)-((old>>>16)&255);g+=((next>>>8)&255)-((old>>>8)&255);b+=(next&255)-(old&255);
            }
        }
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
