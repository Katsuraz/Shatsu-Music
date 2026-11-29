package io.github.katsuraz.shatsu.core;

/** One shared render/input geometry for settings, centered on wider menus. */
public record SettingsLayout(PlayerLayout.Rect area,PlayerLayout.Rect status,PlayerLayout.Rect preset,PlayerLayout.Rect route){
    public static SettingsLayout create(int left,int right,int top,int bottom){
        int width=Math.max(1,Math.min(380,right-left-28)),x=(left+right-width)/2,r=x+width,y=top+34;
        int control=Math.min(112,Math.max(65,width*34/100));
        return new SettingsLayout(new PlayerLayout.Rect(x,y,r,bottom-8),new PlayerLayout.Rect(r-62,y,r,y+17),
            new PlayerLayout.Rect(r-control-7,y+36,r-7,y+60),new PlayerLayout.Rect(r-control-7,y+76,r-7,y+100));
    }
}
