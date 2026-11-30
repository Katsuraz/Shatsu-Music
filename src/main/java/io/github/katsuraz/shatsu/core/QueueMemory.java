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
    public boolean loaded(){return state.loaded()&&modes.loaded();}
    private Integer lastVolume;private String volumeTrack="";private long volumeDeadline;private int volumeTarget=-1;
    public void tickVolume(ProviderSession session,long now){if(volumeTarget<0)return;if(now>=volumeDeadline){volumeTarget=-1;return;}var view=session.view();var s=view.snapshot();if(s==null||s.track()==null||!s.track().id().equals(volumeTrack)||s.status()!=PlaybackModel.Status.PLAYING||!s.capabilities().contains(PlaybackModel.Capability.VOLUME))return;if(s.volume()==volumeTarget){volumeTarget=-1;return;}if(view.result().outcome()!=PlaybackCoordinator.Outcome.PENDING&&session.command(PlaybackModel.Command.volume(volumeTarget)).isPresent())volumeTarget=-1;}
    public boolean available(){var s=saved();return s!=null&&!s.order().isEmpty();}
    public void observe(PlaylistSequence sequence,long now){observe(sequence,null,now);}
    public void observe(PlaylistSequence sequence,PlaybackModel.Snapshot snapshot,long now){
        if(!modesLoaded&&modes.loaded()){modesLoaded=true;if(modes.value()!=null)sequence.restoreModes(modes.value());}if(modesLoaded)modes.put(sequence.modes());
        if(now<next||!state.ready())return;
        next=now+2_000_000_000L;
        capture(sequence,snapshot);
    }
    public void capture(PlaylistSequence sequence){capture(sequence,null);}
    public void capture(PlaylistSequence sequence,PlaybackModel.Snapshot s){if(s!=null&&s.track()!=null&&!s.track().providerId().equals("youtube_music"))return;if(modesLoaded)modes.put(sequence.modes());if(s!=null&&s.volume()>=0&&volumeTarget<0)lastVolume=s.volume();if(sequence.view().active()&&!sequence.view().order().isEmpty()){var q=sequence.saved();if(s==null||s.track()==null||!q.order().get(q.index()).id().equals(s.track().id())||s.status()!=PlaybackModel.Status.PLAYING&&s.status()!=PlaybackModel.Status.PAUSED)return;state.put(new PlaylistSequence.Saved(q.name(),q.order(),q.index(),q.shuffle(),q.repeat(),q.position(),lastVolume));return;}if(s==null||s.track()==null||s.status()!=PlaybackModel.Status.PLAYING&&s.status()!=PlaybackModel.Status.PAUSED)return;var tracks=new java.util.ArrayList<PlaybackModel.Track>();var ids=new java.util.HashSet<String>();ids.add(s.track().id());tracks.add(s.track());boolean matched=s.queue().stream().anyMatch(e->e.queueEntryId().equals(s.currentQueueEntryId())),after=!matched;for(var e:s.queue()){if(e.queueEntryId().equals(s.currentQueueEntryId())){after=true;continue;}if(!after)continue;var t=e.track();if(t!=null&&ids.add(t.id())&&tracks.size()<200)tracks.add(t);}var m=sequence.modes();state.put(new PlaylistSequence.Saved("Last session",tracks,0,m.shuffle(),m.repeat(),Math.max(0,s.positionMs()),lastVolume));}
    public void clear(){state.put(new PlaylistSequence.Saved("",List.of(),-1,false,PlaylistSequence.Repeat.OFF,0));}
    public boolean restore(PlaylistSequence sequence,ListeningStats stats,long now){
        return restore(sequence,stats,now,true);}
    public boolean restore(PlaylistSequence sequence,ListeningStats stats,long now,boolean resumePosition){
        var s=saved();if(s==null||s.order().isEmpty()||!sequence.restore(s))return false;
        var t=s.order().get(s.index());if(modes.value()!=null)sequence.restoreModes(modes.value());if(s.volume()!=null){lastVolume=s.volume();volumeTarget=s.volume();volumeTrack=t.id();volumeDeadline=now+45_000_000_000L;}if(resumePosition&&s.position()>0&&s.position()<t.durationMs())stats.armResume(new ListeningStats.Resume(t,s.position()),now);
        return true;
    }
    @Override public void close(){state.close();modes.close();}
}
