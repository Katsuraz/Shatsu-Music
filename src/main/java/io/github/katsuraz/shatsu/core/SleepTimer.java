package io.github.katsuraz.shatsu.core;

import java.util.function.LongSupplier;
import static io.github.katsuraz.shatsu.core.PlaybackModel.*;

/** Session-only timer. Pause requests are acknowledged by the existing playback coordinator. */
public final class SleepTimer {
    private static final int[] MINUTES={0,15,30,60,90,120};
    private final LongSupplier clock;
    private int choice;
    private long deadline,stopDeadline;
    private boolean stopping;
    private String result="";
    public SleepTimer(){this(System::nanoTime);}
    SleepTimer(LongSupplier clock){this.clock=clock;}
    public void cycle(){
        choice=(choice+1)%MINUTES.length;stopping=false;result="";
        deadline=choice==0?0:clock.getAsLong()+MINUTES[choice]*60_000_000_000L;
    }
    public String label(){
        if(stopping)return "Pausing…";
        if(deadline==0)return result.isEmpty()?"Sleep OFF":result;
        long seconds=Math.max(0,(deadline-clock.getAsLong()+999_999_999L)/1_000_000_000L);
        return String.format(java.util.Locale.ROOT,"Sleep %d:%02d",seconds/60,seconds%60);
    }
    public void tick(ProviderSession session,PlaylistSequence sequence){
        long now=clock.getAsLong();
        if(deadline!=0&&now>=deadline){deadline=0;choice=0;stopping=true;stopDeadline=now+12_000_000_000L;sequence.cancel();}
        if(!stopping)return;
        var view=session.view();var s=view.snapshot();
        if(s!=null&&(s.status()==Status.PAUSED||s.status()==Status.ENDED||s.status()==Status.IDLE)){stopping=false;result="Sleep done";return;}
        if(now>=stopDeadline){stopping=false;result="Pause unconfirmed";return;}
        if(s!=null&&s.capabilities().contains(Capability.PAUSE)&&view.result().outcome()!=PlaybackCoordinator.Outcome.PENDING)session.command(Command.simple(Capability.PAUSE));
    }
}
