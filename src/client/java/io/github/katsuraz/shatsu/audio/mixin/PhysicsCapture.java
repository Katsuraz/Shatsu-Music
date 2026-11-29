package io.github.katsuraz.shatsu.audio.mixin;
import io.github.katsuraz.shatsu.audio.PhysicsSampler;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.lwjgl.openal.AL10;
import net.minecraft.world.phys.Vec3;

@Pseudo
@Mixin(targets="com.sonicether.soundphysics.SoundPhysics",remap=false)
public abstract class PhysicsCapture {
    @Unique private static boolean shatsu$probeReady(){return true;}
    @Redirect(method="evaluateEnvironment",at=@At(value="INVOKE",target="Lorg/lwjgl/openal/AL10;alGetSourcei(II)I"),require=1,remap=false)
    private static int shatsu$relative(int source,int parameter){return PhysicsSampler.owns(source)?0:AL10.alGetSourcei(source,parameter);}
    @Redirect(method="evaluateEnvironment",at=@At(value="INVOKE",target="Lorg/lwjgl/openal/AL10;alGetSourcef(II)F"),require=1,remap=false)
    private static float shatsu$range(int source,int parameter){return PhysicsSampler.owns(source)?64f:AL10.alGetSourcef(source,parameter);}
    @Inject(method="setEnvironment(IFFFFFFFFFF)V",at=@At("HEAD"),cancellable=true,require=1,remap=false)
    private static void shatsu$collect(int source,float a,float b,float c,float d,float e,float f,float g,float h,float i,float j,CallbackInfo ci){
        if(PhysicsSampler.owns(source)){PhysicsSampler.capture(new float[]{a,b,c,d,e,f,g,h,i,j});ci.cancel();}
    }
    @Inject(method="setSoundPos(ILnet/minecraft/world/phys/Vec3;)V",at=@At("HEAD"),cancellable=true,require=1,remap=false)
    private static void shatsu$position(int source,Vec3 pos,CallbackInfo ci){if(PhysicsSampler.owns(source))ci.cancel();}
}
