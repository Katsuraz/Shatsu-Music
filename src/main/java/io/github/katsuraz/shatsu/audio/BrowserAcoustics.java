package io.github.katsuraz.shatsu.audio;

/** Opt-in browser effects. Never modifies the browser's networking, ad rules or player volume. */
public final class BrowserAcoustics {
    private BrowserAcoustics(){}
    private static final String SCRIPT="""
        function shatsuAcoustics(enabled,cutoff,wet){
          try{
            const media=document.querySelector('#movie_player video')||document.querySelector('video');
            const old=window.__shatsuAcoustics;
            if(!enabled&&!old)return 'off';
            if(!media)return 'waiting';
            let state=old;
            if(!state){
              if(!enabled||!media.currentSrc.startsWith('blob:'+location.origin+'/'))return 'unsupported';
              const AC=window.AudioContext||window.webkitAudioContext;if(!AC)return 'unsupported';
              const ctx=new AC();
              state={ctx,graphs:new WeakMap(),count:0};
              Object.defineProperty(window,'__shatsuAcoustics',{value:state,configurable:true});
              if(ctx.state!=='running'){ctx.resume().catch(()=>{});return 'waiting';}
            }
            const ctx=state.ctx;
            if(ctx.state!=='running'){if(enabled)ctx.resume().catch(()=>{});return 'waiting';}
            let graph=state.graphs.get(media);
            if(!graph){
              if(!enabled)return 'off';
              if(!media.currentSrc.startsWith('blob:'+location.origin+'/')||state.count>=4)return 'unsupported';
              // Prepare every node before rerouting the media element.
              const low=ctx.createBiquadFilter(),dry=ctx.createGain(),wetGain=ctx.createGain(),reverb=ctx.createConvolver();
              low.type='lowpass';low.frequency.value=20000;low.Q.value=.1;dry.gain.value=1;wetGain.gain.value=0;
              const length=Math.floor(ctx.sampleRate*.8),buffer=ctx.createBuffer(2,length,ctx.sampleRate);
              let seed=12345;
              for(let ch=0;ch<2;ch++){const samples=buffer.getChannelData(ch);for(let i=0;i<length;i++){seed=(Math.imul(seed,1664525)+1013904223)|0;samples[i]=(seed/2147483648)*Math.pow(1-i/length,3)*.25;}}
              reverb.buffer=buffer;low.connect(dry);dry.connect(ctx.destination);low.connect(reverb);reverb.connect(wetGain);wetGain.connect(ctx.destination);
              const source=ctx.createMediaElementSource(media);
              source.connect(low);
              graph={source,low,dry,wetGain};state.graphs.set(media,graph);state.count++;
            }
            const mix=enabled&&media.currentSrc.startsWith('blob:'+location.origin+'/')?Math.max(0,Math.min(.30,wet)):0;
            const hz=enabled&&media.currentSrc.startsWith('blob:'+location.origin+'/')?Math.max(1200,Math.min(20000,cutoff)):20000;
            const now=ctx.currentTime;
            graph.low.frequency.setTargetAtTime(hz,now,.12);
            graph.dry.gain.setTargetAtTime(1-mix*.55,now,.12);
            graph.wetGain.gain.setTargetAtTime(mix,now,.16);
            return enabled&&mix>0?'active':'dry';
          }catch(e){return 'error';}
        }
        """;
    public static String apply(AcousticProfile profile){
        var mix=profile.mix();
        return SCRIPT+" const acousticStatus=shatsuAcoustics("+(profile.preset()!=AcousticProfile.Preset.OFF)+","+mix.cutoff()+","+mix.wet()+");";
    }
}
