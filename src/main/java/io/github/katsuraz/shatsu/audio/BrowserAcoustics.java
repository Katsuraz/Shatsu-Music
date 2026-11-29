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
              if(r.owns&&!r.compatible){try{r.el.muted=r.originalMute;}catch(e){}}
              for(const n of r.nodes)try{n.disconnect()}catch(e){}
              for(const t of r.stream.getTracks())try{t.stop()}catch(e){}
            };
            window.__shatsuAcousticRoute=s;
            window.addEventListener('pagehide',s.release,{once:true});
          }
          const el=document.querySelector('#movie_player video')||document.querySelector('video');
          if(!enabled||!el||el.paused||el.ended||document.querySelector('.ad-showing,.ad-interrupting')){
            s.release();return enabled?'waiting':'off';
          }
          if(s.route&&(s.route.el!==el||s.route.compatible!==compatible))s.release();
          const now=performance.now();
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
                s.route={el,stream,nodes,meter,dryFilter,dry,master,channels,compatible,samples:new Float32Array(meter.fftSize),born:now,lastSignal:0,owns:false,originalMute:el.muted};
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
              r.originalMute=el.muted;r.owns=true;if(!compatible)el.muted=true;
            }else if((compatible?el.muted:!el.muted)||now-r.lastSignal>4500){s.release();s.retry=now+3000;return 'dry';}
            const set=(p,v)=>{p.cancelScheduledValues(ctx.currentTime);p.setTargetAtTime(v,ctx.currentTime,.045);};
            const cutoff=hf=>Math.min(ctx.sampleRate*.48,250+19750*Math.pow(Math.max(0,Math.min(1,hf)),2.2));
            const wet=Array.from({length:4},(_,i)=>Math.min(strength>=3?.9:.48,Math.max(0,values[i]*gains[i]*strength)));
            const total=Math.hypot(...wet),cap=compatible?.32:strength>=3?1:.55,scale=total>cap?cap/total:1;
            set(r.dryFilter.frequency,cutoff(1-(1-values[8])*(strength>=3?1:.8)));set(r.dry.gain,compatible?0:values[9]*(1-Math.min(.18,total*.15)));
            for(let i=0;i<4;i++){set(r.channels[i].filter.frequency,cutoff(values[4+i]));set(r.channels[i].gain.gain,wet[i]*scale);}
            set(r.master.gain,el.volume);
            return compatible?'compatible':'active';
          }catch(e){s.release();s.retry=now+5000;return 'error';}
        }
        """;
    public static String expression(AcousticProfile profile){return "(()=>{"+apply(profile)+"return acousticStatus;})()";}
    public static String apply(AcousticProfile profile){
        var p=profile.effectivePhysics();double strength=switch(profile.preset()){case OFF->0;case SUBTLE->.8;case BALANCED->1.6;case IMMERSIVE->3.2;case CINEMATIC->3.8;};
        boolean enabled=p!=null&&strength>0;
        return SCRIPT+" const acousticStatus=shatsuAcoustics("+enabled+","+(enabled?Arrays.toString(p.coefficients()):"[]")+","+(enabled?Arrays.toString(p.gains()):"[]")+","+strength+","+profile.mediaCompatibility()+");";
    }
}
