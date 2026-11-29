package io.github.katsuraz.shatsu.browser;

import com.google.gson.*;
import io.github.katsuraz.shatsu.artwork.Artwork;

/** UI-only account evidence, never credentials, tokens, email addresses or cookies. */
public final class AccountProfile {
    public enum State { UNKNOWN, GUEST, SIGNED_IN }
    public record View(State state,String name,String avatar){}
    private static volatile View view=new View(State.UNKNOWN,"","");
    private static volatile long observed,revision;
    public static long revision(){return revision;}
    public static synchronized void refreshRequested(){revision++;}
    private AccountProfile(){}
    public static View view(){return System.nanoTime()-observed>300_000_000_000L?new View(State.UNKNOWN,"",""):view;}
    public static final String SCRIPT="""
        (()=>{
          if(location.origin!=='https://music.youtube.com'||document.readyState==='loading')return null;
          const avatar=document.querySelector('ytmusic-settings-button #avatar-btn,ytmusic-settings-button button[aria-label*="Account"],#avatar-btn');
          const sign=[...document.querySelectorAll('ytmusic-nav-bar a,ytmusic-nav-bar button,ytmusic-settings-button a')].find(x=>x.getClientRects().length&&(/sign in/i.test(x.innerText||x.getAttribute('aria-label')||'')||/accounts.google.com/.test(x.href||'')));
          if(avatar&&avatar.getClientRects().length){
            const img=avatar.querySelector('img');const menu=document.querySelector('ytmusic-multi-page-menu-renderer,yt-multi-page-menu-renderer');
            const n=menu?.querySelector('#account-name, #channel-title, yt-formatted-string#account-name')||document.querySelector('ytmusic-active-account-header-renderer #account-name,ytmusic-account-item-renderer[selected] #account-name');
            const name=n&&n.getClientRects().length?(n.textContent||'').trim():'';
            return {state:'SIGNED_IN',name,avatar:img?.currentSrc||img?.src||''};
          }
          return sign?{state:'GUEST',name:'',avatar:''}:null;
        })()
        """;
    public static final String DETAIL_SCRIPT="(async()=>{const first=("+SCRIPT+");if(first?.state!=='SIGNED_IN'||first.name)return first;const a=document.querySelector('ytmusic-settings-button #avatar-btn,#avatar-btn,ytmusic-settings-button button[aria-label*=Account]');if(!a)return first;try{a.click();await new Promise(r=>setTimeout(r,700));return ("+SCRIPT+")||first;}catch(e){return first;}})()";
    public static synchronized void observe(JsonElement raw){
        try{
            if(raw==null||!raw.isJsonObject())return;
            var o=raw.getAsJsonObject();State state=State.valueOf(o.get("state").getAsString());if(state==State.UNKNOWN)return;
            String name=o.get("name").getAsString().strip(),avatar=Artwork.allowed(o.get("avatar").getAsString());
            if(name.length()>80||name.contains("@")||name.codePoints().anyMatch(Character::isISOControl))name="";
            if(state==State.GUEST){name="";avatar="";}
            else if(name.isEmpty()&&!avatar.isEmpty()&&avatar.equals(view.avatar())&&view.state()==state)name=view.name();
            var next=new View(state,name,avatar);if(!next.equals(view))revision++;view=next;observed=System.nanoTime();
        }catch(RuntimeException ignored){}
    }
}
