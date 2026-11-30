package io.github.katsuraz.shatsu.core;
import java.util.HashMap;
/** Settings-only transitions, independent of the top-level page animation. */
public final class SettingsMotion {
    private String section="";
    private long began,modal;
    private final HashMap<Integer,Float> toggles=new HashMap<>();
    public void reset(){section="";began=modal=0;toggles.clear();}
    public void section(String key,long now){if(!key.equals(section)){section=key;began=now;}}
    public void openModal(long now){modal=now;}
    private static float progress(long start,long now,long duration,boolean animate){if(!animate||start==0)return 1;float t=Math.max(0,Math.min(1,(now-start)/(float)duration));return 1-(1-t)*(1-t)*(1-t);}
    public float page(long now,boolean animate){return progress(began,now,240_000_000L,animate);}
    public float modal(long now,boolean animate){return progress(modal,now,210_000_000L,animate);}
    public float page(long now,boolean animate,long duration){return progress(began,now,Math.max(1,duration*4/5),animate);}
    public float modal(long now,boolean animate,long duration){return progress(modal,now,Math.max(1,duration*7/10),animate);}
    public float toggle(int id,boolean value,double dt,boolean animate){float target=value?1:0;float result=MenuMotion.approach(toggles.getOrDefault(id,target),target,dt,16,animate);toggles.put(id,result);return result;}
}
