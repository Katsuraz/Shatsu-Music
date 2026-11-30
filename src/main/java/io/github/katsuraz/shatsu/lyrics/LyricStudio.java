package io.github.katsuraz.shatsu.lyrics;

import java.time.LocalDate;
import java.util.List;

/** Menu decorations and the lyrics page have independent settings. No world or audio state. */
public final class LyricStudio {
    public static final String[] FESTIVALS={"Off","Automatic","Christmas","Spring","Autumn","Halloween","Valentine","New Year","Summer"};
    public static final String[] LAYOUTS={"Classic","Immersive","Focus","Hybrid","Album artwork"};
    public static final String[] HIGHLIGHTS={"Karaoke sweep","Solid","Underline","Boxed","Neon","Gradient","Word tint"};
    public static final String[] ANCHORS={"Center","Upper","Lower"};
    public static final String[] MOTIONS={"Still","Float","Parallax","Pulse"};
    public static final String[] FRAGMENTS={"Both sides","Left","Right","Surround"};
    public static final String[] COLORS={"Active line","Upcoming","Passed","Word highlight","Fragments","Shadow","Glow","Gradient end"};
    private static final List<Integer> DEFAULTS=List.of(0xfff1edf7,0xffd2c8e1,0xffb5a9c6,0xffb9e5a3,0xffc3b1e5,0xff111019,0xffb89be6,0xff82c5ee);
    public static final String[] PALETTE_NAMES={"Default","Ice","Rose","Golden","Mint","Monochrome"};
    private static final int[] PALETTE_ACCENTS={0xffb9e5a3,0xffa9dbff,0xffffadd3,0xffffd48b,0xffa1edc9,0xffffffff};
    public static int paletteAccent(int i){return PALETTE_ACCENTS[clamp(i,0,5)];}
    public void palette(int n){if(n==0){resetColors();return;}int c=paletteAccent(n);colors[0]=0xfff5f2fa;colors[1]=0xffd4d0df;colors[2]=0xffb8b1c5;colors[3]=c;colors[4]=c;colors[5]=0xff111019;colors[6]=c;colors[7]=n==5?0xffbababa:0xffe0c7ff;customPalette=true;}
    public record Preferences(int festival,Integer decorOpacity,Integer decorSize,Integer decorSpeed,boolean hideLights,boolean hideObjects,boolean hideFestiveParticles,int layout,int highlight,int anchor,int motion,int placement,Integer spacing,Integer overlayOpacity,Integer fragmentOpacity,Integer fragmentSize,Integer fragmentCount,int font,boolean independentFont,boolean hideFragments,boolean hideSeparator,boolean noShadow,boolean noGlow,List<Integer> colors,boolean customPalette){}
    private int festival,decorOpacity=85,decorSize=65,decorSpeed=50,layout,highlight,anchor,motion=1,placement,spacing=17,overlayOpacity=100,fragmentOpacity=18,fragmentSize=60,fragmentCount=3,font;
    private boolean hideLights,hideObjects,hideFestiveParticles,independentFont,hideFragments,hideSeparator,noShadow,noGlow,customPalette;
    private final int[] colors=DEFAULTS.stream().mapToInt(Integer::intValue).toArray();
    public Preferences preferences(){return new Preferences(festival,decorOpacity,decorSize,decorSpeed,hideLights,hideObjects,hideFestiveParticles,layout,highlight,anchor,motion,placement,spacing,overlayOpacity,fragmentOpacity,fragmentSize,fragmentCount,font,independentFont,hideFragments,hideSeparator,noShadow,noGlow,java.util.Arrays.stream(colors).boxed().toList(),customPalette);}
    public void restore(Preferences p){if(p==null)return;festival=clamp(p.festival(),0,8);decorOpacity=bounded(p.decorOpacity(),85,0,100);decorSize=bounded(p.decorSize(),65,0,100);decorSpeed=bounded(p.decorSpeed(),50,0,100);hideLights=p.hideLights();hideObjects=p.hideObjects();hideFestiveParticles=p.hideFestiveParticles();layout=clamp(p.layout(),0,LAYOUTS.length-1);highlight=clamp(p.highlight(),0,6);anchor=clamp(p.anchor(),0,2);motion=clamp(p.motion(),0,3);placement=clamp(p.placement(),0,3);spacing=bounded(p.spacing(),17,13,30);overlayOpacity=bounded(p.overlayOpacity(),100,0,100);fragmentOpacity=bounded(p.fragmentOpacity(),18,0,100);fragmentSize=bounded(p.fragmentSize(),60,0,100);fragmentCount=bounded(p.fragmentCount(),3,0,6);font=clamp(p.font(),0,LyricDisplay.fontCount()-1);independentFont=p.independentFont();hideFragments=p.hideFragments();hideSeparator=p.hideSeparator();noShadow=p.noShadow();noGlow=p.noGlow();customPalette=p.customPalette();if(p.colors()!=null&&p.colors().size()==8)for(int i=0;i<8;i++){Integer c=p.colors().get(i);if(c!=null)colors[i]=0xff000000|c;}}
    private static int clamp(int n,int l,int r){return Math.max(l,Math.min(r,n));}
    private static int bounded(Integer n,int d,int l,int r){return n==null?d:clamp(n,l,r);}
    public int festival(){return festival;} public void cycleFestival(){festival=(festival+1)%FESTIVALS.length;}
    public static int calendar(LocalDate d){int m=d.getMonthValue(),day=d.getDayOfMonth();if(m==12&&day>=27||m==1&&day<=7)return 7;if(m==12)return 2;if(m==2&&day>=7&&day<=16)return 6;if(m==10)return 5;if(m>=3&&m<=5)return 3;if(m>=6&&m<=8)return 8;if(m>=9&&m<=11)return 4;return 2;}
    public int resolvedFestival(LocalDate d){return festival==1?calendar(d):festival;}
    public int decorOpacity(){return decorOpacity;}public int decorSize(){return decorSize;}public int decorSpeed(){return decorSpeed;}
    public void decorOpacity(int n){decorOpacity=clamp(n,0,100);}public void decorSize(int n){decorSize=clamp(n,0,100);}public void decorSpeed(int n){decorSpeed=clamp(n,0,100);}
    public boolean festiveParticles(){return !hideFestiveParticles;}public void toggleFestiveParticles(){hideFestiveParticles=!hideFestiveParticles;}
    public static int festiveParticleStyle(int festival){return switch(festival){case 2->4;case 3,6->2;case 4,5->3;case 7->6;case 8->5;default->0;};}
    public boolean lights(){return !hideLights;}public boolean objects(){return !hideObjects;}public void toggleLights(){hideLights=!hideLights;}public void toggleObjects(){hideObjects=!hideObjects;}
    public void selectLayout(int n){layout=clamp(n,0,LAYOUTS.length-1);}public int layout(){return layout;}public void cycleLayout(){layout=(layout+1)%LAYOUTS.length;}public boolean cinematic(){return layout!=0;}
    public int highlight(){return highlight;}public void selectHighlight(int n){highlight=clamp(n,0,HIGHLIGHTS.length-1);}public void cycleHighlight(){highlight=(highlight+1)%7;}
    public int anchor(){return anchor;}public void cycleAnchor(){anchor=(anchor+1)%3;}
    public int motion(){return motion;}public void cycleMotion(){motion=(motion+1)%4;}
    public int placement(){return placement;}public void cyclePlacement(){placement=(placement+1)%4;}
    public int spacing(){return spacing;}public void spacing(int n){spacing=clamp(n,13,30);}
    public int overlayOpacity(){return overlayOpacity;}public void overlayOpacity(int n){overlayOpacity=clamp(n,0,100);}
    public int fragmentOpacity(){return fragmentOpacity;}public void fragmentOpacity(int n){fragmentOpacity=clamp(n,0,100);}
    public int fragmentSize(){return fragmentSize;}public void fragmentSize(int n){fragmentSize=clamp(n,0,100);}
    public int fragmentCount(){return fragmentCount;}public void fragmentCount(int n){fragmentCount=clamp(n,0,6);}
    public int font(int menu){return independentFont?font:menu;}public boolean independentFont(){return independentFont;}public void selectFont(int n){independentFont=n>=0;font=clamp(n,0,LyricDisplay.fontCount()-1);}public void cycleFont(){if(!independentFont){independentFont=true;font=0;}else if(++font>=LyricDisplay.fontCount()){independentFont=false;font=0;}}
    public boolean fragments(){return !hideFragments;}public void toggleFragments(){hideFragments=!hideFragments;}
    public boolean separator(){return !hideSeparator;}public void toggleSeparator(){hideSeparator=!hideSeparator;}
    public boolean shadow(){return !noShadow;}public void toggleShadow(){noShadow=!noShadow;}
    public boolean glow(){return !noGlow;}public void toggleGlow(){noGlow=!noGlow;}
    public boolean customPalette(){return customPalette;}
    public int color(int i,int accent){return !customPalette&&i==3?accent:colors[clamp(i,0,7)];}
    public void color(int i,int c,int accent){if(!customPalette)colors[3]=0xff000000|accent;colors[clamp(i,0,7)]=0xff000000|c;customPalette=true;}
    public void resetColors(){for(int i=0;i<8;i++)colors[i]=DEFAULTS.get(i);customPalette=false;}
    public int ink(int slot,int accent,int percent){return (Math.max(0,Math.min(255,Math.round(255*percent/100f)))<<24)|(color(slot,accent)&0xffffff);}
}
