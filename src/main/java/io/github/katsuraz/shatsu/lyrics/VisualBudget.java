package io.github.katsuraz.shatsu.lyrics;
/** Hysteretic visual-only budget based on observed menu frame times, not game-wide FPS. */
public final class VisualBudget {
    private double average=1.0/60,bad,good;private boolean reduced;
    public boolean reduced(){return reduced;}
    public void sample(double seconds,boolean enabled){if(!enabled){reduced=false;bad=good=0;average=1.0/60;return;}if(!Double.isFinite(seconds)||seconds<=0||seconds>1)return;seconds=Math.min(.25,seconds);average+=(seconds-average)*Math.min(1,seconds*2);if(average>.034){bad+=seconds;good=0;if(bad>2)reduced=true;}else if(average<.024){good+=seconds;bad=0;if(good>5)reduced=false;}else{bad=good=0;}}
}
