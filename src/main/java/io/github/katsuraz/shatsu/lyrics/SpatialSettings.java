package io.github.katsuraz.shatsu.lyrics;

/** Independent, bounded world-lyric appearance. No shared HUD visibility or style state. */
public final class SpatialSettings {
    private boolean enabled;
    private int preset,placement,layout,visualMotion,colorMode,effect,exit,type,curve,intensity,spread,coverage,sceneContext;
    public double coverage(){return new double[]{360,240,120}[coverage];}
    public int sceneContext(){return sceneContext;}
    public int preset(){return preset;}public int placement(){return placement;}public int layout(){return layout;}public int visualMotion(){return visualMotion;}public int colorMode(){return colorMode;}public int effect(){return effect;}public int exit(){return exit;}public int type(){return type;}public int curve(){return curve;}
    public double intensity(){return new double[]{1,.45,1.5}[intensity];}public double spread(){return new double[]{1,.6,1.5}[spread];}
    public void selectPreset(int n){preset=limit(n,SpatialDesign.PRESETS.length-1);if(preset==0)return;var s=SpatialDesign.preset(preset);placement=s.placement();layout=s.layout();visualMotion=s.motion();colorMode=s.color();effect=s.effect();exit=s.exit();type=s.type();curve=s.curve();}
    public boolean headingLocked(){return fixed()||placement==10||SpatialDesign.immersive(placement);}
    private int distance=2,size=2,height=2,side=2,anchor,shader,depth,color,opacity,shadow,motion,spacing,width,context,karaoke,align,timing,heading;
    public static final String[] LABELS={"Enabled","Distance","Text size","Elevation","Horizontal offset","Anchor","Shader fallback","Depth","Highlight","Opacity","Shadow","Motion","Line spacing","Line width","Next verse","Karaoke","Alignment","Timing offset","Heading offset","Preset","Placement","Layout","Animation","Color mode","Effect","Exit animation","Typography","Easing","Intensity","Spread","Scene coverage","Scene verses"};
    private static final int[] COLORS={0xc39aff,0x89e3ff,0xffffff,0xffc18b,0x9be4ac};
    private static int limit(int v,int max){return Math.max(0,Math.min(max,v));}
    public boolean enabled(){return enabled;}
    public void toggle(){enabled=!enabled;}
    public float distance(){return new float[]{12,20,28,42,60}[distance];}
    public float scale(){return new float[]{.55f,.78f,1f,1.3f,1.65f}[size];}
    public double elevation(){return new double[]{-.05,.10,.24,.38,.55}[height];}
    public double lateral(){return (side-2)*.12;}
    public boolean fixed(){return anchor==1;}
    public boolean fallback(){return shader==0;}
    public boolean through(){return depth==1;}
    public int color(){return COLORS[color];}
    public int alpha(){return new int[]{255,210,160,110}[opacity];}
    public boolean shadow(){return shadow==0;}
    public int motion(){return motion;}
    public float spacing(){return new float[]{14,20,26}[spacing];}
    public int width(){return new int[]{260,180,340}[width];}
    public boolean next(){return context==0;}
    public boolean karaoke(){return karaoke==0;}
    public int alignment(){return align;}
    public int offset(){return timing*100;}
    public double heading(){return Math.toRadians(heading*15);}
    public String value(int i){return switch(i){
        case 0->enabled?"ON":"OFF";case 1->Math.round(distance())+" blocks";case 2->new String[]{"XS","Small","Medium","Large","XL"}[size];
        case 3->new String[]{"Lowest","Low","Mid","High","Highest"}[height];case 4->new String[]{"Far left","Left","Center","Right","Far right"}[side];
        case 5->SpatialDesign.immersive(placement)?"World bearing":fixed()?"Fixed heading":"Follow view";case 6->fallback()?"Shader safe":"World render";case 7->through()?"See through":"Occluded";
        case 8->new String[]{"Lavender","Ice","White","Amber","Mint"}[color];case 9->Math.round(alpha()*100/255f)+"%";case 10->shadow()?"ON":"OFF";
        case 11->new String[]{"Slide","Static","Float"}[motion];case 12->new String[]{"Compact","Normal","Wide"}[spacing];case 13->new String[]{"Normal","Narrow","Wide"}[width];
        case 14->next()?"ON":"OFF";case 15->karaoke()?"ON":"OFF";case 16->new String[]{"Center","Left","Right"}[align];
        case 17->String.format(java.util.Locale.ROOT,"%+.1fs",offset()/1000.0);case 18->(heading*15)+"°";case 19->SpatialDesign.PRESETS[preset];case 20->SpatialDesign.PLACEMENTS[placement];case 21->SpatialDesign.LAYOUTS[layout];case 22->SpatialDesign.MOTIONS[visualMotion];case 23->SpatialDesign.COLORS[colorMode];case 24->SpatialDesign.EFFECTS[effect];case 25->SpatialDesign.EXITS[exit];case 26->SpatialDesign.TYPE[type];case 27->SpatialDesign.CURVES[curve];case 28->new String[]{"Normal","Soft","Strong"}[intensity];case 29->new String[]{"Normal","Narrow","Wide"}[spread];case 30->(int)coverage()+"°";case 31->new String[]{"Nearby verses","Current only","Extended"}[sceneContext];default->"";};}
    public void cycle(int i){if(i>=20)preset=0;switch(i){case 0->toggle();case 1->distance=(distance+1)%5;case 2->size=(size+1)%5;case 3->height=(height+1)%5;case 4->side=(side+1)%5;case 5->anchor=1-anchor;case 6->shader=1-shader;case 7->depth=1-depth;case 8->color=(color+1)%5;case 9->opacity=(opacity+1)%4;case 10->shadow=1-shadow;case 11->motion=(motion+1)%3;case 12->spacing=(spacing+1)%3;case 13->width=(width+1)%3;case 14->context=1-context;case 15->karaoke=1-karaoke;case 16->align=(align+1)%3;case 17->timing=timing>=10?-10:timing+1;case 18->heading=heading>=6?-6:heading+1;case 19->selectPreset((preset+1)%SpatialDesign.PRESETS.length);case 20->placement=(placement+1)%SpatialDesign.PLACEMENTS.length;case 21->layout=(layout+1)%SpatialDesign.LAYOUTS.length;case 22->visualMotion=(visualMotion+1)%SpatialDesign.MOTIONS.length;case 23->colorMode=(colorMode+1)%SpatialDesign.COLORS.length;case 24->effect=(effect+1)%SpatialDesign.EFFECTS.length;case 25->exit=(exit+1)%SpatialDesign.EXITS.length;case 26->type=(type+1)%SpatialDesign.TYPE.length;case 27->curve=(curve+1)%SpatialDesign.CURVES.length;case 28->intensity=(intensity+1)%3;case 29->spread=(spread+1)%3;case 30->coverage=(coverage+1)%3;case 31->sceneContext=(sceneContext+1)%3;}}
    public record Preferences(boolean enabled,int distance,int size,int height,int side,int anchor,int shader,int depth,int color,int opacity,int shadow,int motion,int spacing,int width,int context,int karaoke,int align,int timing,int heading,int preset,int placement,int layout,int visualMotion,int colorMode,int effect,int exit,int type,int curve,int intensity,int spread,int coverage,int sceneContext){}
    public Preferences preferences(){return new Preferences(enabled,distance,size,height,side,anchor,shader,depth,color,opacity,shadow,motion,spacing,width,context,karaoke,align,timing,heading,preset,placement,layout,visualMotion,colorMode,effect,exit,type,curve,intensity,spread,coverage,sceneContext);}
    public void restore(Preferences p){if(p==null)return;enabled=p.enabled();distance=limit(p.distance(),4);size=limit(p.size(),4);height=limit(p.height(),4);side=limit(p.side(),4);anchor=limit(p.anchor(),1);shader=limit(p.shader(),1);depth=limit(p.depth(),1);color=limit(p.color(),4);opacity=limit(p.opacity(),3);shadow=limit(p.shadow(),1);motion=limit(p.motion(),2);spacing=limit(p.spacing(),2);width=limit(p.width(),2);context=limit(p.context(),1);karaoke=limit(p.karaoke(),1);align=limit(p.align(),2);timing=Math.max(-10,Math.min(10,p.timing()));heading=Math.max(-6,Math.min(6,p.heading()));preset=limit(p.preset(),SpatialDesign.PRESETS.length-1);placement=limit(p.placement(),SpatialDesign.PLACEMENTS.length-1);layout=limit(p.layout(),SpatialDesign.LAYOUTS.length-1);visualMotion=limit(p.visualMotion(),SpatialDesign.MOTIONS.length-1);colorMode=limit(p.colorMode(),SpatialDesign.COLORS.length-1);effect=limit(p.effect(),SpatialDesign.EFFECTS.length-1);exit=limit(p.exit(),SpatialDesign.EXITS.length-1);type=limit(p.type(),SpatialDesign.TYPE.length-1);curve=limit(p.curve(),SpatialDesign.CURVES.length-1);intensity=limit(p.intensity(),2);spread=limit(p.spread(),2);coverage=limit(p.coverage(),2);sceneContext=limit(p.sceneContext(),2);}
    public void reset(){boolean on=enabled;restore(new SpatialSettings().preferences());enabled=on;}
    public void migrate(boolean on,int c,int s,int h,int d,int a,boolean f){enabled=on;color=limit(c,4);size=limit(s+1,4);height=limit(h+1,4);distance=d==1?1:d==2?3:2;anchor=limit(a,1);shader=f?0:1;}
}
