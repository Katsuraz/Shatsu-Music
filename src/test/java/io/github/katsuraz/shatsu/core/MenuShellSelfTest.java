package io.github.katsuraz.shatsu.core;

import io.github.katsuraz.shatsu.lyrics.LyricsFit;
import static io.github.katsuraz.shatsu.core.MenuNavigation.Route.*;

/** Pure regression checks for the shared shell; no browser, game or external service. */
public final class MenuShellSelfTest {
    private static int checks;
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);checks++;}
    public static void main(String[] args){
        var nav=new MenuNavigation<String>();
        check(nav.route()==BROWSE&&!nav.canBack(),"initial route");
        check(nav.navigate(LIBRARY,"home scroll")&&nav.route()==LIBRARY,"one active route");
        check(!nav.navigate(LIBRARY,"duplicate")&&nav.depth()==1,"same route does not push history");
        check(nav.navigate(QUEUE,"playlist A")&&nav.navigate(PLAYER,"queue scroll"),"nested navigation");
        var previous=nav.back().orElseThrow();
        check(previous.route()==QUEUE&&previous.state().equals("queue scroll")&&nav.route()==QUEUE,"restore previous page state");
        check(nav.back().orElseThrow().state().equals("playlist A")&&nav.route()==LIBRARY,"restore library");
        check(nav.back().orElseThrow().state().equals("home scroll")&&nav.route()==BROWSE,"restore root");
        check(nav.back().isEmpty(),"back at root is safe");
        for(int i=0;i<100;i++)nav.navigate(i%2==0?AUDIO:PLAYER,"state"+i);
        check(nav.depth()==12,"bounded navigation history");
        try{nav.navigate(null,"bad");throw new AssertionError("null route accepted");}catch(NullPointerException expected){checks++;}
        for(int width:new int[]{30,180,230,320,399,400,600,900}){
            int l=11,r=l+width;
            for(int count:new int[]{4,7}){
                int last=l;
                for(int i=0;i<count;i++){
                    var rect=PlayerLayout.headerTab(l,r,5,count,i);
                    check(rect.x()>=last&&rect.right()<=r&&rect.y()==5&&rect.bottom()==24,"header non-overlap "+width);
                    if(rect.width()>0)check(rect.contains(rect.x(),5)&&!rect.contains(rect.right(),5),"half-open hit geometry");
                    last=rect.right();
                }
            }
        }
        for(int bg:new int[]{0xff17171c,0xffeeeeee,0xff6e7882,0xff281b3c}){
            var style=MenuStyle.of(bg,0xffb89be6,0xfff6effb);
            for(boolean selected:new boolean[]{false,true})for(float hover:new float[]{0,.5f,1,Float.NaN}){
                int surface=style.button(selected,true,hover);
                check(LyricsFit.contrast(style.buttonText(surface,true),surface)>=4.5,"button contrast");
                check((surface>>>24)==255,"opaque semantic surface");
            }
            check(style.button(false,true,0)!=style.button(false,true,1),"shared row hover feedback");
            check(style.button(true,true,0)!=style.button(false,true,0),"shared selected row state");
            int disabled=style.button(false,false,1);
            check(disabled==style.button(false,false,0),"disabled ignores hover");
        }
        var scroll=new ScrollList();scroll.restore(8.75);
        check(scroll.visual()==8.75&&scroll.visualFirst()==8,"fractional restore");
        scroll.animate(5,3,0);
        check(scroll.visual()==2&&scroll.first()==2,"clamp restored position to smaller data");
        scroll.restore(Double.NaN);check(scroll.visual()==0,"invalid scroll safe");
        System.out.println("Menu shell checks: "+checks);
    }
}
