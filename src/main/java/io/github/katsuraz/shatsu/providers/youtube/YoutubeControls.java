package io.github.katsuraz.shatsu.providers.youtube;

/** Shared capability detection and dispatch for the actual player rather than wrapper elements. */
final class YoutubeControls {
    private YoutubeControls(){}
    static final String JS="""
        const player=document.querySelector('#movie_player');
        const media=player?.querySelector('video')||document.querySelector('video');
        function buttonFor(direction){
          const bar=document.querySelector('ytmusic-player-bar');
          if(!bar)return null;
          const selectors=direction==='next'?
            ['.next-button','#next-button','[aria-label="Next song"]','[aria-label="Next"]','[title="Next"]']:
            ['.previous-button','.prev-button','#previous-button','#prev-button','[aria-label="Previous song"]','[aria-label="Previous"]','[title="Previous"]'];
          for(const selector of selectors){
            const root=bar.querySelector(selector);
            if(!root)continue;
            const button=root.shadowRoot?.querySelector('button')||root.querySelector('button')||root;
            if(root.disabled||button.disabled||root.hasAttribute('disabled')||button.hasAttribute('disabled')||
               root.getAttribute('aria-disabled')==='true'||button.getAttribute('aria-disabled')==='true')continue;
            return button;
          }
          return null;
        }
        function playerList(){
          try{
            const list=player?.getPlaylist?.(),index=player?.getPlaylistIndex?.();
            if(Array.isArray(list)&&Number.isInteger(index)&&index>=0&&index<list.length)return {list,index};
          }catch(e){}
          return null;
        }
        function canMove(direction){
          const q=playerList(),delta=direction==='next'?1:-1;
          const method=direction==='next'?'nextVideo':'previousVideo';
          return !!(buttonFor(direction)||q&&q.index+delta>=0&&q.index+delta<q.list.length&&(typeof player.playVideoAt==='function'||typeof player[method]==='function')||!q&&typeof player?.[method]==='function'||direction==='previous'&&media&&media.currentTime>=4);
        }
        function move(direction){
          const q=playerList(),delta=direction==='next'?1:-1,method=direction==='next'?'nextVideo':'previousVideo';
          if(q&&q.index+delta>=0&&q.index+delta<q.list.length){
            try{if(typeof player.playVideoAt==='function'){player.playVideoAt(q.index+delta);return true;}
              if(typeof player[method]==='function'){player[method]();return true;}}catch(e){}
          }
          const button=buttonFor(direction);
          if(button){button.click();return true;}
          if(!q&&typeof player?.[method]==='function'){try{player[method]();return true;}catch(e){}}
          if(direction==='previous'&&media&&media.currentTime>=4){media.currentTime=0;return true;}
          return false;
        }
        function getVolume(){
          const route=window.__shatsuAcousticRoute?.route;
          if(route?.owns&&!route.compatible&&route.el===media&&!media.muted&&Math.abs(media.volume-route.nativeVolume)<.00001)return Math.round(route.userVolume*100);
          try{
            if(typeof player?.getVolume==='function'){
              const value=player.getVolume();
              if(Number.isFinite(value))return player.isMuted?.()?0:Math.round(Math.max(0,Math.min(100,value)));
            }
          }catch(e){}
          return media?media.muted?0:Math.round(media.volume*100):-1;
        }
        function setVolume(value){
          window.__shatsuAcousticRoute?.release?.();
          value=Math.max(0,Math.min(100,value));
          if(typeof player?.setVolume==='function'&&typeof player?.getVolume==='function'){
            player.setVolume(value);
            if(value>0&&player.isMuted?.()&&typeof player.unMute==='function')player.unMute();
            if(value===0&&typeof player.mute==='function')player.mute();
            return true;
          }
          if(!media)return false;
          media.volume=value/100;media.muted=value===0;return true;
        }
        """;
}
