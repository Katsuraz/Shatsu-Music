package io.github.katsuraz.shatsu.core;

import java.util.ArrayDeque;
import java.util.Objects;
import java.util.Optional;

/** Client-thread root navigation. History contains presentation state only, never a provider or session. */
public final class MenuNavigation<T> {
    public enum Route { BROWSE, PLAYER, QUEUE, LIBRARY, LYRICS, AUDIO }
    public record Entry<T>(Route route,T state){}
    private static final int LIMIT=12;
    private final ArrayDeque<Entry<T>> history=new ArrayDeque<>();
    private Route route=Route.BROWSE;
    public Route route(){return route;}
    public boolean canBack(){return !history.isEmpty();}
    public int depth(){return history.size();}
    public boolean navigate(Route next,T previousState){
        Objects.requireNonNull(next,"route");
        if(next==route)return false;
        history.push(new Entry<>(route,previousState));
        while(history.size()>LIMIT)history.removeLast();
        route=next;return true;
    }
    public Optional<Entry<T>> back(){
        if(history.isEmpty())return Optional.empty();
        Entry<T> entry=history.pop();route=entry.route();return Optional.of(entry);
    }
}
