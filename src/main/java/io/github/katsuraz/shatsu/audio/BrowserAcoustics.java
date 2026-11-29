package io.github.katsuraz.shatsu.audio;

import java.util.Arrays;

/** Reversible stream capture; do not take over an element until real PCM is observed. */
public final class BrowserAcoustics {
    private BrowserAcoustics(){}
    private static final String SCRIPT="""
        function shatsuAcoustics(enabled,values,gains,strength,compatible){
          let s=window.__shatsuAcousticRoute;
          if(!s){
            if(!enabled)return 'off';
            s={ctx:null,route:null,retry:0};
            s.release=()=>{
              const r=s.route;s.route=null;if(!r)return;
              try{r.master.gain.value=0;}catch(e){}
              if(r.owns&&!r.compatible){try{if(Math.abs(r.el.volume-r.nativeVolume)<.00001)r.el.volume=r.userVolume;}catch(e){}}
              for(const n of r.nodes)try{n.disconnect()}catch(e){}
              for(const t of r.stream.getTracks())try{t.stop()}catch(e){}
            };
            window.__shatsuAcousticRoute=s;
            window.addEventListener('pagehide',s.release,{once:true});
          }
          const el=document.querySelector('#movie_player video')||document.querySelector('video');
          if(!enabled||!el||el.paused||el.ended||document.querySelector('.ad-showing,.ad-interrupting')){
            s.release();if(el?.paused&&!document.querySelector('.ad-showing,.ad-interrupting'))try{if(navigator.mediaSession)navigator.mediaSession.playbackState=el.ended?'none':'paused';}catch(e){}return enabled?'waiting':'off';
          }
          if(s.route&&(s.route.el!==el||s.route.compatible!==compatible))s.release();
          const now=performance.now();
          const player=document.querySelector('#movie_player');
          const trackId=player?.getVideoData?.()?.video_id||new URL(location.href).searchParams.get('v')||'';
          if(s.route&&s.route.trackId!==trackId)s.release();
          try{
            if(!s.route){
              if(now<s.retry)return 'waiting';
              if(el.muted||el.volume===0)return 'dry';
              if(typeof el.captureStream!=='function')return 'unsupported';
              const AC=window.AudioContext||window.webkitAudioContext;if(!AC)return 'unsupported';
              if(!s.ctx||s.ctx.state==='closed')s.ctx=new AC({latencyHint:'interactive'});
              if(s.ctx.state!=='running'){s.ctx.resume().catch(()=>{});return 'waiting';}
              const stream=el.captureStream();
              if(!stream.getAudioTracks().length){stream.getTracks().forEach(t=>t.stop());s.retry=now+4000;return 'unsupported';}
              const ctx=s.ctx,nodes=[];
              try{
                const node=n=>{nodes.push(n);return n;};
                const source=node(ctx.createMediaStreamSource(stream)),meter=node(ctx.createAnalyser()),dryFilter=node(ctx.createBiquadFilter()),dry=node(ctx.createGain()),master=node(ctx.createGain()),limiter=node(ctx.createDynamicsCompressor());
                meter.fftSize=1024;source.connect(meter);dryFilter.type='lowpass';dryFilter.Q.value=.35;source.connect(dryFilter);dryFilter.connect(dry);dry.connect(master);
                master.gain.value=0;limiter.threshold.value=-4;limiter.ratio.value=6;master.connect(limiter);limiter.connect(ctx.destination);
                const channels=[.15,.55,1.68,4.142].map((seconds,index)=>{
                  const filter=node(ctx.createBiquadFilter()),convolver=node(ctx.createConvolver()),gain=node(ctx.createGain());
                  filter.type='lowpass';filter.Q.value=.2;gain.gain.value=0;convolver.normalize=false;
                  const count=Math.max(1,Math.floor(ctx.sampleRate*seconds)),impulse=ctx.createBuffer(2,count,ctx.sampleRate);
                  for(let ch=0;ch<2;ch++){
                    const data=impulse.getChannelData(ch);let seed=4271+index*127+ch*379,energy=0;
                    for(let i=0;i<count;i++){seed=(Math.imul(seed,1664525)+1013904223)>>>0;const t=i/ctx.sampleRate;data[i]=(seed/2147483648-1)*Math.exp(-6.9*t/seconds)*Math.min(1,t*250);energy+=data[i]*data[i];}
                    const norm=1/Math.sqrt(Math.max(energy,1e-8));for(let i=0;i<count;i++)data[i]*=norm;
                  }
                  convolver.buffer=impulse;source.connect(filter);filter.connect(convolver);convolver.connect(gain);gain.connect(master);return {filter,gain};
                });
                s.route={el,stream,nodes,meter,dryFilter,dry,master,channels,compatible,trackId,userVolume:el.volume,nativeVolume:el.volume,samples:new Float32Array(meter.fftSize),born:now,lastSignal:0,owns:false};
              }catch(e){for(const n of nodes)try{n.disconnect()}catch(_){}stream.getTracks().forEach(t=>t.stop());throw e;}
              return 'checking';
            }
            const r=s.route,ctx=s.ctx;
            if(ctx.state!=='running'||!r.stream.getAudioTracks().some(t=>t.readyState==='live'&&!t.muted)){
              if(now-r.born>2500){s.release();s.retry=now+5000;}return 'checking';
            }
            r.meter.getFloatTimeDomainData(r.samples);let energy=0;for(const x of r.samples)energy+=x*x;
            if(Math.sqrt(energy/r.samples.length)>.0002)r.lastSignal=now;
            if(!r.owns){
              if(!r.lastSignal){if(now-r.born>3500){s.release();s.retry=now+6000;}return 'checking';}
              if(el.muted){s.release();return 'dry';}
              r.userVolume=el.volume;r.nativeVolume=compatible?r.userVolume:r.userVolume*.06;
              r.owns=true;if(!compatible)el.volume=r.nativeVolume;
            }else if(el.muted||now-r.lastSignal>4500||!compatible&&Math.abs(el.volume-r.nativeVolume)>.00001){s.release();s.retry=now+800;return 'dry';}
            const set=(p,v)=>{p.cancelScheduledValues(ctx.currentTime);p.setTargetAtTime(v,ctx.currentTime,.045);};
            const cutoff=hf=>Math.min(ctx.sampleRate*.48,250+19750*Math.pow(Math.max(0,Math.min(1,hf)),2.2));
            const wet=Array.from({length:4},(_,i)=>Math.min(strength>=3?.9:.48,Math.max(0,values[i]*gains[i]*strength)));
            const total=Math.hypot(...wet),cap=compatible?.55:strength>=3?1:.55,scale=total>cap?cap/total:1;
            set(r.dryFilter.frequency,cutoff(1-(1-values[8])*(strength>=3?1:.8)));set(r.dry.gain,compatible?0:values[9]*(1-Math.min(.18,total*.15)));
            for(let i=0;i<4;i++){set(r.channels[i].filter.frequency,cutoff(values[4+i]));set(r.channels[i].gain.gain,wet[i]*scale);}
            // Preserve a genuinely playing, unmuted media element and its OS metadata.
            // CaptureStream is specified to be independent of element volume.
            // Native dry bleed is only 6%; compensate the processed dry gain for it.
            set(r.master.gain,compatible?el.volume:r.userVolume*.94);
            try{
              const ms=navigator.mediaSession;
              if(ms&&trackId&&Number.isFinite(el.duration)&&el.duration>0&&Number.isFinite(el.currentTime)){
                ms.playbackState=el.paused?'paused':'playing';
                ms.setPositionState({duration:el.duration,position:Math.min(el.duration,Math.max(0,el.currentTime)),playbackRate:el.playbackRate||1});
              }
            }catch(e){}
            return compatible?'compatible':'active';
          }catch(e){s.release();s.retry=now+5000;return 'error';}
        }
        """;
    public static String expression(AcousticProfile profile){return "(()=>{"+apply(profile)+"return acousticStatus;})()";}
    public static String measuredExpression(AcousticProfile profile){return "(()=>{"+apply(profile)+"const r=window.__shatsuAcousticRoute?.route;const result={status:acousticStatus};if(r?.owns&&r.meter&&(acousticStatus==='active'||acousticStatus==='compatible')){const v=new Uint8Array(r.meter.frequencyBinCount);r.meter.getByteFrequencyData(v);const bars=[];for(let i=0;i<12;i++){const lo=Math.min(v.length-1,Math.floor(Math.pow(v.length,i/12))),hi=Math.min(v.length,Math.max(lo+1,Math.ceil(Math.pow(v.length,(i+1)/12))));let sum=0;for(let j=lo;j<hi;j++)sum+=v[j]*v[j];bars.push(Math.sqrt(sum/(hi-lo))/255);}result.track=r.trackId;result.bands=bars;}return result;})()";}
    public static String apply(AcousticProfile profile){
        var p=profile.effectivePhysics();double strength=switch(profile.preset()){case OFF->0;case SUBTLE->.8;case BALANCED->1.6;case IMMERSIVE->3.2;case CINEMATIC->3.8;};
        boolean enabled=p!=null&&strength>0;
        return SCRIPT+" const acousticStatus=shatsuAcoustics("+enabled+","+(enabled?Arrays.toString(p.coefficients()):"[]")+","+(enabled?Arrays.toString(p.gains()):"[]")+","+strength+","+profile.mediaCompatibility()+");";
    }
}
