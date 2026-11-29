package io.github.katsuraz.shatsu.lyrics;

/** Shared session appearance; shader-safe HUD remains available in every mode. */
public final class LyricDisplay {
    public enum Mode { HUD, SKY }
    private static final int[] COLORS={0xc39aff,0x89e3ff,0xffffff,0xffc18b,0x9be4ac};
    private static final String[] NAMES={"Lavender","Ice","White","Amber","Mint"};
    private volatile boolean enabled=true,shaderActive,shaderFallback=true;
    private volatile Mode mode=Mode.HUD;
    private volatile boolean miniPlayer,glow=true,hideNext,skyFailed;
    private volatile int theme,performance;
    public boolean lightweight(){return performance==1;}
    public String performanceName(){return switch(performance){case 1->"Lightweight";case 2->"Quality";default->"Balanced";};}
    public void cyclePerformance(){performance=(performance+1)%3;}
    public int rankingIntervalMs(){return lightweight()?1200:performance==2?150:300;}
    public boolean rowArtwork(){return !lightweight();}
    public double animationDelta(double seconds){return lightweight()?.12:seconds;}
    private volatile double skyPitch;
    private volatile long skyFrame;
    public void skyFailed(){skyFailed=true;}
    public void skyCamera(double pitch){skyPitch=pitch;skyFrame=System.nanoTime();}
    public int projectedY(int height){
        if(!fallback()||System.nanoTime()-skyFrame>1_000_000_000L)return Math.max(16,(int)(height*elevation()));
        double angle=Math.atan(elevation())-skyPitch;
        if(Math.abs(angle)>1.2)return -1;
        int y=(int)Math.round(height*.5-height*.5*Math.tan(angle)/Math.tan(Math.toRadians(35)));
        return y>=12&&y<height-30?y:-1;
    }
    public void cycleTheme(){theme=(theme+1)%5;}
    public String themeName(){return new String[]{"Artwork","Midnight","Sage","Rose","Ocean"}[theme];}
    public int themeAccent(int artwork){return switch(theme){case 1->0xffb89be6;case 2->0xff9bc5a1;case 3->0xffe5a2bf;case 4->0xff84c5ed;default->artwork;};}
    public int themeBackground(){return switch(theme){case 1->0xff25223c;case 2->0xff253c32;case 3->0xff402b38;case 4->0xff223848;default->0xff322941;};}
    public boolean miniPlayer(){return miniPlayer;}
    public void toggleMiniPlayer(){miniPlayer=!miniPlayer;}
    public boolean glow(){return glow&&!lightweight();}
    public void toggleGlow(){glow=!glow;}
    public boolean nextLine(){return !hideNext;}
    public void toggleNextLine(){hideNext=!hideNext;}
    private volatile int offset,color,size=1,height=1;
    public boolean enabled(){return enabled;}
    public void toggle(){enabled=!enabled;}
    public Mode mode(){return mode;}
    public void cycleMode(){mode=mode==Mode.HUD?Mode.SKY:Mode.HUD;}
    public boolean sky(){return enabled&&mode==Mode.SKY&&!skyFailed&&!(shaderActive&&shaderFallback);}
    public boolean hud(){return enabled&&!sky();}
    public boolean fallback(){return mode==Mode.SKY&&(skyFailed||shaderActive&&shaderFallback);}
    public boolean shaderFallback(){return shaderFallback;}
    public void toggleShaderFallback(){shaderFallback=!shaderFallback;}
    public void shaderActive(boolean value){shaderActive=value;}
    public int offset(){return offset;}
    public void adjust(int delta){offset=Math.max(-10000,Math.min(10000,offset+delta));}
    public void reset(){offset=0;}
    public int color(){return COLORS[color];}
    public String colorName(){return NAMES[color];}
    public void cycleColor(){color=(color+1)%COLORS.length;}
    public int size(){return size;}
    public String sizeName(){return switch(size){case 0->"Small";case 2->"Large";default->"Medium";};}
    public float scale(){return switch(size){case 0->.78f;case 2->1.28f;default->1f;};}
    public void cycleSize(){size=(size+1)%3;}
    public int height(){return height;}
    public String heightName(){return switch(height){case 0->"Low";case 2->"High";default->"Mid";};}
    public double elevation(){return switch(height){case 0->.12;case 2->.36;default->.24;};}
    public void cycleHeight(){height=(height+1)%3;}
    public record Preferences(boolean enabled,Mode mode,int offset,int color,int size,int height,boolean shaderFallback,boolean miniPlayer,boolean noGlow,boolean hideNext,int theme,int performance){
        public Preferences(boolean enabled,Mode mode,int offset,int color,int size,int height,boolean shaderFallback){this(enabled,mode,offset,color,size,height,shaderFallback,false,false,false,0,0);}
    }
    public Preferences preferences(){return new Preferences(enabled,mode,offset,color,size,height,shaderFallback,miniPlayer,!glow,hideNext,theme,performance);}
    public void restore(Preferences p){if(p==null)return;enabled=p.enabled();mode=p.mode()==null?Mode.HUD:p.mode();offset=Math.max(-10000,Math.min(10000,p.offset()));color=Math.max(0,Math.min(COLORS.length-1,p.color()));size=Math.max(0,Math.min(2,p.size()));height=Math.max(0,Math.min(2,p.height()));shaderFallback=p.shaderFallback();miniPlayer=p.miniPlayer();glow=!p.noGlow();hideNext=p.hideNext();theme=Math.max(0,Math.min(4,p.theme()));performance=Math.max(0,Math.min(2,p.performance()));}
}
