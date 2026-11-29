package io.github.katsuraz.shatsu.lyrics;

import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.constructor.SafeConstructor;
import java.util.*;

/** Strict bounded reader for the documented Lyricsfile 1.0 draft (millisecond timestamps). */
final class Lyricsfile {
    private Lyricsfile(){}
    static List<LrcLyrics.Line> parse(String source,String title,String artist,long duration){
        if(source==null||source.isBlank()||source.length()>256000)return List.of();
        try{
            LoaderOptions options=new LoaderOptions();
            options.setAllowDuplicateKeys(false);options.setMaxAliasesForCollections(0);
            options.setNestingDepthLimit(12);options.setCodePointLimit(256000);
            Object raw=new Yaml(new SafeConstructor(options)).load(source);
            if(!(raw instanceof Map<?,?> doc)||!"1.0".equals(doc.get("version"))||
               !(doc.get("metadata") instanceof Map<?,?> meta)||!(doc.get("lines") instanceof List<?> lines)||lines.size()>4000)return List.of();
            if(!norm(meta.get("title")).equals(norm(title))||!norm(meta.get("artist")).equals(norm(artist))||Boolean.TRUE.equals(meta.get("instrumental")))return List.of();
            if(meta.containsKey("duration_ms")&&Math.abs(time(meta.get("duration_ms"))-duration)>2500)return List.of();
            if(meta.containsKey("offset_ms")&&time(meta.get("offset_ms"))!=0)return List.of();
            List<LrcLyrics.Line> out=new ArrayList<>();long prior=-1;int wordsTotal=0;
            for(Object item:lines){
                if(!(item instanceof Map<?,?> row)||!(row.get("text") instanceof String text)||text.length()>600)return List.of();
                long start=time(row.get("start_ms")),end=row.containsKey("end_ms")?time(row.get("end_ms")):-1;
                if(start<prior||start>duration+2500||end!=-1&&(end<start||end>duration+2500))return List.of();prior=start;
                var words=new ArrayList<LrcLyrics.Word>();StringBuilder joined=new StringBuilder();long previous=start;
                if(row.get("words") instanceof List<?> list){
                    if(list.size()>300||(wordsTotal+=list.size())>12000)return List.of();
                    for(Object value:list){
                        if(!(value instanceof Map<?,?> word)||!(word.get("text") instanceof String part)||part.length()>600)return List.of();
                        long at=time(word.get("start_ms")),until=word.containsKey("end_ms")?time(word.get("end_ms")):-1;
                        if(at<previous||at>duration+2500||end!=-1&&at>end||until!=-1&&(until<at||until>duration+2500||end!=-1&&until>end))return List.of();
                        previous=at;joined.append(part);words.add(new LrcLyrics.Word(at,until,part));
                    }
                }else if(row.containsKey("words")&&row.get("words")!=null)return List.of();
                if(!words.isEmpty()&&!text.contentEquals(joined))words.clear();
                out.add(new LrcLyrics.Line(start,text,List.copyOf(words)));
            }
            return LrcLyrics.hasWordSync(out)?List.copyOf(out):List.of();
        }catch(RuntimeException e){return List.of();}
    }
    private static long time(Object o){
        if(!(o instanceof Integer||o instanceof Long))throw new IllegalArgumentException("integer timestamp required");
        long n=((Number)o).longValue();if(n<0||n>86400000)throw new IllegalArgumentException("timestamp");return n;
    }
    private static String norm(Object o){return o instanceof String s?java.text.Normalizer.normalize(s,java.text.Normalizer.Form.NFKC).strip().toLowerCase(Locale.ROOT).replaceAll("\\s+"," "):"";}
}
