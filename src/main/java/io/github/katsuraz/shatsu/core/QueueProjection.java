package io.github.katsuraz.shatsu.core;

import java.util.*;
import static io.github.katsuraz.shatsu.core.PlaybackModel.*;

/** GUI-thread cache for immutable queue snapshots; does not dispatch playback commands. */
public final class QueueProjection {
    private List<Track> localOrder=List.of();
    private int index=Integer.MIN_VALUE;
    private List<QueueEntry> localNext=List.of(),providerOrder=List.of(),providerNext=List.of();
    private String current="";
    private Map<String,Integer> counts=Map.of();
    public List<QueueEntry> local(List<Track> order,int at){
        if(order==localOrder&&at==index)return localNext;
        localOrder=order;index=at;
        var next=new ArrayList<QueueEntry>();
        for(int i=Math.max(0,at+1);i<order.size();i++)next.add(new QueueEntry("local:"+i,order.get(i)));
        return localNext=List.copyOf(next);
    }
    private void refresh(List<QueueEntry> order){
        if(order==providerOrder||order.equals(providerOrder))return;
        providerOrder=order;current=null;
        var c=new HashMap<String,Integer>();for(var entry:order)c.merge(entry.track().id(),1,Integer::sum);
        counts=Map.copyOf(c);
    }
    public List<QueueEntry> provider(List<QueueEntry> order,String entry){
        refresh(order);
        if(Objects.equals(entry,current))return providerNext;
        current=entry;providerNext=List.of();
        if(entry!=null&&!entry.isEmpty())for(int i=0;i<providerOrder.size();i++)if(providerOrder.get(i).queueEntryId().equals(entry)){
            providerNext=List.copyOf(providerOrder.subList(i+1,providerOrder.size()));break;
        }
        return providerNext;
    }
    public boolean unique(List<QueueEntry> order,String id){refresh(order);return counts.getOrDefault(id,0)==1;}
}
