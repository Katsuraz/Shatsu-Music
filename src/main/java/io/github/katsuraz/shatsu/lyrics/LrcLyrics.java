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
    public static int active(List<Line> lines,long position){
        int low=0,high=lines.size();while(low<high){int mid=(low+high)>>>1;if(lines.get(mid).atMs()<=position)low=mid+1;else high=mid;}
        return low-1;
    }
}
