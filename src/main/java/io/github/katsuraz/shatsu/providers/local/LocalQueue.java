package io.github.katsuraz.shatsu.providers.local;
import java.util.*;
public final class LocalQueue {
    public enum Repeat { OFF, ALL, ONE; public Repeat next(){return values()[(ordinal()+1)%values().length];} }
    private LocalQueue(){}
    public static <T> List<T> order(List<T> songs,int start,boolean shuffle,Random random){
        if(start<0||start>=songs.size())throw new IllegalArgumentException("Start");
        if(!shuffle)return List.copyOf(songs);
        var rows=new ArrayList<>(songs);T selected=rows.remove(start);Collections.shuffle(rows,random);rows.addFirst(selected);return List.copyOf(rows);
    }
    static List<Integer> candidates(int size,int index,boolean advance,Repeat repeat){
        if(repeat==Repeat.ONE)return List.of(index);
        if(!advance)return repeat==Repeat.ALL?List.of(index):List.of();
        var rows=new ArrayList<Integer>();int count=repeat==Repeat.ALL?size:size-index-1;
        for(int n=1;n<=count;n++)rows.add((index+n)%size);return List.copyOf(rows);
    }
}
