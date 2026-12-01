package io.github.katsuraz.shatsu.core;

import io.github.katsuraz.shatsu.artwork.AlbumPalette;
import io.github.katsuraz.shatsu.artwork.AlbumThemeState;

/** Pure geometry and album lifecycle regression checks; no game or network. */
public final class AlbumExperienceSelfTest {
    private static int checks;
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);checks++;}
    public static void main(String[] args){
        var state=new AlbumThemeState();
        var a=new AlbumThemeState.Key(1,"youtube_music","a","https://i.ytimg.com/a");
        var b=new AlbumThemeState.Key(2,"youtube_music","b","https://i.ytimg.com/b");
        var noArt=new AlbumThemeState.Key(3,"local_audio","c","");
        var red=new AlbumPalette(0xff301010,0xff402020,0xffffa0a0);
        var blue=new AlbumPalette(0xff102030,0xff203040,0xff90ccff);
        state.track(a,100);
        check(state.palette(100)==null,"initial fallback");
        check(state.accept(a,red)&&state.palette(100)==red,"current confirmed palette");
        check(!state.track(a,900)&&state.palette(900)==red,"unchanged track retains palette");
        state.track(b,1000);
        check(state.palette(1001)==red,"brief previous palette while loading");
        check(!state.accept(a,red),"reject stale artwork");
        check(state.palette(1000+AlbumThemeState.GRACE_NANOS)==null,"loading grace expires");
        check(state.accept(b,blue)&&state.palette(1000+AlbumThemeState.GRACE_NANOS)==blue,"late current art accepted");
        state.track(noArt,2000+AlbumThemeState.GRACE_NANOS);
        check(state.palette(2000+AlbumThemeState.GRACE_NANOS)==null&&!state.accept(noArt,blue),"no art clears immediately");
        state.track(a,3000+AlbumThemeState.GRACE_NANOS);state.accept(a,red);
        state.track(null,4000+AlbumThemeState.GRACE_NANOS);
        check(state.palette(Long.MAX_VALUE)==null&&!state.accept(a,red),"disconnect invalidates palette");
        state.track(a,0);state.accept(a,red);state.track(b,1);state.track(new AlbumThemeState.Key(4,"youtube_music","d","https://i.ytimg.com/d"),2);
        check(state.palette(2)==null,"rapid skips do not extend stale grace");
        for(int w:new int[]{230,339,399,439,440,464,600,900}){
            for(int h:new int[]{80,114,115,150,210,300}){
                var split=PlayerLayout.playerSplit(10,10+w,30,30+h);
                if(w<440||h<115){check(split==null,"narrow fallback");continue;}
                check(split!=null,"wide layout");
                var aRect=split.artwork();var t=split.track();var d=split.details();
                check(aRect.x()>=t.x()&&aRect.right()<=t.right()&&aRect.bottom()<split.titleY(),"art inside track panel");
                check(split.titleY()+33<=split.action().y(),"track status does not overlap action");
                check(t.right()<d.x()&&d.right()==10+w&&d.bottom()==30+h,"panels do not overlap");
                for(int i=0;i<3;i++){
                    var tab=split.tab(i);check(tab.x()>=d.x()&&tab.right()<=d.right()&&tab.bottom()<d.y()+26,"tabs inside panel");
                    if(i>0)check(split.tab(i-1).right()<=tab.x(),"tabs do not overlap");
                }
                for(int mode=0;mode<3;mode++){
                    var lyric=split.lyrics(mode);var q=split.queue(mode);
                    if(lyric!=null)check(lyric.y()>=d.y()+24&&lyric.bottom()<=d.bottom(),"lyric bounds");
                    if(q!=null){check(q.y()>=d.y()+24&&q.bottom()<=d.bottom(),"queue bounds");
                        for(int row=0;row<PlayerLayout.previewRows(q);row++){
                            var hit=PlayerLayout.previewRow(q,row);check(hit.bottom()<=q.bottom()&&hit.contains(hit.x(),hit.y())&&!hit.contains(hit.right(),hit.y()),"row bounds and hit test");
                        }}
                    if(lyric!=null&&q!=null)check(lyric.bottom()<=q.y(),"split regions");
                }
            }
        }
        System.out.println("Album experience checks: "+checks);
    }
}
