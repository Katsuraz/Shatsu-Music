package io.github.katsuraz.shatsu.core;

/** Pure GUI-space placement shared by preview drag and resize. */
public final class HudPlacement {
    private HudPlacement(){}
    public record Axis(double start,Integer guide){}
    public static Axis snap(double start,int size,int total,int margin,boolean enabled,int otherStart,int otherSize){
        double min=Math.min(margin,Math.max(0,total-size)),max=Math.max(min,total-margin-size);
        double best=Math.max(min,Math.min(max,start)),distance=7;
        Integer guide=null;
        if(enabled){
            int[] anchors={margin,total/2,total-margin,otherStart,otherStart+otherSize/2,otherStart+otherSize};
            for(int i=0;i<anchors.length;i++){
                if(i>=3&&otherSize<=0)continue;
                int line=anchors[i];
                for(int edge=0;edge<3;edge++){
                    if(i<3&&edge!=i)continue;
                    double candidate=line-(edge==0?0:edge==1?size/2.0:size);
                    if(candidate<min-.5||candidate>max+.5)continue;
                    double d=Math.abs(start-candidate);
                    if(d<distance){distance=d;best=Math.max(min,Math.min(max,candidate));guide=line;}
                }
            }
        }
        return new Axis(best,guide);
    }
    public static int resizeWidth(int initial,double delta,int start,int total,int margin,int min,int max){
        int limit=Math.max(1,Math.min(max,total-margin-start));
        return Math.max(Math.min(min,limit),Math.min(limit,initial+(int)Math.round(delta)));
    }
}
