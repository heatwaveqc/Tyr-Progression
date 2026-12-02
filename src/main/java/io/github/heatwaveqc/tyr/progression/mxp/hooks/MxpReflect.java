package io.github.heatwaveqc.tyr.progression.mxp.hooks;

import io.github.heatwaveqc.tyr.library.compat.OptionalReflection;

/** Compatibility facade for existing pinned native hook callers. */
public final class MxpReflect {
    private MxpReflect(){}
    public static Object field(Object owner,String name){return OptionalReflection.field(owner,name);}
    public static Object call(Object instance,String methodName,Object... args){return OptionalReflection.call(instance,methodName,args);}
    public static Object staticCall(String name,String method,Object... args){return OptionalReflection.staticCall(name,method,args);}
    public static double number(Object obj){return OptionalReflection.number(obj);}
}
