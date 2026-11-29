package io.github.katsuraz.shatsu.core;
import io.github.katsuraz.shatsu.settings.LocalState;
import java.nio.file.Path;
import java.util.List;
public final class QueueMemory implements AutoCloseable {
    private final LocalState<PlaylistSequence.Saved> state;
    private long next;
    public QueueMemory(Path path){state=new LocalState<>(path,PlaylistSequence.Saved.class,PlaylistSequence.Saved::valid,2*1024*1024);}
    public PlaylistSequence.Saved saved(){return state.value();}
    public boolean available(){var s=saved();return s!=null&&!s.order().isEmpty();}
    public void observe(PlaylistSequence sequence,long now){
        if(now<next||!state.ready())return;
        next=now+2_000_000_000L;
        capture(sequence);
    }
    public void capture(PlaylistSequence sequence){if(sequence.view().active()&&!sequence.view().order().isEmpty())state.put(sequence.saved());}
    public void clear(){state.put(new PlaylistSequence.Saved("",List.of(),-1,false,PlaylistSequence.Repeat.OFF,0));}
    public boolean restore(PlaylistSequence sequence,ListeningStats stats,long now){
        var s=saved();if(s==null||s.order().isEmpty()||!sequence.restore(s))return false;
        var t=s.order().get(s.index());if(s.position()>0&&s.position()<t.durationMs())stats.armResume(new ListeningStats.Resume(t,s.position()),now);
        return true;
    }
    @Override public void close(){state.close();}
}
