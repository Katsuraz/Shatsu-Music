package io.github.katsuraz.shatsu.core;

import static io.github.katsuraz.shatsu.core.PlaybackModel.*;

/** Single routing policy for the menu, footer and keybindings. Verified queue neighbors
 * are selected directly rather than relying on changing YouTube DOM control selectors. */
public final class TrackNavigation {
    private TrackNavigation(){}
    public enum Action {PREVIOUS,PLAY_PAUSE,NEXT,SHUFFLE,REPEAT}
    public static Action at(PlayerLayout.Controls c,double x,double y){if(c.previous().contains(x,y))return Action.PREVIOUS;if(c.play().contains(x,y))return Action.PLAY_PAUSE;if(c.next().contains(x,y))return Action.NEXT;if(c.shuffle().contains(x,y))return Action.SHUFFLE;if(c.repeat().contains(x,y))return Action.REPEAT;return null;}
    public static Capability toggleCapability(Snapshot s){return s!=null&&s.status()==Status.PLAYING?Capability.PAUSE:Capability.PLAY;}
    public static boolean ready(PlaybackCoordinator.View v){return v!=null&&v.snapshot()!=null&&v.snapshot().track()!=null&&v.result().outcome()!=PlaybackCoordinator.Outcome.PENDING;}
    public static boolean available(ProviderSession session,PlaylistSequence seq,Action action){if(action==null)return false;var v=session.view();if(!ready(v))return false;return switch(action){case PREVIOUS->available(session,seq,false);case NEXT->available(session,seq,true);case PLAY_PAUSE->v.snapshot().capabilities().contains(toggleCapability(v.snapshot()));case SHUFFLE,REPEAT->seq!=null;};}
    public static boolean perform(ProviderSession session,PlaylistSequence seq,Action action){if(!available(session,seq,action))return false;var s=session.view().snapshot();return switch(action){case PREVIOUS->move(session,seq,false);case NEXT->move(session,seq,true);case PLAY_PAUSE->session.command(Command.simple(toggleCapability(s))).isPresent();case SHUFFLE->{if(!seq.adopt(s))yield false;seq.toggleShuffle();yield true;}case REPEAT->{if(!seq.adopt(s))yield false;seq.cycleRepeat();yield true;}};}
    public static long seekPosition(long duration,double x,int left,int right){if(duration<=0||!Double.isFinite(x))return 0;return Math.round(duration*Math.max(0,Math.min(1,(x-left)/Math.max(1.0,right-left))));}
    public static boolean seek(ProviderSession session,long position){var v=session.view();if(!ready(v)||!v.snapshot().capabilities().contains(Capability.SEEK)||v.snapshot().track().durationMs()<=0)return false;return session.command(Command.seek(Math.max(0,Math.min(v.snapshot().track().durationMs(),position)))).isPresent();}
    public static Track neighbor(Snapshot s,boolean next){
        if(s==null||s.track()==null||s.currentQueueEntryId().isEmpty())return null;
        var rows=s.queue();for(int i=0;i<rows.size();i++)if(rows.get(i).queueEntryId().equals(s.currentQueueEntryId())){
            int target=i+(next?1:-1);if(target<0||target>=rows.size())return null;
            Track t=rows.get(target).track();
            if(!"youtube_music".equals(t.providerId())||!t.id().matches("[A-Za-z0-9_-]{11}")||t.id().equals(s.track().id()))return null;
            return t;
        }return null;
    }
    public static boolean available(ProviderSession session,PlaylistSequence seq,boolean next){
        var v=session.view();var s=v.snapshot();
        if(v.result().outcome()==PlaybackCoordinator.Outcome.PENDING)return false;
        if(seq!=null&&seq.view().active())return (next?seq.canNext():seq.canPrevious())||!next&&restartable(s);
        return s!=null&&(neighbor(s,next)!=null||s.capabilities().contains(next?Capability.NEXT:Capability.PREVIOUS)||!next&&restartable(s));
    }
    private static boolean restartable(Snapshot s){return s!=null&&s.track()!=null&&s.positionMs()>=3000&&s.capabilities().contains(Capability.SEEK);}
    public static boolean move(ProviderSession session,PlaylistSequence seq,boolean next){
        if(!available(session,seq,next))return false;
        var s=session.view().snapshot();
        if(!next&&restartable(s))return session.command(Command.seek(0)).isPresent();
        if(seq!=null&&seq.view().active()){
            if(next?seq.next():seq.previous())return true;
            return !next&&restartable(s)&&session.command(Command.seek(0)).isPresent();
        }
        Track target=neighbor(s,next);
        if(target!=null&&s.capabilities().contains(Capability.SELECT_QUEUE)){var rows=s.queue();for(int i=0;i<rows.size();i++)if(rows.get(i).queueEntryId().equals(s.currentQueueEntryId())){int at=i+(next?1:-1);if(at>=0&&at<rows.size()&&session.command(Command.select(rows.get(at).queueEntryId(),s.queueRevision())).isPresent())return true;break;}}
        if(session.command(Command.simple(next?Capability.NEXT:Capability.PREVIOUS)).isPresent())return true;
        if(target!=null&&seq!=null&&seq.adopt(s)){
            var q=seq.view();int index=q.order().indexOf(target);
            if(index>=0&&index!=q.index()&&seq.jump(index))return true;
            seq.cancel();
        }
        if(session.command(Command.simple(next?Capability.NEXT:Capability.PREVIOUS)).isPresent())return true;
        return !next&&restartable(s)&&session.command(Command.seek(0)).isPresent();
    }
}
