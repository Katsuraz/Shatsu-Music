package io.github.katsuraz.shatsu.core;

import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;
import static io.github.katsuraz.shatsu.core.PlaybackModel.*;
import static io.github.katsuraz.shatsu.core.PlaybackCoordinator.Outcome.*;

public final class CoreSelfTest {
    private static int checks;
    private static final Track A = new Track("yt", "a", "A", "", 200_000);
    private static final Track B = new Track("yt", "b", "B", "", 100_000);
    private static final List<QueueEntry> Q = List.of(new QueueEntry("b1", B), new QueueEntry("b2", B));
    private static Snapshot s(long g, long seq, Track track, String occurrence, Status status,
                              long position, long revision, String entry, long evidence) {
        return new Snapshot(g,seq,track,occurrence,status,position,50,revision,Q,entry,
                Set.of(Capability.PLAY,Capability.PAUSE,Capability.NEXT,Capability.SEEK,
                        Capability.SELECT_QUEUE),evidence);
    }
    private static void check(boolean v, String message) {
        if (!v) throw new AssertionError(message);
        checks++;
    }
    public static void main(String[] args) {
        var acoustics=new io.github.katsuraz.shatsu.audio.AcousticProfile();
        check(io.github.katsuraz.shatsu.audio.AcousticProfile.classifyEnvironment(false,true,false)
            ==io.github.katsuraz.shatsu.audio.AcousticProfile.Environment.OPEN,"open sky stays acoustically open");
        check(io.github.katsuraz.shatsu.audio.AcousticProfile.classifyEnvironment(false,true,true)
            ==io.github.katsuraz.shatsu.audio.AcousticProfile.Environment.CANOPY,"tree canopy is partial shelter even with visible sky");
        check(io.github.katsuraz.shatsu.audio.AcousticProfile.classifyEnvironment(false,false,true)
            ==io.github.katsuraz.shatsu.audio.AcousticProfile.Environment.CANOPY,"dense leaf canopy is distinct from a solid ceiling");
        check(io.github.katsuraz.shatsu.audio.AcousticProfile.classifyEnvironment(false,false,false)
            ==io.github.katsuraz.shatsu.audio.AcousticProfile.Environment.SHELTERED,"solid overhead enclosure stays sheltered");
        check(io.github.katsuraz.shatsu.audio.AcousticProfile.classifyEnvironment(true,false,true)
            ==io.github.katsuraz.shatsu.audio.AcousticProfile.Environment.UNDERWATER,"underwater takes priority over canopy");
        acoustics.set(io.github.katsuraz.shatsu.audio.AcousticProfile.Preset.BALANCED);
        acoustics.worldActive(true);
        acoustics.environment(io.github.katsuraz.shatsu.audio.AcousticProfile.Environment.OPEN);
        var openPhysics=acoustics.effectivePhysics();
        acoustics.environment(io.github.katsuraz.shatsu.audio.AcousticProfile.Environment.CANOPY);
        var canopyPhysics=acoustics.effectivePhysics();
        var canopyMix=acoustics.mix();
        acoustics.environment(io.github.katsuraz.shatsu.audio.AcousticProfile.Environment.SHELTERED);
        var housePhysics=acoustics.effectivePhysics();
        var houseMix=acoustics.mix();
        check(canopyPhysics.coefficients()[0]>openPhysics.coefficients()[0]
            &&canopyPhysics.coefficients()[0]<housePhysics.coefficients()[0],"canopy fallback adds less reflection than an enclosed room");
        check(canopyPhysics.coefficients()[8]>housePhysics.coefficients()[8],"canopy fallback preserves more direct sound than a house");
        check(canopyMix.wet()>0&&canopyMix.wet()<houseMix.wet()
            &&canopyMix.cutoff()>houseMix.cutoff(),"canopy fallback is subtly filtered with less reverb than a house");
        check(SettingsStudio.toggleSetting(231)&&SettingsStudio.toggleSetting(232)&&SettingsStudio.toggleSetting(233)&&SettingsStudio.toggleSetting(234)&&SettingsStudio.toggleSetting(235)&&SettingsStudio.toggleSetting(236),"all Album Sync surface preferences render as switches");
        check(!SettingsStudio.toggleSetting(227)&&!SettingsStudio.toggleSetting(228)&&!SettingsStudio.toggleSetting(230),"Album Sync reset and RGB controls are not switches");
        check(java.util.Arrays.equals(SettingsStudio.albumSyncSearchRows(),java.util.stream.IntStream.rangeClosed(220,236).toArray()),"settings search index includes every Album Sync source, reset, RGB and surface control");
        check(SettingsStudio.categoryLabel(2,true).equals("Play")&&SettingsStudio.categoryLabel(4,true).equals("More"),"compact settings categories stay readable at narrow widths");
        check(SettingsStudio.subtabLabel(10,true).equals("MC UI")&&SettingsStudio.subtabLabel(9,true).equals("Profile"),"long settings subtabs use compact labels");
        check(SettingsStudio.categoryLabel(2,false).equals("Playback")&&SettingsStudio.subtabLabel(10,false).equals("Minecraft UI"),"wide settings labels retain their full names");
        check(io.github.katsuraz.shatsu.audio.AcousticProfile.classifyEnvironment(false,true,false)
            ==io.github.katsuraz.shatsu.audio.AcousticProfile.Environment.OPEN,"open sky remains dry");
        check(io.github.katsuraz.shatsu.audio.AcousticProfile.classifyEnvironment(false,false,true)
            ==io.github.katsuraz.shatsu.audio.AcousticProfile.Environment.CANOPY,"tree canopy is partial shelter, not an indoor room");
        check(io.github.katsuraz.shatsu.audio.AcousticProfile.classifyEnvironment(false,false,false)
            ==io.github.katsuraz.shatsu.audio.AcousticProfile.Environment.SHELTERED,"solid roof is sheltered");
        check(io.github.katsuraz.shatsu.audio.AcousticProfile.classifyEnvironment(true,true,true)
            ==io.github.katsuraz.shatsu.audio.AcousticProfile.Environment.UNDERWATER,"underwater takes precedence");
        AtomicLong clock = new AtomicLong();
        PlaybackCoordinator c = new PlaybackCoordinator(clock::get, Duration.ofSeconds(8));
        long g = c.beginSession("yt");
        check(c.submit(Command.simple(Capability.PLAY)).isEmpty(),"not ready");
        check(c.observe(s(g,1,A,"a1",Status.PLAYING,1000,1,"",0)),"first state");
        clock.set(1_000_000_000L);
        check(c.view().estimatedPositionMs()==2000,"monotonic clock");
        clock.set(5_000_000_000L);
        check(c.view().estimatedPositionMs()==4000,"bounded extrapolation");
        check(!c.observe(s(g,1,B,"b1",Status.PLAYING,0,1,"b1",0)),"duplicate state");
        check(c.submit(Command.simple(Capability.VOLUME)).isEmpty(),"unsupported control");
        Ticket next = c.submit(Command.simple(Capability.NEXT)).orElseThrow();
        check(c.view().result().outcome()==PENDING,"submission is not success");
        check(c.submit(Command.simple(Capability.NEXT)).isEmpty(),"prevent command flood");
        check(c.observe(s(g,2,A,"a1",Status.PLAYING,5000,1,"",next.id())),"same track");
        check(c.view().result().outcome()==PENDING,"no false next confirmation");
        check(c.observe(s(g,3,B,"b1",Status.PLAYING,0,1,"b1",0)),"untagged change");
        check(c.view().result().outcome()==PENDING,"no false causal acknowledgement");
        check(c.observe(s(g,4,B,"b1",Status.PLAYING,100,1,"b1",next.id())),"verified change");
        check(c.view().result().outcome()==CONFIRMED,"next confirmed");
        c.dispatchFailed(next);
        check(c.view().result().outcome()==CONFIRMED,"late failure ignored");
        check(c.submit(Command.select("b2",0)).isEmpty(),"stale queue revision");
        Ticket q = c.submit(Command.select("b2",1)).orElseThrow();
        c.observe(s(g,5,B,"b1",Status.PLAYING,1000,1,"b1",q.id()));
        check(c.view().result().outcome()==PENDING,"wrong duplicate queue occurrence");
        c.observe(s(g,6,B,"b2",Status.PLAYING,0,1,"b2",q.id()));
        check(c.view().result().outcome()==CONFIRMED,"exact queue occurrence");
        check(c.submit(Command.seek(100001)).isEmpty(),"invalid seek");
        Ticket seek = c.submit(Command.seek(30000)).orElseThrow();
        c.observe(s(g,7,B,"b2",Status.PAUSED,30000,1,"b2",seek.id()));
        check(c.view().result().outcome()==CONFIRMED,"seek confirmed");
        clock.set(6_000_000_000L);
        check(c.view().estimatedPositionMs()==30000,"paused clock");
        Ticket play = c.submit(Command.simple(Capability.PLAY)).orElseThrow();
        clock.set(14_000_000_000L);
        check(c.view().result().outcome()==TIMED_OUT,"bounded command timeout");
        c.observe(s(g,8,B,"b2",Status.PLAYING,30000,1,"b2",play.id()));
        check(c.view().result().outcome()==TIMED_OUT,"late observation not success");
        Ticket pause = c.submit(Command.simple(Capability.PAUSE)).orElseThrow();
        c.dispatchFailed(pause);
        check(c.view().result().outcome()==FAILED,"dispatch failure");
        c.submit(Command.simple(Capability.PAUSE)).orElseThrow();
        long g2 = c.beginSession("yt");
        check(c.view().result().outcome()==CANCELLED,"session cancellation");
        check(!c.observe(s(g,9,B,"b2",Status.PAUSED,0,1,"b2",pause.id())),"old session rejected");
        check(c.observe(s(g2,0,A,"a2",Status.PAUSED,0,2,"",0)),"new session accepted");
        check(!c.observe(s(g2,1,A,"a2",Status.PAUSED,0,1,"",0)),"stale queue rejected");
        Ticket pausedNext=c.submit(Command.simple(Capability.NEXT)).orElseThrow();
        c.observe(s(g2,1,B,"b3",Status.PAUSED,0,2,"b1",pausedNext.id()));
        check(c.view().result().outcome()==CONFIRMED,"paused skip confirmed");
        check(TrackNavigation.toggleCapability(s(g2,1,B,"b3",Status.PLAYING,0,2,"b1",0))==Capability.PAUSE,"playing toggle");
        check(TrackNavigation.toggleCapability(s(g2,1,B,"b3",Status.PAUSED,0,2,"b1",0))==Capability.PLAY,"paused toggle");
        check(TrackNavigation.seekPosition(200000,50,0,100)==100000&&TrackNavigation.seekPosition(200000,-5,0,100)==0&&TrackNavigation.seekPosition(200000,150,0,100)==200000,"bounded shared seek");
        var compact=PlayerLayout.compactTransport(400,100);check(TrackNavigation.at(compact,(compact.play().x()+compact.play().right())/2,110)==TrackNavigation.Action.PLAY_PAUSE,"shared compact transport action");check(TrackNavigation.at(compact,0,0)==null,"no invisible compact actions");
        check(TrackNavigation.ready(c.view()),"shared ready state");c.submit(Command.simple(Capability.PLAY)).orElseThrow();check(!TrackNavigation.ready(c.view()),"block pending transport");
        // Shared transport glyph masks stay centered, bounded, antialiased and mirrored.
        var playMask=TransportGeometry.glyph("play",0);
        var pauseMask=TransportGeometry.glyph("pause",1);
        var previousMask=TransportGeometry.glyph("previous",0);
        var nextMask=TransportGeometry.glyph("next",0);
        var shuffleMask=TransportGeometry.glyph("shuffle",0);
        var repeatMask=TransportGeometry.glyph("repeat",0);
        var repeatOneMask=TransportGeometry.glyph("repeat-one",0);
        var chevronLeft=TransportGeometry.glyph("chevron-left",0);
        var chevronRight=TransportGeometry.glyph("chevron-right",0);
        var musicSmall=TransportGeometry.glyph("music-note-small",0);
        var musicMedium=TransportGeometry.glyph("music-note-medium",0);
        var musicNote=TransportGeometry.glyph("music-note",0);
        var musicLarge=TransportGeometry.glyph("music-note-large",0);
        var musicNotesMedium=TransportGeometry.glyph("music-notes-medium",0);
        var musicNotes=TransportGeometry.glyph("music-notes",0);
        check(!playMask.isEmpty()&&!pauseMask.isEmpty()&&!previousMask.isEmpty()&&!nextMask.isEmpty(),"transport glyph masks exist");
        check(!shuffleMask.isEmpty()&&!repeatMask.isEmpty()&&!repeatOneMask.isEmpty(),"shuffle and repeat masks exist");
        check(!chevronLeft.isEmpty()&&!chevronRight.isEmpty(),"chevron masks exist");
        int playWidth=playMask.stream().mapToInt(TransportGeometry.Span::right).max().orElse(0)-playMask.stream().mapToInt(TransportGeometry.Span::left).min().orElse(0);
        int playHeight=playMask.stream().mapToInt(TransportGeometry.Span::y).max().orElse(0)-playMask.stream().mapToInt(TransportGeometry.Span::y).min().orElse(0)+1;
        int pauseWidth=pauseMask.stream().mapToInt(TransportGeometry.Span::right).max().orElse(0)-pauseMask.stream().mapToInt(TransportGeometry.Span::left).min().orElse(0);
        check(playWidth>=11&&playHeight>=11&&pauseWidth>=9,"primary transport glyphs use the larger music-app scale");
        var largePlay=TransportGeometry.primaryGlyph(0);
        var largePause=TransportGeometry.primaryGlyph(1);
        int largePlayWidth=largePlay.stream().mapToInt(TransportGeometry.Span::right).max().orElse(0)
            -largePlay.stream().mapToInt(TransportGeometry.Span::left).min().orElse(0);
        int largePlayHeight=largePlay.stream().mapToInt(TransportGeometry.Span::y).max().orElse(0)
            -largePlay.stream().mapToInt(TransportGeometry.Span::y).min().orElse(0)+1;
        check(largePlayWidth>=13&&largePlayHeight>=15,"primary play glyph is enlarged for music-app scale");
        check(largePause.stream().anyMatch(span->span.alpha()<255),"enlarged pause glyph retains antialiased edges");
        check(largePlay.stream().allMatch(span->span.left()>=-13&&span.right()<=13&&span.y()>=-13&&span.y()<13),
            "enlarged primary glyph stays within its centered mask");
        var favorite=TransportGeometry.glyph("favorite",0);
        var favoriteFilled=TransportGeometry.glyph("favorite-filled",0);
        var grip=TransportGeometry.glyph("grip",0);
        var close=TransportGeometry.glyph("close",0);
        var plus=TransportGeometry.glyph("plus",0);
        check(!favorite.isEmpty()&&!favoriteFilled.isEmpty()&&!grip.isEmpty()&&!close.isEmpty()&&!plus.isEmpty(),
                "library favorite, reorder, close and create glyph masks exist");
        check(!favorite.equals(favoriteFilled),"favorite outline and filled states are distinct");
        for(var mask:List.of(favorite,favoriteFilled,grip,close,plus)){
            boolean antialiased=false;
            for(var span:mask){
                check(span.left()>=-8&&span.right()<=8&&span.y()>=-8&&span.y()<8,
                        "library icon span stays within centered 16px canvas");
                check(span.left()<span.right()&&span.alpha()>0&&span.alpha()<=255,
                        "library icon span has valid coverage");
                antialiased|=span.alpha()<255;
            }
            check(antialiased,"library icon edges use antialiased coverage");
        }
        var musicMasks=List.of(musicSmall,musicMedium,musicNote,musicLarge,musicNotesMedium,musicNotes);
        check(musicMasks.stream().noneMatch(List::isEmpty),"music fallback masks exist at all UI sizes");
        check(!musicNote.equals(musicNotes)&&!musicMedium.equals(musicNotesMedium),"playlist double-note mask is distinct");
        check(!repeatMask.equals(repeatOneMask),"repeat-one adds a distinct center marker");
        for(var mask:List.of(playMask,pauseMask,previousMask,nextMask,shuffleMask,repeatMask,repeatOneMask,chevronLeft,chevronRight)){
            int lastY=Integer.MIN_VALUE,lastRight=Integer.MIN_VALUE;
            for(var span:mask){
                check(span.left()>=-10&&span.right()<=10&&span.y()>=-10&&span.y()<10,"transport span stays within centered 20px canvas");
                check(span.left()<span.right()&&span.alpha()>0&&span.alpha()<=255,"transport span has valid coverage");
                check(span.y()>lastY||span.y()==lastY&&span.left()>=lastRight,"transport spans are ordered and non-overlapping");
                if(span.y()!=lastY){lastY=span.y();lastRight=Integer.MIN_VALUE;}
                lastRight=span.right();
            }
        }
        check(TransportGeometry.glyph("play",0).equals(TransportGeometry.glyph("play",-1)),"play morph clamps low");
        check(TransportGeometry.glyph("pause",1).equals(TransportGeometry.glyph("pause",2)),"pause morph clamps high");
        check(TransportGeometry.glyph("play",Double.NaN).equals(TransportGeometry.glyph("play",0)),"non-finite morph is safe");
        check(TransportGeometry.glyph("unknown",0).isEmpty(),"unknown glyph is empty");
        var leftPixels=new java.util.HashSet<String>();for(var span:previousMask)for(int x=span.left();x<span.right();x++)leftPixels.add(x+":"+span.y()+":"+span.alpha());
        var rightPixels=new java.util.HashSet<String>();for(var span:nextMask)for(int x=span.left();x<span.right();x++)rightPixels.add((-x-1)+":"+span.y()+":"+span.alpha());
        check(leftPixels.equals(rightPixels),"previous and next glyphs mirror exactly");
        var leftChevronPixels=new java.util.HashSet<String>();for(var span:chevronLeft)for(int x=span.left();x<span.right();x++)leftChevronPixels.add(x+":"+span.y()+":"+span.alpha());
        var rightChevronPixels=new java.util.HashSet<String>();for(var span:chevronRight)for(int x=span.left();x<span.right();x++)rightChevronPixels.add((-x-1)+":"+span.y()+":"+span.alpha());
        check(leftChevronPixels.equals(rightChevronPixels),"left and right chevrons mirror exactly");
        check(shuffleMask.stream().anyMatch(span->span.alpha()<255),"shuffle edges use antialiased coverage");
        check(repeatMask.stream().anyMatch(span->span.alpha()<255),"repeat edges use antialiased coverage");
        check(chevronRight.stream().anyMatch(span->span.alpha()<255),"chevron edges use antialiased coverage");
        int[] musicRadii={4,6,8,12,6,8};
        for(int i=0;i<musicMasks.size();i++){
            var mask=musicMasks.get(i);int radius=musicRadii[i];boolean antialiased=false;
            for(var span:mask){
                check(span.left()>=-radius&&span.right()<=radius&&span.y()>=-radius&&span.y()<radius,"music mask stays within its requested size");
                check(span.left()<span.right()&&span.alpha()>0&&span.alpha()<=255,"music mask has valid coverage");
                antialiased|=span.alpha()<255;
            }
            check(antialiased,"music mask uses antialiased coverage");
        }
        for(int radius:new int[]{1,2,4,8,16,32}){
            var circle=TransportGeometry.circle(radius);check(!circle.isEmpty(),"circle mask exists at radius "+radius);
            for(var span:circle)check(span.left()>=-radius&&span.right()<=radius&&span.y()>=-radius&&span.y()<radius,"circle mask stays within requested radius");
        }
        check(TransportGeometry.circle(0).equals(TransportGeometry.circle(1)),"circle radius clamps low");
        check(TransportGeometry.circle(99).equals(TransportGeometry.circle(32)),"circle radius clamps high");
        System.out.println("Shatsu core self-test: " + checks + " assertions passed");
    }
}
