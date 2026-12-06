package io.github.katsuraz.shatsu.audio;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import java.lang.reflect.*;
import java.util.*;

public final class PhysicsSampler {
    private static final int PROBE=-190276134;
    private static final ThreadLocal<float[]> OUT=new ThreadLocal<>();
    private static final org.slf4j.Logger LOG=org.slf4j.LoggerFactory.getLogger("Shatsu");
    private Method evaluator,configGet;
    private Object enabled;
    private Method[] gains;
    private Field gain;
    private long next,lastProbe;
    private AcousticProfile.Environment previousEnvironment;
    private AcousticProfile.Preset previousPreset;
    private long retryAt;
    private String previous="";
    public static boolean owns(int id){return id==PROBE&&OUT.get()!=null;}
    public static void capture(float[] values){float[] dest=OUT.get();if(dest!=null&&values.length==10)System.arraycopy(values,0,dest,0,10);}
    public void update(Minecraft mc,AcousticProfile profile,boolean playing){
        boolean ready=playing&&mc.player!=null&&mc.level!=null;profile.worldActive(ready);
        if(profile.preset()==AcousticProfile.Preset.OFF||!ready){profile.clearPhysics(profile.preset()==AcousticProfile.Preset.OFF?"Sound Physics off":"Waiting for playback/world");next=0;return;}
        if(!PhysicsMixinGate.compatible()){profile.clearPhysics(PhysicsMixinGate.reason());return;}
        long now=System.nanoTime();
        boolean changed=previousEnvironment!=profile.environment()||previousPreset!=profile.preset();
        if(now<retryAt||now<next&&!(changed&&now-lastProbe>=120_000_000L))return;
        lastProbe=now;previousEnvironment=profile.environment();previousPreset=profile.preset();
        next=now+400_000_000L;
        try{
            if(evaluator==null){
                Class<?> type=Class.forName("com.sonicether.soundphysics.SoundPhysics");
                Method probeReady=type.getDeclaredMethod("shatsu$probeReady");probeReady.setAccessible(true);
                if(!Boolean.TRUE.equals(probeReady.invoke(null)))throw new IllegalStateException("probe missing");
                evaluator=type.getDeclaredMethod("evaluateEnvironment",int.class,double.class,double.class,double.class,SoundSource.class,Identifier.class,float.class);
                evaluator.setAccessible(true);
                Object config=Class.forName("com.sonicether.soundphysics.SoundPhysicsMod").getField("CONFIG").get(null);
                enabled=config.getClass().getField("enabled").get(config);configGet=enabled.getClass().getMethod("get");
                Class<?> params=Class.forName("com.sonicether.soundphysics.config.ReverbParams");
                gain=params.getField("gain");gains=new Method[4];for(int i=0;i<4;i++)gains[i]=params.getMethod("getReverb"+i);
            }
            if(!Boolean.TRUE.equals(configGet.invoke(enabled))){profile.clearPhysics("Sound Physics disabled");return;}
            var eye=mc.player.getEyePosition();float[] result=new float[10];Arrays.fill(result,Float.NaN);
            OUT.set(result);
            try{evaluator.invoke(null,PROBE,eye.x+.12,eye.y,eye.z,SoundSource.MASTER,Identifier.fromNamespaceAndPath("shatsu_music","browser_audio"),1f);}
            finally{OUT.remove();}
            for(float f:result)if(!Float.isFinite(f)){profile.clearPhysics("Waiting for Sound Physics");return;}
            float[] weights=new float[4];for(int i=0;i<4;i++)weights[i]=gain.getFloat(gains[i].invoke(null));
            profile.physics(result,weights);
            if(!previous.equals("live")){LOG.info("Shatsu Sound Physics probe live; coefficients captured (isolated from native sound sources)");previous="live";}
        }catch(ReflectiveOperationException|RuntimeException|LinkageError e){
            retryAt=System.nanoTime()+5_000_000_000L;evaluator=null;configGet=null;enabled=null;gain=null;gains=null;profile.clearPhysics("Sound Physics probe failed • retrying");LOG.warn("Shatsu Sound Physics probe unavailable; will retry",e);
        }finally{next=System.nanoTime()+Math.max(250_000_000L,Math.min(1_000_000_000L,(System.nanoTime()-now)*30));}
    }
}
