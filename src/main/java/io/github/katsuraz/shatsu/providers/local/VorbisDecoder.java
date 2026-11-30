package io.github.katsuraz.shatsu.providers.local;
import com.jcraft.jogg.*;
import com.jcraft.jorbis.*;
import javax.sound.sampled.AudioFormat;
import java.io.*;
import java.nio.file.*;
/** Decode complete Ogg pages directly, including short final reads; no VorbisSPI buffering. */
final class VorbisDecoder {
    private VorbisDecoder(){}
    static LocalAudio.Decoded decode(Path path)throws IOException {
        SyncState sync=new SyncState();StreamState stream=new StreamState();Info info=new Info();Comment comment=new Comment();DspState dsp=new DspState();Block block=new Block(dsp);Page page=new Page();Packet packet=new Packet();
        sync.init();info.init();comment.init();int headers=0,serial=0;boolean started=false,eos=false,initialized=false;
        float[][][] samples=new float[1][][];int[] offsets=null;byte[] pcm=new byte[8192];
        try(InputStream input=Files.newInputStream(path);ByteArrayOutputStream out=new ByteArrayOutputStream()){
            while(!eos){
                if(Thread.currentThread().isInterrupted())throw new IOException("Cancelled");
                int next=sync.pageout(page);
                if(next<0)throw new IOException("Damaged Ogg page");
                if(next==0){int index=sync.buffer(8192);int count=input.read(sync.data,index,8192);if(count<0)break;if(count==0)continue;sync.wrote(count);continue;}
                if(!started){if(page.bos()==0)throw new IOException("Missing Ogg stream start");serial=page.serialno();stream.init(serial);started=true;}
                if(page.serialno()!=serial||stream.pagein(page)<0)throw new IOException("Unsupported multiplexed Ogg stream");
                long granule=page.granulepos();boolean finalPage=page.eos()!=0;
                while(true){
                    int result=stream.packetout(packet);if(result==0)break;if(result<0)throw new IOException("Damaged Ogg packet");
                    if(headers<3){
                        if(info.synthesis_headerin(comment,packet)<0)throw new IOException("Invalid Vorbis header");
                        if(++headers==3){
                            if(info.channels<1||info.channels>2||info.rate<8000||info.rate>96000)throw new IOException("Unsupported Vorbis format");
                            if(dsp.synthesis_init(info)!=0)throw new IOException("Vorbis initialization failed");block.init(dsp);initialized=true;offsets=new int[info.channels];
                        }
                        continue;
                    }
                    if(Thread.currentThread().isInterrupted())throw new IOException("Cancelled");
                    if(block.synthesis(packet)!=0)throw new IOException("Invalid Vorbis audio packet");
                    dsp.synthesis_blockin(block);
                    int frames;
                    while((frames=dsp.synthesis_pcmout(samples,offsets))>0){
                        int n=Math.min(frames,pcm.length/(info.channels*2));
                        int keep=n;
                        if(finalPage&&granule>=0)keep=(int)Math.min(n,Math.max(0,granule-out.size()/(info.channels*2L)));
                        int bytes=keep*info.channels*2;if(out.size()+bytes>LocalAudio.MAX_PCM)throw new IOException("Decoded song exceeds 64 MiB");
                        int pos=0;for(int f=0;f<keep;f++)for(int c=0;c<info.channels;c++){
                            float value=samples[0][c][offsets[c]+f];int v=Math.max(-32768,Math.min(32767,Math.round(value*32768f)));pcm[pos++]=(byte)v;pcm[pos++]=(byte)(v>>8);
                        }
                        out.write(pcm,0,bytes);dsp.synthesis_read(n);
                    }
                }
                eos=finalPage;
            }
            if(headers!=3||!eos||out.size()==0)throw new IOException("Empty or truncated Vorbis stream");
            return new LocalAudio.Decoded(new AudioFormat(info.rate,16,info.channels,true,false),out.toByteArray());
        }catch(RuntimeException e){throw new IOException("Invalid Vorbis stream",e);}
        finally{if(initialized){block.clear();dsp.clear();}if(started)stream.clear();info.clear();sync.clear();}
    }
}
