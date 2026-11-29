package io.github.katsuraz.shatsu.ui;

/** Optional Iris API only, no mixins into the shader pipeline. */
public final class ShaderStatus {
    private final Object api;
    private final java.lang.reflect.Method active;
    public ShaderStatus(){
        Object instance=null;java.lang.reflect.Method method=null;
        try{
            Class<?> type=Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            instance=type.getMethod("getInstance").invoke(null);
            method=type.getMethod("isShaderPackInUse");
        }catch(ReflectiveOperationException|LinkageError ignored){}
        api=instance;active=method;
    }
    public boolean active(){
        if(api==null||active==null)return false;
        try{return Boolean.TRUE.equals(active.invoke(api));}
        catch(ReflectiveOperationException|LinkageError e){return false;}
    }
}
