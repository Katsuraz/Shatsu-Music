package io.github.katsuraz.shatsu.audio;

public final class AcousticProfile {
    public enum Preset { OFF, SUBTLE, BALANCED, IMMERSIVE, CINEMATIC }
    public enum Environment { OPEN, SHELTERED, UNDERWATER }
    public record Mix(double cutoff,double wet){}
    private volatile Preset preset=Preset.OFF;
    private volatile Environment environment=Environment.OPEN;
    private volatile String status="Off • original audio";
    public Preset preset(){return preset;}
    public void set(Preset value){preset=value==null?Preset.OFF:value;if(preset==Preset.OFF)status="Off • original audio";}
    public void cycle(){set(Preset.values()[(preset.ordinal()+1)%Preset.values().length]);}
    public Environment environment(){return environment;}
    public void environment(Environment value){environment=value==null?Environment.OPEN:value;}
    public String status(){return status;}
    public void status(String value){status=switch(value){case "active"->"Effects active";case "dry"->"Dry audio";case "waiting"->"Waiting for audio";case "unsupported"->"Unsupported media • original audio";case "error"->"Effects unavailable • reselect song";default->"Off • original audio";};}
    public Mix mix(){
        double strength=switch(preset){case OFF->0;case SUBTLE->.35;case BALANCED->.65;case IMMERSIVE->.85;case CINEMATIC->1;};
        return switch(environment){
            case OPEN->new Mix(20000,0);
            case SHELTERED->new Mix(20000-13000*strength,.30*strength);
            case UNDERWATER->new Mix(20000-18800*strength,.20*strength);
        };
    }
}
