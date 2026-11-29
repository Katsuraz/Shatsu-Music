package io.github.katsuraz.shatsu.providers.youtube;

import com.google.gson.*;
import java.util.*;
import static io.github.katsuraz.shatsu.core.PlaybackModel.*;

/** A DOM-backed, bounded provider queue. Identity is tied to a particular ordered row snapshot. */
final class YoutubeQueue {
    private YoutubeQueue(){}
    static final String READ = """
        const readQueue=(current)=>{
          const valid=id=>typeof id==='string'&&/^[A-Za-z0-9_-]{11}$/.test(id);
          const selector='ytmusic-player-queue-item,ytmusic-playlist-panel-video-renderer,ytmusic-playlist-panel-video-wrapper-renderer';
          const scope=document.querySelector('ytmusic-player-queue');
          if(!scope)return null;
          const rows=Array.from(scope.querySelectorAll(selector)).filter(e=>!e.querySelector(selector)).slice(0,100);
          const text=v=>typeof v==='string'?v:v?.simpleText||v?.runs?.map(x=>x.text||'').join('')||'';
          const dom=(r,s)=>r.querySelector(s)?.textContent?.trim()||'';
          const entries=rows.map((r,index)=>{
            const raw=r.data||r.__data?.data||r.playlistPanelVideoRenderer||{};
            const d=raw.playlistPanelVideoRenderer||raw;
            let id=d.videoId||d.navigationEndpoint?.watchEndpoint?.videoId||d.endpoint?.watchEndpoint?.videoId||r.videoId||'';
            if(!valid(id))try{const a=r.querySelector('a[href*="watch"]');const u=new URL(a?.href||'/',location.href);if(u.origin===location.origin&&u.pathname==='/watch')id=u.searchParams.get('v')}catch(e){}
            if(!valid(id))id='';
            const selected=d.selected===true||(r.hasAttribute('selected')&&r.getAttribute('selected')!=='false')||r.getAttribute('aria-current')==='true';
            const time=(text(d.lengthText)||dom(r,'.duration,#length,.length')).trim();
            const parts=time.split(':');
            const duration=parts.length>=2&&parts.length<=3&&parts.every(x=>x.length<=3&&x.length>0&&Number.isInteger(Number(x))&&Number(x)>=0)?parts.reduce((a,b)=>a*60+Number(b),0)*1000:-1;
            return {id,index,selected,title:String(text(d.title)||dom(r,'.song-title,#video-title,.title')).slice(0,200),
              artist:String(text(d.shortBylineText||d.longBylineText||d.byline)||dom(r,'.byline,#byline,.subtitle')).slice(0,200),duration};
          });
          const marked=entries.filter(e=>e.selected&&e.id===current);
          const matching=entries.filter(e=>e.id===current);
          const active=marked.length===1?marked[0]:marked.length===0&&matching.length===1?matching[0]:null;
          if(!active)return null;
          return {entries,rows,active:active.index,signature:entries.map(e=>e.id).join(',')};
        };
        """;
    record State(List<QueueEntry> entries,String current,String signature,Set<String> selectable){
        static State empty(){return new State(List.of(),"","",Set.of());}
    }
    static State decode(JsonElement value,String currentId){
        if(value==null||!value.isJsonObject())return State.empty();
        try{
            JsonObject q=value.getAsJsonObject();
            JsonArray raw=q.getAsJsonArray("entries");int active=q.get("active").getAsInt();
            String signature=q.get("signature").getAsString();
            if(raw.size()>100||active<0||active>=raw.size()||signature.length()>1200)return State.empty();
            List<QueueEntry> entries=new ArrayList<>();Map<String,Integer> frequency=new HashMap<>();
            String current="";List<String> ordered=new ArrayList<>();
            for(int i=0;i<raw.size();i++){
                JsonObject r=raw.get(i).getAsJsonObject();
                if(r.get("index").getAsInt()!=i)return State.empty();
                String id=r.get("id").getAsString();ordered.add(id);
                if(id.isEmpty())continue;
                if(!id.matches("[A-Za-z0-9_-]{11}"))return State.empty();
                String key=i+":"+id;
                if(i==active){if(!id.equals(currentId))return State.empty();current=key;}
                frequency.merge(id,1,Integer::sum);
                String title=limit(r.get("title").getAsString()),artist=limit(r.get("artist").getAsString());
                long duration=r.get("duration").getAsLong();
                if(duration<0||duration>86400000)duration=-1;
                entries.add(new QueueEntry(key,new Track("youtube_music",id,title.isBlank()?id:title,artist,duration,"https://i.ytimg.com/vi/"+id+"/hqdefault.jpg")));
            }
            if(current.isEmpty()||!String.join(",",ordered).equals(signature))return State.empty();
            Set<String> selectable=new HashSet<>();
            for(var e:entries)if(!e.queueEntryId().equals(current)&&frequency.get(e.track().id())==1)selectable.add(e.queueEntryId());
            return new State(List.copyOf(entries),current,signature,Set.copyOf(selectable));
        }catch(RuntimeException e){return State.empty();}
    }
    private static String limit(String s){return s.substring(0,Math.min(200,s.length()));}
    static String selection(State q,String entry,String currentId){
        if(!q.selectable().contains(entry))throw new IllegalArgumentException("queue entry unavailable or ambiguous");
        int colon=entry.indexOf(':');int index=Integer.parseInt(entry.substring(0,colon));
        String id=entry.substring(colon+1);
        return "(()=>{"+READ+
            "const p=document.querySelector('#movie_player'),id=p?.getVideoData?.()?.video_id||'';"+
            "if(id!=="+new JsonPrimitive(currentId)+"||document.querySelector('.ad-showing,.ad-interrupting'))return false;"+
            "const q=readQueue(id);if(!q||q.signature!=="+new JsonPrimitive(q.signature())+"||q.active!=="+q.current().substring(0,q.current().indexOf(':'))+")return false;"+
            "const target="+new JsonPrimitive(id)+",row=q.rows["+index+"];if(!row||q.entries["+index+"]?.id!==target||q.entries.filter(e=>e.id===target).length!==1)return false;"+
            "const playlist=p?.getPlaylist?.();if(Array.isArray(playlist)&&playlist.includes(id)&&playlist.indexOf(target)>=0&&playlist.indexOf(target)===playlist.lastIndexOf(target)&&typeof p.playVideoAt==='function'){p.playVideoAt(playlist.indexOf(target));return true;}"+
            "const control=row.querySelector('#play-button button,.play-button button,ytmusic-play-button-renderer button,#play-button,.play-button')||row.querySelector('a[href*=\"watch\"],.song-title,#video-title,.title')||row;"+
            "if(!control.isConnected||control.disabled||control.getAttribute('aria-disabled')==='true'||control.hasAttribute('disabled'))return false;control.click();return true;})()";
    }
}
