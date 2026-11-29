package io.github.katsuraz.shatsu.core;
import io.github.katsuraz.shatsu.settings.LocalState;
import java.nio.file.Path;
import java.util.*;
/** User-authored local playlist assignments. World identifiers stay on this machine. */
public final class ContextPlaylists implements AutoCloseable {
    public record Rule(String context,String playlist){}
    public record Data(boolean enabled,List<Rule> rules){}
    private final LocalState<Data> state;
    private String candidate="",handled="";private long stableSince;
    public ContextPlaylists(Path p){state=new LocalState<>(p,Data.class,ContextPlaylists::valid,65536);}
    private static boolean valid(Data d){return d!=null&&d.rules()!=null&&d.rules().size()<=64&&d.rules().stream().allMatch(r->r!=null&&r.context()!=null&&r.context().length()<=512&&!r.context().isBlank()&&r.playlist()!=null&&!r.playlist().isBlank()&&r.playlist().length()<=128)&&d.rules().stream().map(Rule::context).distinct().count()==d.rules().size();}
    public boolean ready(){return state.ready();}
    public boolean enabled(){var d=state.value();return d!=null&&d.enabled();}
    public List<Rule> rules(){var d=state.value();return d==null?List.of():d.rules();}
    public boolean toggle(){boolean ok=state.put(new Data(!enabled(),rules()));if(ok)reset();return ok;}
    public boolean assign(String context,String playlist){if(context==null||context.isBlank())return false;var list=new ArrayList<>(rules());list.removeIf(r->r.context().equals(context));if(playlist!=null&&!playlist.isBlank())list.add(new Rule(context,playlist));boolean ok=state.put(new Data(enabled(),List.copyOf(list)));if(ok)reset();return ok;}
    public String assigned(String context){return rules().stream().filter(r->r.context().equals(context)).map(Rule::playlist).findFirst().orElse("");}
    public void reset(){candidate=handled="";stableSince=0;}
    /** Require 8s stable context. Never interrupt active or paused playback; one attempt per context. */
    public Optional<Rule> decide(List<String> contexts,long now,boolean idle){
        if(!enabled()||contexts.isEmpty()){reset();return Optional.empty();}
        Rule match=null;for(String context:contexts){String p=assigned(context);if(!p.isEmpty()){match=new Rule(context,p);break;}}
        String key=match==null?"":match.context()+"\n"+match.playlist();
        if(!key.equals(candidate)){candidate=key;stableSince=now;handled="";}
        if(match==null||!idle||key.equals(handled)||now-stableSince<8_000_000_000L)return Optional.empty();
        handled=key;return Optional.of(match);
    }
    @Override public void close(){state.close();}
}
