package io.github.katsuraz.shatsu.core;

import java.util.LinkedHashMap;

/** Screen-local motion. All coordinates remain in the original input layout. */
public final class MenuMotion {
    private final LinkedHashMap<String,Float> hover=new LinkedHashMap<>(64,.75f,true);
    private int page=-1;
    private String section="",track="";
    private float coverReveal;
    private boolean coverReady;
    private float indicator, reveal, seek, slide, opening=1, progress;
    private String progressKey="";
    public float opening(){return opening;}
    public float progress(String key,double value,boolean direct){float target=(float)Math.max(0,Math.min(1,Double.isFinite(value)?value:0));if(!key.equals(progressKey)||direct||Math.abs(target-progress)>.1f){progressKey=key;progress=target;}else progress=approach(progress,target,dt,22,animated);return progress;}
    public float slide(){return slide;}
    private double dt;
    private boolean animated;
    public void frame(int nextPage,double seconds,boolean animate){
        dt=Double.isFinite(seconds)?Math.max(0,Math.min(.12,seconds)):0;
        animated=animate;opening=approach(opening,0,dt,11,animated);
        if(page!=nextPage){
            if(page<0){indicator=nextPage;slide=18;}else slide=nextPage>page?32:-32;
            page=nextPage;reveal=1;hover.clear();seek=0;
        }
        indicator=approach(indicator,page,dt,16,animated);
        reveal=approach(reveal,0,dt,13,animated);slide=approach(slide,0,dt,15,animated);if(Math.abs(slide)<.5f)slide=0;
    }
    public void section(String key){
        if(!section.equals(key)){if(!section.isEmpty()&&slide==0)slide=animated?16:0;section=key;reveal=animated?1:0;hover.clear();}
    }
    public float cover(String key,boolean ready){
        if(!track.equals(key)||ready&&!coverReady){coverReveal=1;track=key;}
        coverReady=ready;coverReveal=approach(coverReveal,0,dt,10,animated);return coverReveal;
    }
    public float indicator(){return indicator;}
    public float reveal(){return reveal;}
    public float hover(String key,boolean active){
        float target=active?1:0;
        if(!animated)return target;
        float old=hover.getOrDefault(key,0f);
        float value=approach(old,target,dt,20,true);
        if(value==0)hover.remove(key);else hover.put(key,value);
        while(hover.size()>256)hover.remove(hover.keySet().iterator().next());
        return value;
    }
    public float seek(boolean active){seek=approach(seek,active?1:0,dt,20,animated);return seek;}
    public int cached(){return hover.size();}
    public static float approach(float from,float to,double dt,double rate,boolean animate){
        if(!animate)return to;
        float value=(float)(to+(from-to)*Math.exp(-Math.max(0,dt)*rate));
        return Math.abs(value-to)<.005f?to:value;
    }
}
