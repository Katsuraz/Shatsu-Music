package io.github.katsuraz.shatsu.core;

/** Shared draw/hit geometry in GUI pixels. The dock reserves space only on roomy secondary pages. */
public final class PlayerLayout {
    private PlayerLayout(){}
    public record Rect(int x,int y,int right,int bottom){
        public int width(){return right-x;}
        public boolean contains(double px,double py){return px>=x&&px<right&&py>=y&&py<bottom;}
    }
    public record Controls(Rect previous,Rect play,Rect next,Rect shuffle,Rect repeat){}
    public static Controls controls(int left,int right,int y){
        int cx=(left+right)/2,half=Math.min(74,Math.max(24,(right-left-28)/3)),primary=Math.min(29,Math.max(13,half/2-3));
        return new Controls(new Rect(cx-half,y,cx-primary-4,y+21),new Rect(cx-primary,y,cx+primary,y+21),new Rect(cx+primary+4,y,cx+half,y+21),new Rect(left+12,y,cx-half-5,y+21),new Rect(cx+half+5,y,right-12,y+21));
    }
    public static boolean secondaryDock(int panelHeight,boolean secondary){return secondary&&panelHeight>=242;}
    public static int bodyBottom(int panelBottom,int top,boolean secondary){return panelBottom-(secondaryDock(panelBottom-top,secondary)?46:0);}
    public static int dockTop(int panelBottom){return panelBottom-46;}
    public static int volumeStart(int left,int right){return left+Math.min(78,Math.max(51,(right-left)/4));}
    public static int volumeEnd(int right){return right-49;}
    public static int rowShift(int from,int to,int index){return from<to&&index>from&&index<=to?-30:to<from&&index>=to&&index<from?30:0;}
}
