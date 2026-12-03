package io.github.katsuraz.shatsu.core;

import java.util.List;
import java.util.Set;
import static io.github.katsuraz.shatsu.core.PlaybackModel.*;

public final class VolumeSelfTest {
    private static int checks;
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);checks++;}
    private static Snapshot snapshot(long generation,String provider,String id,int volume){
        return new Snapshot(generation,1,new Track(provider,id,id,"",120_000),"1",Status.PLAYING,0,volume,0,List.of(),"",Set.of(Capability.VOLUME),0);
    }
    public static void main(String[] args){
        var slider=new VolumeSlider();
        check(VolumeSlider.percent(80,20,60)==100&&VolumeSlider.percent(0,20,60)==0&&VolumeSlider.percent(40,20,60)==50,"slider clamp");
        slider.animate(20,false,.016);slider.begin(1,80);slider.animate(20,true,.016);
        check(slider.display()>20&&slider.display()<80&&slider.shown(20)==80,"smooth preview");
        slider.drag(0);slider.release();check(!slider.dragging()&&slider.shown(20)==0,"release");
        slider.cancel();check(!slider.previewing()&&slider.shown(20)==20,"cancel");

        var memory=new TrackVolumeMemory();
        memory.seed(42);
        memory.observe(snapshot(1,"youtube_music","track-a",42),1);
        check(memory.preferred()==42&&!memory.restoring(),"initial preference");
        memory.observe(snapshot(1,"youtube_music","track-a",27),2);
        check(memory.preferred()==27&&!memory.restoring(),"same-track volume adjustment");
        memory.observe(snapshot(1,"youtube_music","track-b",100),3);
        check(memory.preferred()==27&&memory.target("track-b",Status.PLAYING,3)==27,"new track restores prior volume");
        check(memory.target("track-b",Status.PAUSED,3)==27,"paused player can restore volume");
        memory.attempted(3);
        check(memory.target("track-b",Status.PLAYING,4)==-1,"restore retry is rate limited");
        memory.observe(snapshot(1,"youtube_music","track-b",27),5);
        check(!memory.restoring()&&memory.preferred()==27,"confirmed restore clears pending target");

        memory.observe(snapshot(1,"youtube_music","track-c",100),6);
        check(memory.target("track-c",Status.PLAYING,6)==27,"next track keeps same preference");
        memory.observe(snapshot(2,"youtube_music","track-c",100),7);
        check(memory.target("track-c",Status.PLAYING,7)==27,"same track in a new browser generation restores volume");
        memory.observe(snapshot(2,"youtube_music","track-c",31),8);
        check(memory.preferred()==31&&!memory.restoring(),"manual adjustment can replace pending restore");
        memory.observe(snapshot(2,"youtube_music","track-d",100),9);
        check(memory.target("track-d",Status.PLAYING,9)==31,"new track uses latest adjustment");

        var retries=new TrackVolumeMemory();
        retries.seed(18);
        retries.observe(snapshot(1,"youtube_music","first",18),10);
        retries.observe(snapshot(1,"youtube_music","second",100),11);
        long now=11;
        for(int i=0;i<8;i++){
            check(retries.target("second",Status.PLAYING,now)==18,"restore attempt "+i);
            retries.attempted(now);
            now+=1_200_000_000L;
        }
        check(retries.target("second",Status.PLAYING,now)==-1&&retries.preferred()==18&&retries.restoring(),"bounded retries retain preference");
        retries.observe(snapshot(1,"youtube_music","third",100),now+1);
        check(retries.target("third",Status.PLAYING,now+1)==18,"later track gets a fresh restore window");

        var local=new TrackVolumeMemory();
        local.seed(55);
        local.observe(snapshot(1,"local_audio","local-a",100),20);
        check(local.preferred()==55&&!local.restoring(),"local audio volume remains independent");
        System.out.println("Shatsu volume self-test: "+checks+" assertions passed");
    }
}
