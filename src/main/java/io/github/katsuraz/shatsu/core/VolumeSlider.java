package io.github.katsuraz.shatsu.core;

import java.util.Optional;
import java.util.function.IntConsumer;
import static io.github.katsuraz.shatsu.core.PlaybackModel.*;

/** A responsive local preview; actual volume is acknowledged by the existing coordinator. */
public final class VolumeSlider {
    private boolean dragging;
    private int desired=-1,sent=-1;
    private long generation=-1,ticket,lastSend;
    private double display=-1,activity;
    private IntConsumer preferenceListener=value->{};
    public void onVolumeRequested(IntConsumer listener){if(listener==null)preferenceListener=value->{};else preferenceListener=listener;}
    public boolean dragging(){return dragging;}
    public boolean previewing(){return desired>=0;}
    public double display(){return display;}
    public double activity(){return activity;}
    public int shown(int observed){return desired>=0?desired:observed;}
    public static int percent(double x,double left,double right){
        return right<=left?0:(int)Math.round(100*Math.max(0,Math.min(1,(x-left)/(right-left))));
    }
    public void begin(long gen,int value){
        if(generation!=gen)cancel();
        if(!dragging&&ticket==0)sent=-1;
        generation=gen;dragging=true;desired=Math.max(0,Math.min(100,value));
    }
    public void drag(int value){if(dragging)desired=Math.max(0,Math.min(100,value));}
    public void release(){dragging=false;if(ticket==0&&desired==sent)desired=-1;}
    public void cancel(){dragging=false;desired=-1;sent=-1;generation=-1;ticket=0;lastSend=0;}
    public void update(ProviderSession session,long now){
        var view=session.view();var s=view.snapshot();
        if(s==null||!s.capabilities().contains(Capability.VOLUME)||s.generation()!=generation){cancel();return;}
        if(ticket!=0){
            if(view.result().ticketId()==ticket&&view.result().outcome()==PlaybackCoordinator.Outcome.PENDING)return;
            ticket=0;
            // A rejected value is not retried endlessly. A newer drag value may still be submitted.
            if(!dragging&&desired==sent){desired=-1;return;}
        }
        if(desired<0)return;
        if(s.volume()==desired){if(!dragging)desired=-1;return;}
        if(desired==sent||view.result().outcome()==PlaybackCoordinator.Outcome.PENDING||
           lastSend!=0&&now-lastSend<150_000_000L)return;
        Optional<Ticket> command=session.command(Command.volume(desired));
        if(command.isPresent()){ticket=command.get().id();sent=desired;lastSend=now;preferenceListener.accept(desired);}
    }
    public void animate(int observed,boolean hovered,double dt){
        int target=shown(observed);
        if(target<0){display=-1;activity=0;return;}
        double seconds=Math.max(0,Math.min(.1,dt));
        if(display<0)display=target;
        display+=(target-display)*(1-Math.exp(-seconds*(dragging?28:13)));
        if(Math.abs(display-target)<.1)display=target;
        double a=dragging?1:hovered?.55:0;
        activity+=(a-activity)*(1-Math.exp(-seconds*16));
    }
}
