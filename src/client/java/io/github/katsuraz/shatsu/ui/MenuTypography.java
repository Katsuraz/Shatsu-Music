package io.github.katsuraz.shatsu.ui;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
final class MenuTypography {
    private static final String[] IDS={"","dm_sans","space_grotesk","libre_baskerville","inter","manrope","poppins","outfit","sora","plus_jakarta_sans","montserrat","playfair_display","cormorant_garamond","quicksand","jetbrains_mono","nunito"};
    private static final Style[] STYLES=new Style[IDS.length];
    static {STYLES[0]=Style.EMPTY;for(int i=1;i<IDS.length;i++){Style result=Style.EMPTY;try{Identifier id=Identifier.fromNamespaceAndPath("shatsu_music",IDS[i]);for(var m:Style.class.getMethods())if(m.getName().equals("withFont")&&m.getParameterCount()==1){Class<?> type=m.getParameterTypes()[0];Object arg=id;if(!type.isInstance(id)){Class<?> resource=Class.forName(type.getName()+"$Resource");arg=resource.getConstructor(Identifier.class).newInstance(id);}result=(Style)m.invoke(Style.EMPTY,arg);break;}}catch(ReflectiveOperationException|RuntimeException|LinkageError ignored){}STYLES[i]=result;}}
    static Component component(String text,int choice){return Component.literal(text).withStyle(STYLES[Math.max(0,Math.min(STYLES.length-1,choice))]);}
}
