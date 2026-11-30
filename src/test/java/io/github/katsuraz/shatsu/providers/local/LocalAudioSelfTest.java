package io.github.katsuraz.shatsu.providers.local;
import javax.sound.sampled.*;
import java.io.*;
import java.nio.file.*;
public final class LocalAudioSelfTest {
    public static void main(String[] args)throws Exception{
        Path folder=Files.createTempDirectory("shatsu-local-test");Path file=folder.resolve("Test.wav");try{
            var format=new AudioFormat(16000,16,1,true,false);byte[] pcm=new byte[3200];
            try(var in=new AudioInputStream(new ByteArrayInputStream(pcm),format,1600)){AudioSystem.write(in,AudioFileFormat.Type.WAVE,file.toFile());}
            Files.writeString(folder.resolve("ignore.txt"),"ignore");var songs=LocalAudio.scan(folder);if(songs.size()!=1||!songs.getFirst().title().equals("Test"))throw new AssertionError("scan");
            Path lrc=folder.resolve("Test.lrc");Files.writeString(lrc,"[00:00.00]Test");try{if(!lrc.equals(LocalAudio.lyricFile(folder,songs.getFirst().id()))||LocalAudio.lyricFile(folder,"../Test")!=null)throw new AssertionError("Local lyric lookup");}finally{Files.deleteIfExists(lrc);}
            var data=LocalAudio.decode(songs.getFirst());if(data.pcm().length!=3200||data.format().getSampleRate()!=16000)throw new AssertionError("PCM decode");
        }finally{Files.deleteIfExists(file);Files.deleteIfExists(folder.resolve("ignore.txt"));Files.deleteIfExists(folder);}
        if(args.length>0){Path fixtures=Path.of(args[0]);for(String ext:new String[]{"mp3","flac","ogg"}){Path audio=fixtures.resolve("tone."+ext);if(!Files.isRegularFile(audio))throw new AssertionError("Missing codec fixture "+ext);var data=LocalAudio.decode(new LocalAudio.Song(audio,"Tone",ext));if(data.pcm().length<1000||data.format().getChannels()!=1)throw new AssertionError("Codec decode "+ext);boolean audible=false;for(byte value:data.pcm())if(value!=0){audible=true;break;}if(!audible)throw new AssertionError("Silent codec output "+ext);System.out.println("Decoded "+ext+" "+data.pcm().length+" bytes");}}
        System.out.println("LocalAudioSelfTest passed");
    }
}
