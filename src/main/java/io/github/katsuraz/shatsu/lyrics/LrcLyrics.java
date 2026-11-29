package io.github.katsuraz.shatsu.lyrics;

import java.util.*;
import java.util.regex.*;

public final class LrcLyrics {
    public record Word(long atMs,long endMs,String text){}
    public record Line(long atMs,String text,List<Word> words){
        public Line(long atMs,String text){this(atMs,text,List.of());}
        public Line{words=List.copyOf(words);}
    }
    private static final Pattern TIME=Pattern.compile("\\[(\\d{1,3}):(\\d{2})(?:[.:](\\d{1,3}))?\\]");
    private static final Pattern OFFSET=Pattern.compile("(?im)^\\[offset:([+-]?\\d{1,6})\\]\\s*$");
    private LrcLyrics(){}
    public static List<Line> parse(String source){
        if(source==null||source.length()>256000)return List.of();
        long offset=0;Matcher o=OFFSET.matcher(source);
        if(o.find())offset=Math.max(-60000,Math.min(60000,Long.parseLong(o.group(1))));
        var lines=new ArrayList<Line>();
        for(String raw:source.split("\\R")){
            Matcher m=TIME.matcher(raw);List<Long> times=new ArrayList<>();int end=0;
            while(m.find()&&m.start()==end&&times.size()<20){
                end=m.end();int sec=Integer.parseInt(m.group(2));if(sec>=60)continue;
                String f=m.group(3);long frac=f==null?0:Long.parseLong((f+"00").substring(0,3));
                times.add(Math.max(0,Long.parseLong(m.group(1))*60000L+sec*1000L+frac+offset));
            }
            String text=raw.substring(end).strip();if(text.length()>600)text=text.substring(0,600);
            for(long at:times){if(lines.size()>=4000)break;lines.add(new Line(at,text));}
            if(lines.size()>=4000)break;
        }
        lines.sort(Comparator.comparingLong(Line::atMs));
        return List.copyOf(lines);
    }
    public record Sweep(String completed,String current,double fraction){}
    /** Continuous visual interpolation. Exact starts/ends when supplied; otherwise estimate within line. */
    public static Sweep sweep(String visible,List<Line> lines,int index,long position){
        if(index<0||index>=lines.size()||visible.isEmpty())return new Sweep("","",0);
        Line line=lines.get(index);
        long end=index+1<lines.size()?lines.get(index+1).atMs():line.atMs()+4000;
        end=Math.max(line.atMs()+1,end);
        if(position<line.atMs())return new Sweep("","",0);
        if(line.words().isEmpty()){
            double f=Math.max(0,Math.min(1,(position-line.atMs())/(double)Math.min(12000,end-line.atMs())));
            return new Sweep("",visible,f);
        }
        StringBuilder done=new StringBuilder();
        for(int i=0;i<line.words().size();i++){
            Word w=line.words().get(i);long finish=w.endMs()>w.atMs()?w.endMs():i+1<line.words().size()?line.words().get(i+1).atMs():end;
            if(position<w.atMs())return new Sweep(clipPrefix(done.toString(),visible),"",0);
            if(position>=finish){done.append(w.text());continue;}
            String prefix=clipPrefix(done.toString(),visible);
            String part=clipPrefix(w.text(),visible.substring(prefix.length()));
            return new Sweep(prefix,part,Math.max(0,Math.min(1,(position-w.atMs())/(double)Math.max(1,finish-w.atMs()))));
        }
        return new Sweep(clipPrefix(done.toString(),visible),"",0);
    }
    private static String clipPrefix(String source,String visible){
        int n=0,limit=Math.min(source.length(),visible.length());while(n<limit&&source.charAt(n)==visible.charAt(n))n++;
        if(n>0&&Character.isHighSurrogate(visible.charAt(n-1)))n--;return visible.substring(0,n);
    }
    public static boolean hasWordSync(List<Line> lines){return lines.stream().anyMatch(line->!line.words().isEmpty());}
    public static String prefix(String visible,List<Line> lines,int index,long position){
        if(index<0||index>=lines.size())return "";
        Line line=lines.get(index);
        if(line.words().isEmpty())return estimatedPrefix(visible,lines,index,position);
        StringBuilder prefix=new StringBuilder();
        for(Word w:line.words()){if(position<w.atMs())break;prefix.append(w.text());}
        int length=0,max=Math.min(prefix.length(),visible.length());while(length<max&&prefix.charAt(length)==visible.charAt(length))length++;
        if(length>0&&Character.isHighSurrogate(visible.charAt(length-1)))length--;
        return visible.substring(0,length);
    }
    /** Estimated word progress only; never claim provider-supplied word timestamps. */
    public static String estimatedPrefix(String text,List<Line> lines,int index,long position){
        if(text.isBlank()||index<0||index>=lines.size())return "";
        long start=lines.get(index).atMs(),end=index+1<lines.size()?lines.get(index+1).atMs():start+4000;
        double progress=Math.max(0,Math.min(1,(position-start)/(double)Math.max(1,Math.min(12000,end-start))));
        var iterator=java.text.BreakIterator.getWordInstance(Locale.ROOT);iterator.setText(text);
        List<Integer> ends=new ArrayList<>();
        int previous=iterator.first();
        for(int next=iterator.next();next!=java.text.BreakIterator.DONE;previous=next,next=iterator.next())
            if(text.substring(previous,next).codePoints().anyMatch(Character::isLetterOrDigit))ends.add(next);
        int count=(int)Math.floor(progress*ends.size());
        return count==0?"":count>=ends.size()?text:text.substring(0,ends.get(count-1));
    }
    /** Explicit empty timestamps and conservative long-gap detection; never invent word times. */
    public static boolean instrumentalGap(List<Line> lines,int index,long position){if(index<0||index>=lines.size())return true;Line line=lines.get(index);if(line.text().isBlank())return true;long next=index+1<lines.size()?lines.get(index+1).atMs():Long.MAX_VALUE;if(!line.words().isEmpty()){Word last=line.words().get(line.words().size()-1);if(last.endMs()>last.atMs()&&next-last.endMs()>2500&&position>=last.endMs()+1000)return true;}return next-line.atMs()>16000&&position-line.atMs()>12000;}
    public static int active(List<Line> lines,long position){
        int low=0,high=lines.size();while(low<high){int mid=(low+high)>>>1;if(lines.get(mid).atMs()<=position)low=mid+1;else high=mid;}
        return low-1;
    }
}
