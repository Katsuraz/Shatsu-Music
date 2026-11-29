package io.github.katsuraz.shatsu.ui;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
final class MenuTypography {
    private static final String[] IDS={"","dm_sans","space_grotesk","libre_baskerville","inter","manrope","poppins","outfit","sora","plus_jakarta_sans","montserrat","playfair_display","cormorant_garamond","quicksand","jetbrains_mono","nunito"};
    private static final Style[] STYLES=new Style[IDS.length];
    static {STYLES[0]=Style.EMPTY;for(int i=1;i<IDS.length;i++)STYLES[i]=Style.EMPTY.withFont(new net.minecraft.network.chat.FontDescription.Resource(Identifier.fromNamespaceAndPath("shatsu_music",IDS[i])));}
    static Component component(String text,int choice){return Component.literal(text).withStyle(STYLES[Math.max(0,Math.min(STYLES.length-1,choice))]);}
}
