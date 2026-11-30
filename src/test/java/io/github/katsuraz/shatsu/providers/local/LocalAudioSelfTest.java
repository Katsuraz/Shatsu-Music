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
            var data=LocalAudio.decode(songs.getFirst());if(data.pcm().length!=3200||data.format().getSampleRate()!=16000)throw new AssertionError("PCM decode");
        }finally{Files.deleteIfExists(file);Files.deleteIfExists(folder.resolve("ignore.txt"));Files.deleteIfExists(folder);}
        System.out.println("LocalAudioSelfTest passed");
    }
}
