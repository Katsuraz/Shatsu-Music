package io.github.katsuraz.shatsu.lyrics;
/** Optional QoL flags, isolated from audio processing. */
public final class PlayerExtras {
    public record Preferences(boolean songToast,boolean pauseOnLeave,boolean smartShuffle,int artworkStyle,boolean autoQuality){}
    private boolean songToast,pauseOnLeave,smartShuffle,autoQuality;private int artworkStyle;
    public Preferences preferences(){return new Preferences(songToast,pauseOnLeave,smartShuffle,artworkStyle,autoQuality);}
    public void restore(Preferences p){if(p==null)return;songToast=p.songToast();pauseOnLeave=p.pauseOnLeave();smartShuffle=p.smartShuffle();artworkStyle=Math.max(0,Math.min(3,p.artworkStyle()));autoQuality=p.autoQuality();}
    public boolean songToast(){return songToast;}public void toggleToast(){songToast=!songToast;}
    public boolean pauseOnLeave(){return pauseOnLeave;}public void togglePause(){pauseOnLeave=!pauseOnLeave;}
    public boolean smartShuffle(){return smartShuffle;}public void toggleShuffle(){smartShuffle=!smartShuffle;}
    public boolean autoQuality(){return autoQuality;}public void toggleAutoQuality(){autoQuality=!autoQuality;}
    public static final String[] ART={"Artwork","Vinyl","CD","Floating"};
    public int artworkStyle(){return artworkStyle;}public void artworkStyle(int n){artworkStyle=Math.max(0,Math.min(3,n));}
}
