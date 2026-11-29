package io.github.katsuraz.shatsu.lyrics;

/** Shared session display settings; UI and HUD use the same manual offset. */
public final class LyricDisplay {
    private boolean enabled=true;
    private int offset;
    public boolean enabled(){return enabled;}
    public void toggle(){enabled=!enabled;}
    public int offset(){return offset;}
    public void adjust(int delta){offset=Math.max(-10000,Math.min(10000,offset+delta));}
    public void reset(){offset=0;}
}
