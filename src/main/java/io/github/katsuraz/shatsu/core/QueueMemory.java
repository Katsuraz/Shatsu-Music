package io.github.katsuraz.shatsu.core;
import io.github.katsuraz.shatsu.settings.LocalState;
import java.nio.file.Path;
import java.util.List;
public final class QueueMemory implements AutoCloseable {
    private final LocalState<PlaylistSequence.Saved> state;
    private final LocalState<PlaylistSequence.Modes> modes;
    private boolean modesLoaded;
    private long next;
    public QueueMemory(Path path){state=new LocalState<>(path,PlaylistSequence.Saved.class,PlaylistSequence.Saved::valid,2*1024*1024);modes=new LocalState<>(path.resolveSibling("playback-modes.json"),PlaylistSequence.Modes.class,PlaylistSequence.Modes::valid,4096);}
    public PlaylistSequence.Saved saved(){return state.value();}
    public boolean available(){var s=saved();return s!=null&&!s.order().isEmpty();}
    public void observe(PlaylistSequence sequence,long now){observe(sequence,null,now);}
    public void observe(PlaylistSequence sequence,PlaybackModel.Snapshot snapshot,long now){
        if(!modesLoaded&&modes.loaded()){modesLoaded=true;if(modes.value()!=null)sequence.restoreModes(modes.value());}if(modesLoaded)modes.put(sequence.modes());
        if(now<next||!state.ready())return;
        next=now+2_000_000_000L;
        capture(sequence,snapshot);
    }
    public void capture(PlaylistSequence sequence){capture(sequence,null);}
    public void capture(PlaylistSequence sequence,PlaybackModel.Snapshot s){if(modesLoaded)modes.put(sequence.modes());if(sequence.view().active()&&!sequence.view().order().isEmpty()){state.put(sequence.saved());return;}if(s==null||s.track()==null||s.status()!=PlaybackModel.Status.PLAYING&&s.status()!=PlaybackModel.Status.PAUSED)return;var tracks=new java.util.ArrayList<PlaybackModel.Track>();var ids=new java.util.HashSet<String>();ids.add(s.track().id());tracks.add(s.track());for(var e:s.queue()){var t=e.track();if(t!=null&&ids.add(t.id())&&tracks.size()<200)tracks.add(t);}var m=sequence.modes();state.put(new PlaylistSequence.Saved("Last session",tracks,0,m.shuffle(),m.repeat(),Math.max(0,s.positionMs())));}
    public void clear(){state.put(new PlaylistSequence.Saved("",List.of(),-1,false,PlaylistSequence.Repeat.OFF,0));}
    public boolean restore(PlaylistSequence sequence,ListeningStats stats,long now){
        var s=saved();if(s==null||s.order().isEmpty()||!sequence.restore(s))return false;
        var t=s.order().get(s.index());if(modes.value()!=null)sequence.restoreModes(modes.value());if(s.position()>0&&s.position()<t.durationMs())stats.armResume(new ListeningStats.Resume(t,s.position()),now);
        return true;
    }
    @Override public void close(){state.close();modes.close();}
}
