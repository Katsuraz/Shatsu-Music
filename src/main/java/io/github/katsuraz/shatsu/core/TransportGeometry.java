package io.github.katsuraz.shatsu.core;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/** Centered, coverage-antialiased UI glyph masks. Rasterize once; draw horizontal spans only. */
public final class TransportGeometry {
    private TransportGeometry(){}
    public record Span(int left,int y,int right,int alpha){}
    private static final int SAMPLES=16,STEPS=64;
    private static final ConcurrentHashMap<Integer,List<Span>> CIRCLES=new ConcurrentHashMap<>();
    private static final List<Span> PLAY=raster(10,(x,y)->triangle(x,y,-3.5,7,6));
    private static final List<Span> PAUSE=raster(10,(x,y)->Math.abs(y)<6&&Math.abs(x)>=1.5&&Math.abs(x)<5);
    private static final List<Span> PREVIOUS=raster(10,(x,y)->previous(x,y));
    private static final List<Span> NEXT=raster(10,(x,y)->previous(-x,y));
    private static final List<Span> SHUFFLE=raster(10,(x,y)->shuffleShape(x,y));
    private static final List<Span> REPEAT=raster(10,(x,y)->repeatShape(x,y));
    private static final List<Span> REPEAT_ONE=raster(10,(x,y)->repeatOneShape(x,y));
    private static final List<Span> CHEVRON_RIGHT=raster(4,TransportGeometry::chevronRightShape);
    private static final List<Span> CHEVRON_LEFT=raster(4,(x,y)->chevronRightShape(-x,y));
    private static final double[] STAR_X={0,1.8,6.7,2.8,4.1,0,-4.1,-2.8,-6.7,-1.8};
    private static final double[] STAR_Y={-7,-2.3,-2.2,1.1,6.6,3.8,6.6,1.1,-2.2,-2.3};
    private static final List<Span> FAVORITE=raster(8,TransportGeometry::starOutlineShape);
    private static final List<Span> FAVORITE_FILLED=raster(8,TransportGeometry::starFilledShape);
    private static final List<Span> GRIP=raster(8,TransportGeometry::gripShape);
    private static final List<Span> CLOSE=raster(8,TransportGeometry::closeShape);
    private static final List<Span> PLUS=raster(8,TransportGeometry::plusShape);
    private static final List<Span> MUSIC_NOTE_SMALL=raster(4,(x,y)->musicNoteShape(x*2.0,y*2.0));
    private static final List<Span> MUSIC_NOTE_MEDIUM=raster(6,(x,y)->musicNoteShape(x*8.0/6,y*8.0/6));
    private static final List<Span> MUSIC_NOTE=raster(8,TransportGeometry::musicNoteShape);
    private static final List<Span> MUSIC_NOTE_LARGE=raster(12,(x,y)->musicNoteShape(x*8.0/12,y*8.0/12));
    private static final List<Span> MUSIC_NOTES_MEDIUM=raster(6,(x,y)->musicNotesShape(x*8.0/6,y*8.0/6));
    private static final List<Span> MUSIC_NOTES=raster(8,TransportGeometry::musicNotesShape);
    private static final List<List<Span>> MORPHS=buildMorphs();
    // Larger, independently rasterized primary glyphs match modern music-player controls.
    private static final List<List<Span>> PRIMARY_MORPHS=buildPrimaryMorphs();
    @FunctionalInterface private interface Shape {boolean contains(double x,double y);}
    private static boolean triangle(double x,double y,double left,double right,double halfHeight){
        return x>=left&&x<=right&&Math.abs(y)<=halfHeight*(right-x)/(right-left);
    }
    private static boolean previous(double x,double y){
        return (x>=-6&&x<-4&&Math.abs(y)<5)||triangle(-x,y,-5,2,5);
    }
    private static boolean shuffleShape(double x,double y){
        return segment(x,y,-7,-4,-3,-4,1.35)||segment(x,y,-3,-4,3,4,1.35)
                ||segment(x,y,3,4,7,4,1.35)||segment(x,y,-7,4,-3,4,1.35)
                ||segment(x,y,-3,4,-1,1,1.35)||segment(x,y,-1,1,1,-1,1.35)
                ||segment(x,y,1,-1,3,-4,1.35)||segment(x,y,3,-4,7,-4,1.35)
                ||segment(x,y,4,-7,7,-4,1.35)||segment(x,y,7,-4,4,-1,1.35)
                ||segment(x,y,4,1,7,4,1.35)||segment(x,y,7,4,4,7,1.35);
    }
    private static boolean repeatShape(double x,double y){
        return segment(x,y,-6,-4,6,-4,1.35)||segment(x,y,3,-7,6,-4,1.35)
                ||segment(x,y,6,-4,3,-1,1.35)||segment(x,y,6,-4,6,0,1.35)
                ||segment(x,y,6,4,-6,4,1.35)||segment(x,y,-3,1,-6,4,1.35)
                ||segment(x,y,-6,4,-3,7,1.35)||segment(x,y,-6,0,-6,4,1.35);
    }
    private static boolean repeatOneShape(double x,double y){
        return repeatShape(x,y)||segment(x,y,0,-2,0,3,1.35);
    }
    private static boolean chevronRightShape(double x,double y){
        return segment(x,y,-1.7,-2.5,1.7,0,1.15)||segment(x,y,1.7,0,-1.7,2.5,1.15);
    }
    private static boolean starOutlineShape(double x,double y){
        for(int i=0;i<STAR_X.length;i++){
            int next=(i+1)%STAR_X.length;
            if(segment(x,y,STAR_X[i],STAR_Y[i],STAR_X[next],STAR_Y[next],1.55))return true;
        }
        return false;
    }
    private static boolean starFilledShape(double x,double y){
        boolean inside=false;
        for(int i=0,j=STAR_X.length-1;i<STAR_X.length;j=i++){
            if((STAR_Y[i]>y)!=(STAR_Y[j]>y)
                    &&x<(STAR_X[j]-STAR_X[i])*(y-STAR_Y[i])/(STAR_Y[j]-STAR_Y[i])+STAR_X[i])inside=!inside;
        }
        return inside;
    }
    private static boolean gripShape(double x,double y){
        return segment(x,y,-5,-4,5,-4,1.6)||segment(x,y,-5,0,5,0,1.6)
                ||segment(x,y,-5,4,5,4,1.6);
    }
    private static boolean closeShape(double x,double y){
        return segment(x,y,-4.2,-4.2,4.2,4.2,1.8)
                ||segment(x,y,-4.2,4.2,4.2,-4.2,1.8);
    }
    private static boolean plusShape(double x,double y){
        return segment(x,y,-5,0,5,0,1.8)||segment(x,y,0,-5,0,5,1.8);
    }
    private static boolean musicNoteShape(double x,double y){
        double dx=x+2.2,dy=y-3.1,u=dx*.94+dy*.34,v=-dx*.34+dy*.94;
        boolean head=u*u/9.0+v*v/4.4<=1;
        return head||segment(x,y,.5,3.0,.5,-6.5,1.65)
                ||segment(x,y,.5,-6.5,4.8,-4.5,1.55)
                ||segment(x,y,4.8,-4.5,5.8,-2.0,1.55)
                ||segment(x,y,5.8,-2.0,3.0,-1.2,1.55);
    }
    private static boolean musicNotesShape(double x,double y){
        return ellipse(x,y,-4.0,3.0,2.8,2.0)||ellipse(x,y,1.0,2.0,2.8,2.0)
                ||segment(x,y,-1.2,3.0,-1.2,-5.5,1.55)
                ||segment(x,y,3.8,2.0,3.8,-6.5,1.55)
                ||segment(x,y,-1.2,-5.5,3.8,-6.5,1.55);
    }
    private static boolean ellipse(double x,double y,double cx,double cy,double rx,double ry){
        double dx=(x-cx)/rx,dy=(y-cy)/ry;return dx*dx+dy*dy<=1;
    }
    private static boolean segment(double x,double y,double x1,double y1,double x2,double y2,double width){
        double dx=x2-x1,dy=y2-y1,length=dx*dx+dy*dy;
        double t=Math.max(0,Math.min(1,((x-x1)*dx+(y-y1)*dy)/length));
        double px=x1+t*dx,py=y1+t*dy,ox=x-px,oy=y-py,radius=width*.5;
        return ox*ox+oy*oy<=radius*radius;
    }
    private static List<Span> raster(int radius,Shape shape){
        int[][] coverage=new int[2*radius][2*radius];
        for(int y=-radius;y<radius;y++)for(int x=-radius;x<radius;x++){
            int count=0;for(int sy=0;sy<SAMPLES;sy++)for(int sx=0;sx<SAMPLES;sx++)
                if(shape.contains(x+(sx+.5)/SAMPLES,y+(sy+.5)/SAMPLES))count++;
            coverage[y+radius][x+radius]=(count*255+SAMPLES*SAMPLES/2)/(SAMPLES*SAMPLES);
        }
        return spans(coverage,radius);
    }
    private static List<Span> spans(int[][] coverage,int radius){
        var out=new ArrayList<Span>();
        for(int y=0;y<coverage.length;y++)for(int x=0;x<coverage[y].length;){
            int alpha=coverage[y][x],end=x+1;while(end<coverage[y].length&&coverage[y][end]==alpha)end++;
            if(alpha!=0)out.add(new Span(x-radius,y-radius,end-radius,alpha));x=end;
        }
        return List.copyOf(out);
    }
    private static int[][] expand(List<Span> spans,int radius){
        int[][] a=new int[radius*2][radius*2];for(var s:spans)for(int x=s.left();x<s.right();x++)a[s.y()+radius][x+radius]=s.alpha();return a;
    }
    private static List<List<Span>> buildMorphs(){
        var out=new ArrayList<List<Span>>(STEPS+1);int radius=10,size=radius*2;int[][] play=expand(PLAY,radius),pause=expand(PAUSE,radius);
        for(int step=0;step<=STEPS;step++){
            int[][] a=new int[size][size];
            for(int y=0;y<size;y++)for(int x=0;x<size;x++)a[y][x]=((STEPS-step)*play[y][x]+step*pause[y][x]+STEPS/2)/STEPS;
            out.add(spans(a,radius));
        }return List.copyOf(out);
    }
    private static List<List<Span>> buildPrimaryMorphs(){
        var out=new ArrayList<List<Span>>(STEPS+1);
        int radius=13,size=radius*2;double scale=1.28;
        int[][] play=expand(raster(radius,(x,y)->triangle(x/scale,y/scale,-3.5,7,6)),radius);
        int[][] pause=expand(raster(radius,(x,y)->Math.abs(y/scale)<6
                &&Math.abs(x/scale)>=1.5&&Math.abs(x/scale)<5),radius);
        for(int step=0;step<=STEPS;step++){
            int[][] a=new int[size][size];
            for(int y=0;y<size;y++)for(int x=0;x<size;x++)
                a[y][x]=((STEPS-step)*play[y][x]+step*pause[y][x]+STEPS/2)/STEPS;
            out.add(spans(a,radius));
        }
        return List.copyOf(out);
    }
    public static List<Span> primaryGlyph(double morph){
        return PRIMARY_MORPHS.get((int)Math.round(STEPS*Math.max(0,
                Math.min(1,Double.isFinite(morph)?morph:0))));
    }
    public static List<Span> circle(int radius){
        int r=Math.max(1,Math.min(32,radius));
        return CIRCLES.computeIfAbsent(r,k->raster(k,(x,y)->x*x+y*y<=k*k));
    }
    public static List<Span> glyph(String kind,double morph){
        return switch(kind){
            case "play","pause"->MORPHS.get((int)Math.round(STEPS*Math.max(0,Math.min(1,Double.isFinite(morph)?morph:0))));
            case "previous"->PREVIOUS;case "next"->NEXT;case "shuffle"->SHUFFLE;
            case "repeat"->REPEAT;case "repeat-one"->REPEAT_ONE;
            case "chevron-left"->CHEVRON_LEFT;case "chevron-right"->CHEVRON_RIGHT;
            case "favorite"->FAVORITE;case "favorite-filled"->FAVORITE_FILLED;
            case "grip"->GRIP;case "close"->CLOSE;case "plus"->PLUS;
            case "music-note-small"->MUSIC_NOTE_SMALL;case "music-note-medium"->MUSIC_NOTE_MEDIUM;
            case "music-note"->MUSIC_NOTE;case "music-note-large"->MUSIC_NOTE_LARGE;
            case "music-notes-medium"->MUSIC_NOTES_MEDIUM;case "music-notes"->MUSIC_NOTES;default->List.of();
        };
    }
    public static int centerX(PlayerLayout.Rect r){return (r.x()+r.right())/2;}
    public static int centerY(PlayerLayout.Rect r){return (r.y()+r.bottom())/2;}
    public static int primaryRadius(PlayerLayout.Rect r){return Math.max(1,Math.min(r.width(),r.bottom()-r.y())/2-1);}
}
