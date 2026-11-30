package io.github.katsuraz.shatsu.browser;

import com.google.gson.*;
import io.github.katsuraz.shatsu.artwork.Artwork;
import java.util.EnumMap;

/** Local, bounded account evidence only. Never reads tokens, cookies, email or credentials. */
public final class AccountProfile {
    public enum State { UNKNOWN, GUEST, SIGNED_IN }
    public enum Source { BROWSER, CATALOG, PLAYBACK }
    public record View(State state,String name,String avatar){}
    private record Evidence(View view,long at){}
    private static final View UNKNOWN=new View(State.UNKNOWN,"","");
    private static final EnumMap<Source,Evidence> observations=new EnumMap<>(Source.class);
    private static volatile long revision,epoch,librarySession;
    public static long librarySession(){return librarySession;}
    public static long revision(){return revision;}
    public static long epoch(){return epoch;}
    public static synchronized void refreshRequested(){epoch++;revision++;librarySession++;observations.remove(Source.CATALOG);observations.remove(Source.PLAYBACK);}
    private AccountProfile(){}
    public static synchronized View source(Source source){var e=observations.get(source);return e==null||System.nanoTime()-e.at()>300_000_000_000L?UNKNOWN:e.view();}
    public static synchronized View view(){
        View c=source(Source.CATALOG),p=source(Source.PLAYBACK),b=source(Source.BROWSER);
        View primary=c.state()!=State.UNKNOWN?c:p.state()!=State.UNKNOWN?p:b;
        if(primary.state()!=State.SIGNED_IN)return primary;
        for(View other:new View[]{c,p,b})if(other.state()==State.SIGNED_IN&&!primary.avatar().isBlank()&&primary.avatar().equals(other.avatar())&&primary.name().isBlank()&&!other.name().isBlank())return new View(primary.state(),other.name(),primary.avatar());
        return primary;
    }
    private static boolean conflicts(View a,View b){if(a.state()==State.UNKNOWN||b.state()==State.UNKNOWN)return false;if(a.state()!=b.state())return true;if(a.state()!=State.SIGNED_IN)return false;return !a.avatar().isBlank()&&!b.avatar().isBlank()&&!a.avatar().split("=")[0].equals(b.avatar().split("=")[0])||!a.name().isBlank()&&!b.name().isBlank()&&!a.name().equals(b.name());}
    public static String label(Source source){return switch(source(source).state()){case SIGNED_IN->"Signed in";case GUEST->"Guest";case UNKNOWN->"Not verified";};}
    public static final String SCRIPT="""
        (()=>{
          if(window!==window.top||location.origin!=='https://music.youtube.com'||document.readyState==='loading')return null;
          const visible=x=>!!x&&x.getClientRects().length>0;
          const first=selector=>[...document.querySelectorAll(selector)].find(visible);
          let logged=null;
          try{const value=window.ytcfg?.get?.('LOGGED_IN');if(typeof value==='boolean')logged=value;}catch(e){}
          const avatar=first('ytmusic-settings-button #avatar-btn,ytmusic-settings-button-renderer #avatar-btn,ytmusic-nav-bar #avatar-btn,ytmusic-nav-bar button#avatar,ytmusic-nav-bar tp-yt-paper-icon-button#avatar,ytmusic-settings-button #avatar,ytmusic-settings-button-renderer #avatar,button#avatar-btn,#avatar-btn');
          const avatarImg=avatar?.querySelector('img')||(avatar?.tagName==='IMG'?avatar:null)||first('ytmusic-settings-button img,ytmusic-settings-button-renderer img,ytmusic-nav-bar #avatar img');
          const header=first('ytmusic-active-account-header-renderer,yt-active-account-header-renderer,ytmusic-account-header-renderer,ytmusic-account-item-renderer[selected],ytmusic-multi-page-menu-renderer #account-header,yt-multi-page-menu-renderer #account-header');
          const n=header?.querySelector('#account-name,#channel-title,#name,yt-formatted-string#account-name')||first('ytmusic-active-account-header-renderer #account-name,yt-active-account-header-renderer #account-name,ytmusic-multi-page-menu-renderer #account-name,yt-multi-page-menu-renderer #account-name');
          const data=header?.data||header?.__data?.data||{};const active=data.activeAccountHeaderRenderer||data;const name=(visible(n)?n.textContent:active.accountName?.simpleText||active.accountName?.runs?.map(x=>x.text).join('')||active.channelTitle?.runs?.map(x=>x.text).join('')||'').trim();
          const sign=[...document.querySelectorAll('ytmusic-nav-bar a,ytmusic-nav-bar button,ytmusic-settings-button a,ytmusic-settings-button-renderer a')].find(x=>visible(x)&&(/sign in/i.test(x.innerText||x.getAttribute('aria-label')||'')||/accounts[.]google[.]com/.test(x.href||'')));
          if(logged===false||sign&&logged!==true)return {state:'GUEST',name:'',avatar:''};
          if(logged===true||header&&name||avatar&&avatarImg&&/googleusercontent[.]com/.test(avatarImg.currentSrc||avatarImg.src||'')){
            const img=header?.querySelector('img')||avatarImg;const button=document.querySelector('ytmusic-settings-button,ytmusic-settings-button-renderer');const bd=button?.data||button?.__data?.data||{};const thumbs=active.accountPhoto?.thumbnails||bd.avatar?.thumbnails||bd.thumbnail?.thumbnails||[];const image=[...thumbs].reverse().map(x=>x.url).find(x=>typeof x==='string'&&x.startsWith('https://'))||img?.currentSrc||img?.src||'';
            return {state:'SIGNED_IN',name,avatar:image};
          }
          return null;
        })()
        """;
    // Only used in a disposable, hidden profile browser. Never open menus on the playback page.
    public static final String DETAIL_SCRIPT="(async()=>{let first=("+SCRIPT+");if(first?.state==='GUEST'||first?.name&&first?.avatar)return first;const a=[...document.querySelectorAll('ytmusic-settings-button #avatar-btn,ytmusic-settings-button-renderer #avatar-btn,ytmusic-nav-bar #avatar-btn,ytmusic-nav-bar button#avatar,ytmusic-settings-button #avatar,ytmusic-settings-button-renderer #avatar,ytmusic-settings-button,ytmusic-settings-button-renderer')].find(x=>x.getClientRects().length);if(!a)return first;try{if(!window.__shatsuAccountMenuOpened){window.__shatsuAccountMenuOpened=true;a.click();}for(let i=0;i<4;i++){await new Promise(r=>setTimeout(r,350));const next=("+SCRIPT+");if(next?.name&&next?.avatar||next?.state==='GUEST')return next;if(next)first=next;}return first;}catch(e){return first;}})()";
    public static void observe(JsonElement raw){observe(Source.CATALOG,raw,epoch());}
    public static synchronized boolean observe(Source source,JsonElement raw,long expectedEpoch){
        if(expectedEpoch!=epoch)return false;
        try{
            if(raw==null||!raw.isJsonObject())return false;
            var o=raw.getAsJsonObject();State state=State.valueOf(o.get("state").getAsString());if(state==State.UNKNOWN)return false;
            String name=o.get("name").getAsString().strip(),avatar=Artwork.allowed(o.get("avatar").getAsString());
            if(name.length()>80||name.contains("@")||name.codePoints().anyMatch(Character::isISOControl))name="";
            View old=source(source);
            if(state==State.GUEST){name="";avatar="";}
            else if(name.isEmpty()&&!avatar.isEmpty()&&avatar.equals(old.avatar())&&old.state()==state)name=old.name();
            var next=new View(state,name,avatar);
            // Compare the last identity even if its display freshness expired.
            Evidence previous=observations.get(source);View prior=previous==null?UNKNOWN:previous.view();
            if(source==Source.CATALOG&&conflicts(next,prior)){librarySession++;observations.remove(Source.PLAYBACK);revision++;}
            if(source==Source.BROWSER&&(conflicts(next,prior)||conflicts(next,source(Source.CATALOG))||conflicts(next,source(Source.PLAYBACK)))){observations.remove(Source.CATALOG);observations.remove(Source.PLAYBACK);epoch++;librarySession++;revision++;}
            observations.put(source,new Evidence(next,System.nanoTime()));
            if(!next.equals(old)){revision++;org.slf4j.LoggerFactory.getLogger("Shatsu").info("Account evidence: {} {}",source,state);}
            return true;
        }catch(RuntimeException ignored){return false;}
    }
}
