package io.github.katsuraz.shatsu.core;
import io.github.katsuraz.shatsu.settings.LocalState;
import java.nio.file.Path;
import java.util.List;
public final class QueueMemory implements AutoCloseable {
    private final LocalState<PlaylistSequence.Saved> state;
    private final LocalState<PlaylistSequence.Modes> modes;
    private final TrackVolumeMemory volume = new TrackVolumeMemory();
    private boolean modesLoaded, volumeLoaded;
    private long next, volumeTicket;
    public QueueMemory(Path path){state=new LocalState<>(path,PlaylistSequence.Saved.class,PlaylistSequence.Saved::valid,2*1024*1024);modes=new LocalState<>(path.resolveSibling("playback-modes.json"),PlaylistSequence.Modes.class,PlaylistSequence.Modes::valid,4096);}
    public PlaylistSequence.Saved saved(){return state.value();}
    public boolean loaded(){return state.loaded()&&modes.loaded();}
    private void loadVolumePreference(){
        if(volumeLoaded||!state.loaded())return;
        var saved=state.value();
        if(saved!=null)volume.seed(saved.volume());
        volumeLoaded=true;
    }
    /** Reapply the remembered YouTube Music volume after every observed track/document change. */
    public void tickVolume(ProviderSession session,long now){
        loadVolumePreference();
        if(!volumeLoaded)return;
        var view=session.view();
        var s=view.snapshot();
        volume.observe(s,now);
        if(volumeTicket!=0){
            if(view.result().ticketId()==volumeTicket){
                if(view.result().outcome()==PlaybackCoordinator.Outcome.PENDING)return;
                if(view.result().outcome()!=PlaybackCoordinator.Outcome.CONFIRMED)volume.defer(now);
                volumeTicket=0;
            }else if(view.result().outcome()==PlaybackCoordinator.Outcome.PENDING)return;
            else volumeTicket=0;
        }
        if(s==null||s.track()==null||!s.capabilities().contains(PlaybackModel.Capability.VOLUME))return;
        int target=volume.target(s.track().id(),s.status(),now);
        if(target<0||s.volume()==target||view.result().outcome()==PlaybackCoordinator.Outcome.PENDING)return;
        session.command(PlaybackModel.Command.volume(target)).ifPresent(ticket->{
            volumeTicket=ticket.id();
            volume.attempted(now);
        });
    }
    /** Capture an explicit volume choice immediately, even before the next provider poll. */
    public void rememberVolume(int value){loadVolumePreference();volume.remember(value);}
    public boolean available(){var s=saved();return s!=null&&!s.order().isEmpty();}
    public void observe(PlaylistSequence sequence,long now){observe(sequence,null,now);}
    public void observe(PlaylistSequence sequence,PlaybackModel.Snapshot snapshot,long now){
        loadVolumePreference();
        if(!modesLoaded&&modes.loaded()){modesLoaded=true;if(modes.value()!=null)sequence.restoreModes(modes.value());}if(modesLoaded)modes.put(sequence.modes());
        if(now<next||!state.ready())return;
        next=now+2_000_000_000L;
        capture(sequence,snapshot);
    }
    public void capture(PlaylistSequence sequence){capture(sequence,null);}
    public void capture(PlaylistSequence sequence,PlaybackModel.Snapshot s){
        loadVolumePreference();
        if(s!=null&&s.track()!=null&&!s.track().providerId().equals("youtube_music"))return;
        if(modesLoaded)modes.put(sequence.modes());
        Integer rememberedVolume=volume.preferred();
        if(sequence.view().active()&&!sequence.view().order().isEmpty()){
            var q=sequence.saved();
            if(s==null||s.track()==null||!q.order().get(q.index()).id().equals(s.track().id())||s.status()!=PlaybackModel.Status.PLAYING&&s.status()!=PlaybackModel.Status.PAUSED)return;
            state.put(new PlaylistSequence.Saved(q.name(),q.order(),q.index(),q.shuffle(),q.repeat(),q.position(),rememberedVolume));
            return;
        }
        if(s==null||s.track()==null||s.status()!=PlaybackModel.Status.PLAYING&&s.status()!=PlaybackModel.Status.PAUSED)return;
        var tracks=new java.util.ArrayList<PlaybackModel.Track>();
        var ids=new java.util.HashSet<String>();ids.add(s.track().id());tracks.add(s.track());
        boolean matched=s.queue().stream().anyMatch(e->e.queueEntryId().equals(s.currentQueueEntryId())),after=!matched;
        for(var e:s.queue()){
            if(e.queueEntryId().equals(s.currentQueueEntryId())){after=true;continue;}
            if(!after)continue;
            var t=e.track();if(t!=null&&ids.add(t.id())&&tracks.size()<200)tracks.add(t);
        }
        var m=sequence.modes();
        state.put(new PlaylistSequence.Saved("Last session",tracks,0,m.shuffle(),m.repeat(),Math.max(0,s.positionMs()),rememberedVolume));
    }
    public void clear(){state.put(new PlaylistSequence.Saved("",List.of(),-1,false,PlaylistSequence.Repeat.OFF,0,volume.preferred()));}
    public boolean restore(PlaylistSequence sequence,ListeningStats stats,long now){
        return restore(sequence,stats,now,true);}
    public boolean restore(PlaylistSequence sequence,ListeningStats stats,long now,boolean resumePosition){
        loadVolumePreference();
        var s=saved();if(s==null||s.order().isEmpty()||!sequence.restore(s))return false;
        if(modes.value()!=null)sequence.restoreModes(modes.value());
        volume.seed(s.volume());
        var t=s.order().get(s.index());
        if(resumePosition&&s.position()>0&&s.position()<t.durationMs())stats.armResume(new ListeningStats.Resume(t,s.position()),now);
        return true;
    }
    @Override public void close(){state.close();modes.close();}
}
