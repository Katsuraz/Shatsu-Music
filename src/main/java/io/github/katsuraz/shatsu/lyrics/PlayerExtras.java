package io.github.katsuraz.shatsu.lyrics;
/** Optional QoL flags, isolated from audio processing. */
public final class PlayerExtras {
    public record Preferences(boolean songToast,boolean pauseOnLeave,boolean smartShuffle,int artworkStyle,boolean autoQuality,Integer miniX,Integer miniY,boolean blurredArtwork,Integer visualizer,boolean reactiveAccents,Integer miniLayout){public Preferences(boolean songToast,boolean pauseOnLeave,boolean smartShuffle,int artworkStyle,boolean autoQuality,Integer miniX,Integer miniY,boolean blurredArtwork,Integer visualizer,boolean reactiveAccents){this(songToast,pauseOnLeave,smartShuffle,artworkStyle,autoQuality,miniX,miniY,blurredArtwork,visualizer,reactiveAccents,0);}public Preferences(boolean songToast,boolean pauseOnLeave,boolean smartShuffle,int artworkStyle,boolean autoQuality,Integer miniX,Integer miniY,boolean blurredArtwork,Integer visualizer){this(songToast,pauseOnLeave,smartShuffle,artworkStyle,autoQuality,miniX,miniY,blurredArtwork,visualizer,false);}public Preferences(boolean songToast,boolean pauseOnLeave,boolean smartShuffle,int artworkStyle,boolean autoQuality,Integer miniX,Integer miniY){this(songToast,pauseOnLeave,smartShuffle,artworkStyle,autoQuality,miniX,miniY,false,0);}}
    private boolean songToast,pauseOnLeave,smartShuffle,autoQuality;private int artworkStyle,visualizer,miniLayout;private boolean blurredArtwork,reactiveAccents;private int miniX=-1,miniY=-1;private final VisualBudget budget=new VisualBudget();
    public VisualBudget budget(){return budget;}public boolean customMini(){return miniX>=0&&miniY>=0;}
    public void resetMini(){miniX=miniY=-1;}
    public void placeMini(double x,double y,int sw,int sh,int w,int h){miniX=Math.max(0,Math.min(1000,(int)Math.round((x-4)*1000/Math.max(1,sw-w-8))));miniY=Math.max(0,Math.min(1000,(int)Math.round((y-4)*1000/Math.max(1,sh-h-8))));}
    public int miniX(int sw,int w){return 4+Math.round(Math.max(0,sw-w-8)*miniX/1000f);}public int miniY(int sh,int h){return 4+Math.round(Math.max(0,sh-h-8)*miniY/1000f);}
    public Preferences preferences(){return new Preferences(songToast,pauseOnLeave,smartShuffle,artworkStyle,autoQuality,miniX,miniY,blurredArtwork,visualizer,reactiveAccents,miniLayout);}
    public void restore(Preferences p){if(p==null)return;songToast=p.songToast();pauseOnLeave=p.pauseOnLeave();smartShuffle=p.smartShuffle();artworkStyle=Math.max(0,Math.min(3,p.artworkStyle()));autoQuality=p.autoQuality();blurredArtwork=p.blurredArtwork();reactiveAccents=p.reactiveAccents();miniLayout=p.miniLayout()==null?0:Math.max(0,Math.min(2,p.miniLayout()));visualizer=p.visualizer()==null?0:Math.max(0,Math.min(4,p.visualizer()));miniX=p.miniX()==null?-1:Math.max(-1,Math.min(1000,p.miniX()));miniY=p.miniY()==null?-1:Math.max(-1,Math.min(1000,p.miniY()));}
    public void miniLayout(int n){miniLayout=Math.max(0,Math.min(2,n));}public int miniLayout(){return miniLayout;}public String miniLayoutName(){return new String[]{"Classic","Slim","Artwork card"}[miniLayout];}public void cycleMiniLayout(){miniLayout=(miniLayout+1)%3;}public void resetMiniLayout(){miniLayout=0;}
    public boolean songToast(){return songToast;}public void toggleToast(){songToast=!songToast;}
    public boolean pauseOnLeave(){return pauseOnLeave;}public void togglePause(){pauseOnLeave=!pauseOnLeave;}
    public boolean smartShuffle(){return smartShuffle;}public void toggleShuffle(){smartShuffle=!smartShuffle;}
    public boolean autoQuality(){return autoQuality;}public void toggleAutoQuality(){autoQuality=!autoQuality;}
    public static final String[] VISUALIZERS={"Spectrum","Dots","Mirrored","Off","Circular"};
    public void reactiveAccents(boolean value){reactiveAccents=value;}public void blurredArtwork(boolean value){blurredArtwork=value;}
    public boolean reactiveAccents(){return reactiveAccents;}public void toggleReactive(){reactiveAccents=!reactiveAccents;}
    public boolean blurredArtwork(){return blurredArtwork;}public void toggleBlur(){blurredArtwork=!blurredArtwork;}
    public int visualizer(){return visualizer;}public void visualizer(int n){visualizer=Math.max(0,Math.min(4,n));}
    public static final String[] ART={"Artwork","Vinyl","CD","Floating"};
    public int artworkStyle(){return artworkStyle;}public void artworkStyle(int n){artworkStyle=Math.max(0,Math.min(3,n));}
}
