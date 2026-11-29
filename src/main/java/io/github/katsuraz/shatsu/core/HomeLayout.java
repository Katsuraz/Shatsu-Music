package io.github.katsuraz.shatsu.core;
public final class HomeLayout {
    private HomeLayout(){}
    public record Columns(PlayerLayout.Rect library,PlayerLayout.Rect feed,PlayerLayout.Rect playing){}
    public static Columns columns(int l,int r,int top,int bottom){return columns(l,r,top,bottom,false,false);}
    public static Columns columns(int l,int r,int top,int bottom,boolean libraryCollapsed,boolean playingCollapsed){int w=r-l,gap=5,side=libraryCollapsed?34:Math.max(98,Math.min(175,w*24/100)),detail=w>=480?(playingCollapsed?34:Math.min(170,w*25/100)):0;
        return new Columns(new PlayerLayout.Rect(l,top,l+side,bottom),new PlayerLayout.Rect(l+side+gap,top,r-(detail>0?detail+gap:0),bottom),detail>0?new PlayerLayout.Rect(r-detail,top,r,bottom):null);}
}
