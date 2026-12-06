package io.github.katsuraz.shatsu.audio;

public final class AcousticProfile {
    public enum Preset { OFF, SUBTLE, BALANCED, IMMERSIVE, CINEMATIC }
    public enum Environment { OPEN, CANOPY, SHELTERED, UNDERWATER }
    /** A leaf canopy is partial shelter; solid overhead blocks remain enclosed shelter. */
    public static Environment classifyEnvironment(boolean underwater,boolean skyVisible,boolean leafCanopy){
        if(underwater)return Environment.UNDERWATER;
        if(leafCanopy)return Environment.CANOPY;
        return skyVisible?Environment.OPEN:Environment.SHELTERED;
    }
    public record Mix(double cutoff,double wet){}
    public record Physics(float[] coefficients,float[] gains){public Physics{coefficients=coefficients.clone();gains=gains.clone();}public float[] coefficients(){return coefficients.clone();}public float[] gains(){return gains.clone();}}
    public record Spectrum(String track,float[] bands,long at){public Spectrum{bands=bands.clone();}public float[] bands(){return bands.clone();}}
    private volatile Spectrum spectrum,localSpectrum;private volatile boolean spectrumDemand;
    public boolean spectrumDemand(){return spectrumDemand;}
    public void spectrumDemand(boolean value){spectrumDemand=value;if(!value)localSpectrum=null;}
    public void observeLocalSpectrum(String track,float[] bands,long now){if(track==null||!track.matches("[0-9a-f-]{36}")||bands==null||bands.length!=12)return;for(float v:bands)if(!Float.isFinite(v)||v<0||v>1)return;localSpectrum=new Spectrum(track,bands,now);}
    public void clearLocalSpectrum(String track){var s=localSpectrum;if(s!=null&&s.track().equals(track))localSpectrum=null;}
    public void clearSpectrum(){spectrum=null;}
    public Spectrum spectrum(String track,long now){Spectrum s=track!=null&&track.length()==36?localSpectrum:spectrum;return s!=null&&s.track().equals(track)&&now-s.at()>=0&&now-s.at()<1_500_000_000L?s:null;}
    public void observeSpectrum(com.google.gson.JsonObject o,long now){try{String id=o.get("track").getAsString();var a=o.getAsJsonArray("bands");if(!id.matches("[A-Za-z0-9_-]{11}")||a.size()!=12){clearSpectrum();return;}float[] bands=new float[12];for(int i=0;i<12;i++){float f=a.get(i).getAsFloat();if(!Float.isFinite(f)||f<0||f>1){clearSpectrum();return;}bands[i]=f;}spectrum=new Spectrum(id,bands,now);}catch(RuntimeException e){clearSpectrum();}}
    private volatile Physics physics;
    private volatile boolean worldActive,mediaCompatibility;
    public void mediaCompatibility(boolean value){mediaCompatibility=value;}
    public boolean mediaCompatibility(){return mediaCompatibility;}
    public String routeName(){return mediaCompatibility?"Reverb only":"Full + media";}
    public void toggleRoute(){mediaCompatibility=!mediaCompatibility;}
    public void worldActive(boolean value){worldActive=value;}
    public boolean worldActive(){return worldActive;}
    /** Environment estimate, explicitly distinct from measured SPR coefficients. */
    public Physics effectivePhysics(){if(!worldActive||preset==Preset.OFF||physicsStatus.equals("Sound Physics disabled"))return null;Physics p=physics;if(p!=null)return p;
        // Four-band estimate, never reported as real Sound Physics. Dry in open air.
        float[] values=switch(environment){case OPEN->new float[]{0,0,0,0,1,1,1,1,1,1};case CANOPY->new float[]{.035f,.065f,.075f,.05f,.96f,.92f,.88f,.84f,.90f,.98f};case SHELTERED->new float[]{.12f,.21f,.24f,.16f,.85f,.72f,.61f,.5f,.72f,.94f};case UNDERWATER->new float[]{.06f,.12f,.16f,.12f,.35f,.25f,.18f,.1f,.16f,.85f};};
        return new Physics(values,new float[]{.4f,.5f,.55f,.5f});
    }
    public String routeStatus(){return status;}
    public String sourceStatus(){if(preset==Preset.OFF)return "Effects off";if(!worldActive)return "Waiting for world/playback";return physics==null?"Estimated acoustics • "+physicsStatus:physicsStatus;}
    private volatile String physicsStatus="Waiting for Sound Physics";
    public Physics physics(){return physics;}
    public String physicsStatus(){return physicsStatus;}
    public void clearPhysics(String reason){physics=null;physicsStatus=reason;}
    public void physics(float[] values,float[] gains){
        if(values.length!=10||gains.length!=4){clearPhysics("Invalid probe");return;}
        float[] a=values.clone(),b=gains.clone();
        for(int i=0;i<a.length;i++){if(!Float.isFinite(a[i])){clearPhysics("Invalid probe");return;}a[i]=Math.max(0,Math.min(1,a[i]));}
        for(int i=0;i<b.length;i++){if(!Float.isFinite(b[i])){clearPhysics("Invalid reverb");return;}b[i]=Math.max(0,Math.min(1,b[i]));}
        physics=new Physics(a,b);physicsStatus="Sound Physics live";
    }
    private volatile Preset preset=Preset.OFF;
    private volatile Environment environment=Environment.OPEN;
    private volatile String status="Off • original audio";
    public Preset preset(){return preset;}
    public void set(Preset value){preset=value==null?Preset.OFF:value;if(preset==Preset.OFF){physics=null;clearSpectrum();status="Off • original audio";}else status="Waiting for audio";}
    public void cycle(){set(Preset.values()[(preset.ordinal()+1)%Preset.values().length]);}
    public Environment environment(){return environment;}
    public void environment(Environment value){environment=value==null?Environment.OPEN:value;}
    public String status(){return status;}
    public void status(String value){status=switch(value){case "active"->physics!=null?"Sound Physics routed":"Full estimated acoustics routed";case "compatible"->"Media-safe reverb • native audio preserved";case "checking"->"Checking captured audio";case "dry"->"Dry audio";case "waiting"->"Waiting for audio";case "unsupported"->"Unsupported media • original audio";case "error"->"Effects unavailable • reselect song";default->"Off • original audio";};}
    public Mix mix(){
        double strength=switch(preset){case OFF->0;case SUBTLE->.35;case BALANCED->.65;case IMMERSIVE->.85;case CINEMATIC->1;};
        return switch(environment){
            case OPEN->new Mix(20000,0);
            case CANOPY->new Mix(20000-4000*strength,.09*strength);
            case SHELTERED->new Mix(20000-13000*strength,.30*strength);
            case UNDERWATER->new Mix(20000-18800*strength,.20*strength);
        };
    }
}
