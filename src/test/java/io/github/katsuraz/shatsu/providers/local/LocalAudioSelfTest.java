package io.github.katsuraz.shatsu.providers.local;
import javax.sound.sampled.*;
import java.io.*;
import java.nio.file.*;
public final class LocalAudioSelfTest {
    private static int peak(byte[] data){int peak=0;for(int i=0;i<data.length;i+=2)peak=Math.max(peak,Math.abs((short)((data[i]&255)|(data[i+1]<<8))));return peak;}
    public static void main(String[] args)throws Exception{
        Path folder=Files.createTempDirectory("shatsu-local-test");Path file=folder.resolve("Test.wav");try{
            var format=new AudioFormat(16000,16,1,true,false);byte[] pcm=new byte[3200];
            try(var in=new AudioInputStream(new ByteArrayInputStream(pcm),format,1600)){AudioSystem.write(in,AudioFileFormat.Type.WAVE,file.toFile());}
            Files.writeString(folder.resolve("ignore.txt"),"ignore");var songs=LocalAudio.scan(folder);if(songs.size()!=1||!songs.getFirst().title().equals("Test"))throw new AssertionError("scan");
            Path lrc=folder.resolve("Test.lrc");Files.writeString(lrc,"[00:00.00]Test");try{if(!lrc.equals(LocalAudio.lyricFile(folder,songs.getFirst().id()))||LocalAudio.lyricFile(folder,"../Test")!=null)throw new AssertionError("Local lyric lookup");}finally{Files.deleteIfExists(lrc);}
            var data=LocalAudio.decode(songs.getFirst());if(data.pcm().length!=3200||data.format().getSampleRate()!=16000)throw new AssertionError("PCM decode");
        }finally{Files.deleteIfExists(file);Files.deleteIfExists(folder.resolve("ignore.txt"));Files.deleteIfExists(folder);}
        if(args.length>0){Path fixtures=Path.of(args[0]);for(String ext:new String[]{"mp3","flac","ogg"}){Path audio=fixtures.resolve("tone."+ext);if(!Files.isRegularFile(audio))throw new AssertionError("Missing codec fixture "+ext);var data=LocalAudio.decode(new LocalAudio.Song(audio,"Tone",ext));if(data.pcm().length<1000||data.format().getChannels()!=1)throw new AssertionError("Codec decode "+ext);boolean audible=false;for(byte value:data.pcm())if(value!=0){audible=true;break;}if(!audible)throw new AssertionError("Silent codec output "+ext);System.out.println("Decoded "+ext+" "+data.pcm().length+" bytes");}}
        var f=new AudioFormat(16000,16,2,true,false);byte[] tone=new byte[16000*4];for(int i=0;i<16000;i++){int v=(int)(1000*Math.sin(i*2*Math.PI*80/16000));tone[i*4]=(byte)v;tone[i*4+1]=(byte)(v>>8);}
        byte[] unchanged=tone.clone();LocalEqualizer.apply(new LocalAudio.Decoded(f,unchanged),LocalEqualizer.DEFAULT);if(!java.util.Arrays.equals(tone,unchanged))throw new AssertionError("flat bypass");
        byte[] boosted=tone.clone();LocalEqualizer.apply(new LocalAudio.Decoded(f,boosted),new LocalEqualizer.Options(LocalEqualizer.Preset.BASS,false));if(peak(boosted)<=peak(tone)*1.4)throw new AssertionError("bass boost");
        byte[] normalized=tone.clone();LocalEqualizer.apply(new LocalAudio.Decoded(f,normalized),new LocalEqualizer.Options(LocalEqualizer.Preset.FLAT,true));if(peak(normalized)<=peak(tone)||peak(normalized)>32000)throw new AssertionError("normalize");
        for(int i=2;i<boosted.length;i+=4)if(boosted[i]!=0||boosted[i+1]!=0)throw new AssertionError("channel isolation");
        byte[] high=new byte[16000*4];for(int i=0;i<16000;i++){int v=(int)(10000*Math.sin(i*2*Math.PI*5000/16000));high[i*4]=(byte)v;high[i*4+1]=(byte)(v>>8);}
        byte[] dry=new byte[high.length],wet=new byte[high.length];var open=new LocalEnvironment(f,100);var water=new LocalEnvironment(f,100);var dryMix=new io.github.katsuraz.shatsu.audio.AcousticProfile.Mix(20000,0);var waterMix=new io.github.katsuraz.shatsu.audio.AcousticProfile.Mix(600,.1);
        for(int i=0;i<high.length;i+=640){byte[] a=new byte[640],b=new byte[640];open.render(high,i,a,640,dryMix,100);water.render(high,i,b,640,waterMix,100);System.arraycopy(a,0,dry,i,640);System.arraycopy(b,0,wet,i,640);}
        if(!java.util.Arrays.equals(high,dry)||peak(java.util.Arrays.copyOfRange(wet,32000,wet.length))>=peak(dry)*.5)throw new AssertionError("live underwater response");
        for(int i=2;i<wet.length;i+=4)if(wet[i]!=0||wet[i+1]!=0)throw new AssertionError("live stereo isolation");
        byte[] a={0,64,0,64,0,64}, b={0,0,0,0,0,0}, blend=new byte[6];
        LocalTransition.mix(a,0,b,0,blend,6,2,0,3);
        if(!java.util.Arrays.equals(blend,new byte[]{0,64,0,32,0,0}))throw new AssertionError("Crossfade endpoints");
        if(LocalTransition.overlap(48000,48000,96000,4,1000)!=47999)throw new AssertionError("Short incoming track reserve");
        if(LocalTransition.overlap(48000,96000,10,4,1000)!=10)throw new AssertionError("Late prefetch bound");
        if(LocalTransition.overlap(48000,96000,96000,4,0)!=0)throw new AssertionError("Gapless overlap");
        byte[] stereo={0,64,0,0,0,64,0,0,0,64,0,0}, stereoIn={0,0,0,64,0,0,0,64,0,0,0,64}, stereoMix=new byte[12];
        LocalTransition.mix(stereo,0,stereoIn,0,stereoMix,12,4,0,3);
        if(!java.util.Arrays.equals(stereoMix,new byte[]{0,64,0,0,0,32,0,32,0,0,0,64}))throw new AssertionError("Frame-aligned stereo fade");
        Path listsDir=Files.createTempDirectory("shatsu-local-playlists");Path lists=listsDir.resolve("playlists.txt");try{
            String id1=java.util.UUID.randomUUID().toString(),id2=java.util.UUID.randomUUID().toString();
            LocalPlaylists.create(lists,"Road trip");LocalPlaylists.create(lists,"Favorites");
            LocalPlaylists.toggle(lists,"Road trip",id2);LocalPlaylists.toggle(lists,"Road trip",id1);
            var saved=LocalPlaylists.read(lists);
            if(saved.size()!=2||!saved.getFirst().ids().equals(java.util.List.of(id2,id1)))throw new AssertionError("Playlist persistence/order");
            var song1=new LocalAudio.Song(listsDir.resolve("one.wav"),"One",id1);
            var song2=new LocalAudio.Song(listsDir.resolve("two.wav"),"Two",id2);
            if(!LocalPlaylists.resolve(saved.getFirst(),java.util.List.of(song1,song2)).equals(java.util.List.of(song2,song1)))throw new AssertionError("Playlist playback order");
            if(!LocalPlaylists.resolve(saved.getFirst(),java.util.List.of(song1)).equals(java.util.List.of(song1)))throw new AssertionError("Missing song handling");
            LocalPlaylists.rename(lists,"Road trip","Night drive");
            if(!LocalPlaylists.read(lists).getFirst().name().equals("Night drive"))throw new AssertionError("Rename");
            try{LocalPlaylists.rename(lists,"Night drive","favorites");throw new AssertionError("Duplicate names");}catch(IOException expected){}
            LocalPlaylists.move(lists,"Night drive",java.util.List.of(id2,id1),id2,id1);
            if(!LocalPlaylists.read(lists).getFirst().ids().equals(java.util.List.of(id1,id2)))throw new AssertionError("Reorder");
            try{LocalPlaylists.move(lists,"Night drive",java.util.List.of(id2,id1),id1,id2);throw new AssertionError("Stale move");}catch(IOException expected){}
            LocalPlaylists.toggle(lists,"Night drive",id2);if(!LocalPlaylists.read(lists).getFirst().ids().equals(java.util.List.of(id1)))throw new AssertionError("Remove membership");
            LocalPlaylists.delete(lists,"Favorites");if(LocalPlaylists.read(lists).size()!=1)throw new AssertionError("Delete playlist");
            Files.writeString(lists,"broken");try{LocalPlaylists.create(lists,"Another");throw new AssertionError("Corrupt store must reject edits");}catch(IOException expected){}
            if(!Files.readString(lists).equals("broken"))throw new AssertionError("Corrupt store preservation");
        }finally{Files.deleteIfExists(lists);Files.deleteIfExists(listsDir);}
        Path prefsDir=Files.createTempDirectory("shatsu-local-prefs");Path prefs=prefsDir.resolve("prefs.txt");try{
            if(!LocalPreferences.read(prefs).equals(LocalPreferences.DEFAULT))throw new AssertionError("Preferences defaults");
            Files.writeString(prefs,"SHATSU_LOCAL_PREFS_1\nBASS\ntrue\n4000\nfalse\n");
            var old=LocalPreferences.read(prefs);if(old.shuffle()||old.repeat()!=LocalQueue.Repeat.OFF||old.crossfadeMs()!=4000||old.effects().preset()!=LocalEqualizer.Preset.BASS)throw new AssertionError("V1 preference migration");
            var values=new LocalPreferences.Values(new LocalEqualizer.Options(LocalEqualizer.Preset.WARM,true),6000,false,true,LocalQueue.Repeat.ALL);
            LocalPreferences.save(prefs,values).get(3,java.util.concurrent.TimeUnit.SECONDS);
            if(!LocalPreferences.load(prefs).get(3,java.util.concurrent.TimeUnit.SECONDS).equals(values))throw new AssertionError("Preferences roundtrip");
            Files.writeString(prefs,"broken");try{LocalPreferences.write(prefs,values);throw new AssertionError("Corrupt preferences overwritten");}catch(IOException expected){}
            if(!Files.readString(prefs).equals("broken"))throw new AssertionError("Corrupt preferences preservation");
        }finally{Files.deleteIfExists(prefs);Files.deleteIfExists(prefsDir);}
        var shuffled=LocalQueue.order(java.util.List.of(1,2,3,4),2,true,new java.util.Random(1));
        if(shuffled.getFirst()!=3||new java.util.HashSet<>(shuffled).size()!=4)throw new AssertionError("Shuffle preserves selected song and membership");
        if(!LocalQueue.candidates(4,2,true,LocalQueue.Repeat.ALL).equals(java.util.List.of(3,0,1,2)))throw new AssertionError("Repeat all bounded wrap");
        if(!LocalQueue.candidates(4,2,true,LocalQueue.Repeat.OFF).equals(java.util.List.of(3)))throw new AssertionError("Finite queue");
        if(!LocalQueue.candidates(4,2,true,LocalQueue.Repeat.ONE).equals(java.util.List.of(2)))throw new AssertionError("Repeat one");
        if(!LocalQueue.candidates(1,0,false,LocalQueue.Repeat.OFF).isEmpty())throw new AssertionError("Single song");
        var meter=new PcmSpectrum(48000,1);byte[] spectrumTone=new byte[2048];for(int i=0;i<1024;i++){int v=(int)(16000*Math.sin(2*Math.PI*1000*i/48000));spectrumTone[2*i]=(byte)v;spectrumTone[2*i+1]=(byte)(v>>8);}meter.accept(spectrumTone,spectrumTone.length);float[] bands=meter.take();if(bands==null||bands.length!=12)throw new AssertionError("Measured PCM spectrum");int max=0;for(int i=1;i<12;i++)if(bands[i]>bands[max])max=i;if(max!=6||bands[max]<.7f)throw new AssertionError("Frequency discrimination");
        meter.reset();meter.accept(new byte[2048],2048);for(float value:meter.take())if(value!=0)throw new AssertionError("Silence must not animate");
        var profile=new io.github.katsuraz.shatsu.audio.AcousticProfile();String localId="12345678-1234-1234-1234-123456789abc";profile.observeLocalSpectrum(localId,bands,1000);profile.clearSpectrum();if(profile.spectrum(localId,1001)==null||profile.spectrum(localId,2_000_000_000L)!=null)throw new AssertionError("Separate local and browser spectrum freshness");profile.clearLocalSpectrum(localId);if(profile.spectrum(localId,1001)!=null)throw new AssertionError("Clear local spectrum");
        System.out.println("LocalAudioSelfTest passed");
    }
}
