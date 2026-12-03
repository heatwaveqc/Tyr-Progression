/*
 * Adapted from HaooooZhang/Epiphany, revision 1cbffb31ef4474fec73d66f1a888b4db27c4a71d.
 * content/condition/Comparison.java
 * Original license: MIT; see third_party_licenses/Epiphany.txt in source and JAR.
 * Modifications: Too Much Magic contributors, 2026.
 */
package io.github.heatwaveqc.tyr.progression.foundation;


/** Compatibility enum; operator keys and arithmetic are canonical in Tyr Library. */
public enum Comparison {
    GREATER_OR_EQUAL, LESS_OR_EQUAL, EQUAL, GREATER, LESS;
    public io.github.heatwaveqc.tyr.library.condition.Comparison shared(){
        return io.github.heatwaveqc.tyr.library.condition.Comparison.valueOf(name());
    }
    public String getKey(){return shared().getKey();}
    public static Comparison fromKey(String key){return valueOf(io.github.heatwaveqc.tyr.library.condition.Comparison.fromKey(key).name());}
    public boolean test(long actual,long expected){return shared().test(actual,expected);}
    public boolean test(int actual,int expected){return shared().test(actual,expected);}
    public boolean test(double actual,double expected){return shared().test(actual,expected);}
}
