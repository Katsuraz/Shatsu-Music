package io.github.katsuraz.shatsu.lyrics;
import io.github.katsuraz.shatsu.settings.LocalState;
import io.github.katsuraz.shatsu.core.PlaybackModel.Track;
import java.nio.file.Path;
import java.util.*;
/** Local bookmarks store the track and playback timestamp, not lyric text. */
public final class LyricBookmarks implements AutoCloseable {
    public record Mark(Track track,long position){}
    public record Data(List<Mark> marks){}
    private final LocalState<Data> store;
    public LyricBookmarks(Path path){store=new LocalState<>(path,Data.class,d->d!=null&&d.marks()!=null&&d.marks().size()<=128&&d.marks().stream().allMatch(LyricBookmarks::valid),262144);}
    private static boolean valid(Mark m){return m!=null&&m.track()!=null&&"youtube_music".equals(m.track().providerId())&&m.track().id().matches("[A-Za-z0-9_-]{11}")&&m.track().title().length()<=300&&m.track().artist().length()<=300&&m.track().artworkUrl().length()<=2048&&m.position()>=0&&m.position()<=86400000;}
    public List<Mark> all(){var d=store.value();return d==null?List.of():List.copyOf(d.marks());}
    public boolean ready(){return store.ready();}
    public boolean contains(Track t,long pos){return all().stream().anyMatch(m->m.track().id().equals(t.id())&&Math.abs(m.position()-pos)<500);}
    public boolean toggle(Track t,long pos){var mark=new Mark(t,pos);if(!valid(mark))return false;var list=new ArrayList<>(all());if(!list.removeIf(m->m.track().id().equals(t.id())&&Math.abs(m.position()-pos)<500)){list.add(0,mark);if(list.size()>128)list.removeLast();}return store.put(new Data(List.copyOf(list)));}
    @Override public void close(){store.close();}
}
