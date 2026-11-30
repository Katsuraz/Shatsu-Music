package io.github.katsuraz.shatsu.lyrics;
import java.awt.Color;
public final class Atmosphere {
    public static final String[] PARTICLES={"Off","Auto","Sakura","Autumn","Snow","Fireflies","Celestial","Ocean"};
    public static final String[] QUALITY={"Low","Balanced","Cinematic"};
    public static final String[] TARGETS={"Accent","Background","Text","Gradient end"};
    public record Preferences(boolean startup,boolean worldOnly,boolean restartSong,int particles,int quality,Integer density,Integer speed,Integer transparency,Integer gloss,boolean adaptiveFont,boolean adaptiveColor,int textColor,int shadow,int gradientEnd,boolean gradient,int angle,boolean animateGradient,boolean albumTheme,int menuSize){
        public Preferences(boolean startup,boolean worldOnly,boolean restartSong,int particles,int quality,Integer density,Integer speed,Integer transparency,Integer gloss,boolean adaptiveFont,boolean adaptiveColor,int textColor,int shadow,int gradientEnd,boolean gradient,int angle,boolean animateGradient,boolean albumTheme){this(startup,worldOnly,restartSong,particles,quality,density,speed,transparency,gloss,adaptiveFont,adaptiveColor,textColor,shadow,gradientEnd,gradient,angle,animateGradient,albumTheme,0);}
        public Preferences(boolean startup,boolean worldOnly,boolean restartSong,int particles,int quality,Integer density,Integer speed,Integer transparency,Integer gloss,boolean adaptiveFont,boolean adaptiveColor,int textColor,int shadow,int gradientEnd,boolean gradient,int angle,boolean animateGradient){this(startup,worldOnly,restartSong,particles,quality,density,speed,transparency,gloss,adaptiveFont,adaptiveColor,textColor,shadow,gradientEnd,gradient,angle,animateGradient,false);}
    }
    private boolean startup,worldOnly,restartSong,adaptiveFont,adaptiveColor,gradient,animateGradient,albumTheme;
    private int menuSize;
    public int menuSize(){return menuSize;}public void menuSize(int n){menuSize=clamp(n,0,2);}
    public String menuSizeName(){return new String[]{"Normal","Compact","Large"}[menuSize];}
    private int particles,quality=1,density=55,speed=50,transparency=25,gloss=65,textColor,shadow,gradientEnd=0xffaebaf8,angle=135;
    public Preferences preferences(){return new Preferences(startup,worldOnly,restartSong,particles,quality,density,speed,transparency,gloss,adaptiveFont,adaptiveColor,textColor,shadow,gradientEnd,gradient,angle,animateGradient,albumTheme,menuSize);}
    public void restore(Preferences p){if(p==null)return;startup=p.startup();worldOnly=p.worldOnly();restartSong=p.restartSong();particles=clamp(p.particles(),0,7);quality=clamp(p.quality(),0,2);density=percent(p.density(),55);speed=percent(p.speed(),50);transparency=percent(p.transparency(),25);gloss=percent(p.gloss(),65);adaptiveFont=p.adaptiveFont();adaptiveColor=p.adaptiveColor();textColor=p.textColor()==0?0:0xff000000|p.textColor();shadow=clamp(p.shadow(),0,3);gradientEnd=p.gradientEnd()==0?0xffaebaf8:0xff000000|p.gradientEnd();gradient=p.gradient();angle=clamp(p.angle(),0,360);animateGradient=p.animateGradient();albumTheme=p.albumTheme();menuSize(p.menuSize());}
    private static int percent(Integer n,int d){return n==null?d:clamp(n,0,100);}
    public static int clamp(int n,int l,int r){return Math.max(l,Math.min(r,n));}
    public boolean startup(){return startup;}public void toggleStartup(){startup=!startup;}
    public boolean worldOnly(){return worldOnly;}public void toggleWorldOnly(){worldOnly=!worldOnly;}
    public boolean resumePosition(){return !restartSong;}public void toggleResumePosition(){restartSong=!restartSong;}
    public void particles(int n){particles=clamp(n,0,PARTICLES.length-1);}public void gradient(boolean value){gradient=value;}public void albumTheme(boolean value){albumTheme=value;}
    public int particles(){return particles;}public void cycleParticles(){particles=(particles+1)%PARTICLES.length;}
    public int quality(){return quality;}public void cycleQuality(){quality=(quality+1)%3;}
    public int density(){return density;}public int speed(){return speed;}public int transparency(){return transparency;}public int gloss(){return gloss;}
    public void density(int n){density=clamp(n,0,100);}public void speed(int n){speed=clamp(n,0,100);}public void transparency(int n){transparency=clamp(n,0,100);}public void gloss(int n){gloss=clamp(n,0,100);}
    public boolean adaptiveFont(){return adaptiveFont;}public void toggleAdaptiveFont(){adaptiveFont=!adaptiveFont;}
    public void applyTheme(boolean album,int end,boolean gradientOn){albumTheme=album;gradientEnd=end;gradient=gradientOn;animateGradient=false;textColor=0;adaptiveColor=false;}
    public boolean albumTheme(){return albumTheme;}public void toggleAlbumTheme(){albumTheme=!albumTheme;}
    public boolean adaptiveColor(){return adaptiveColor;}public void toggleAdaptiveColor(){adaptiveColor=!adaptiveColor;}
    public int textColor(){return textColor;}public void textColor(int c){textColor=0xff000000|c;adaptiveColor=false;}public void resetText(){textColor=0;adaptiveColor=false;}
    public int shadow(){return shadow;}public void cycleShadow(){shadow=(shadow+1)%4;}
    public int gradientEnd(){return gradientEnd;}public void gradientEnd(int c){gradientEnd=0xff000000|c;}
    public boolean gradient(){return gradient;}public void toggleGradient(){gradient=!gradient;}
    public int angle(){return angle;}public void angle(int n){angle=clamp(n,0,360);}
    public boolean animateGradient(){return animateGradient;}public void toggleAnimateGradient(){animateGradient=!animateGradient;}
    public int resolvedParticles(String theme){if(particles!=1)return particles;return themeParticles(theme);}
    public static int themeParticles(String theme){String t=theme.toLowerCase(java.util.Locale.ROOT);if(t.contains("sakura")||t.contains("rose")||t.contains("pink"))return 2;if(t.contains("autumn")||t.contains("amber")||t.contains("sunset"))return 3;if(t.contains("ice")||t.contains("winter")||t.contains("snow"))return 4;if(t.contains("forest")||t.contains("green")||t.contains("matcha"))return 5;if(t.contains("ocean")||t.contains("aqua")||t.contains("sea"))return 7;return 6;}
    public int particleCount(boolean lightweight){return density==0?0:Math.max(1,(int)((lightweight?16:new int[]{24,48,88}[quality])*density/100f));}
    public static int hsv(float h,float s,float v){return Color.HSBtoRGB(h,Math.max(0,Math.min(1,s)),Math.max(0,Math.min(1,v)));}
    public static float[] hsv(int c){return Color.RGBtoHSB(c>>16&255,c>>8&255,c&255,null);}
    public static int contrast(int color,int background){double bg=luma(background),fg=luma(color);double ratio=(Math.max(bg,fg)+.05)/(Math.min(bg,fg)+.05);return ratio>=4.5?color:(bg>.18?0xff101016:0xfff8f5fc);}
    private static double luma(int c){return .2126*lin(c>>16&255)+.7152*lin(c>>8&255)+.0722*lin(c&255);}
    private static double lin(int v){double f=v/255.;return f<=.04045?f/12.92:Math.pow((f+.055)/1.055,2.4);}
}
