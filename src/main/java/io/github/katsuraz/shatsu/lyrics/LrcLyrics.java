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
    private static final Pattern WORD=Pattern.compile("<(\\d{1,3}):(\\d{2})(?:[.:](\\d{1,3}))?>");
    private LrcLyrics(){}
    private static long wordTime(Matcher m){int sec=Integer.parseInt(m.group(2));if(sec>=60)return -1;String f=m.group(3);return Long.parseLong(m.group(1))*60000L+sec*1000L+(f==null?0:Long.parseLong((f+"00").substring(0,3)));}
    private static Line enhanced(String raw,long at,long first,long offset){
        Matcher m=WORD.matcher(raw);var starts=new ArrayList<Long>();var parts=new ArrayList<String>();int previous=0;long time=-1;boolean valid=true;String prefix="";
        while(m.find()){if(starts.size()>=256){valid=false;break;}if(time<0&&starts.isEmpty())prefix=raw.substring(0,m.start());else parts.add(raw.substring(previous,m.start()));long w=wordTime(m);if(w<0){valid=false;break;}time=Math.max(0,w+offset+at-first);if(time<at||!starts.isEmpty()&&time<starts.getLast()){valid=false;break;}starts.add(time);previous=m.end();}
        if(starts.isEmpty())return new Line(at,raw.strip());
        String plain=WORD.matcher(raw).replaceAll("").strip();if(plain.length()>600)return new Line(at,plain.substring(0,600));
        if(!valid||!prefix.isBlank())return new Line(at,plain);
        parts.add(raw.substring(previous));var words=new ArrayList<Word>();StringBuilder joined=new StringBuilder();
        for(int i=0;i<parts.size();i++){String part=parts.get(i);if(i==0)part=part.stripLeading();if(i==parts.size()-1)part=part.stripTrailing();if(part.isEmpty())continue;long end=i+1<starts.size()?starts.get(i+1):-1;words.add(new Word(starts.get(i),end,part));joined.append(part);}
        return joined.toString().equals(plain)?new Line(at,plain,words):new Line(at,plain);
    }
    private static String stamp(long ms){ms=Math.max(0,ms);return String.format(Locale.ROOT,"%02d:%02d.%03d",ms/60000,ms/1000%60,ms%1000);}
    public static String formatLine(Line line){StringBuilder out=new StringBuilder("["+stamp(line.atMs())+"]");if(line.words().isEmpty())return out.append(line.text()).toString();for(int i=0;i<line.words().size();i++){Word w=line.words().get(i);out.append("<").append(stamp(w.atMs())).append(">").append(w.text());if(w.endMs()>w.atMs()&&(i+1==line.words().size()||w.endMs()<line.words().get(i+1).atMs()))out.append("<").append(stamp(w.endMs())).append(">");}return out.toString();}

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
            String text=raw.substring(end).strip();boolean enhanced=WORD.matcher(text).find();
            for(long at:times){if(lines.size()>=4000)break;lines.add(enhanced?enhanced(text,at,times.getFirst(),offset):new Line(at,text.length()>600?text.substring(0,600):text));}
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
