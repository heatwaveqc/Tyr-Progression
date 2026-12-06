package io.github.heatwaveqc.tyr.progression.foundation;

import io.github.heatwaveqc.tyr.progression.model.Definition;
import java.util.Set;

/** Bounded per-rescue timed benefit. Server world ticks, not session age.
 * Bonus is additional damage (4.0 = +400%, 5x final premitigation damage). */
public final class DeathRetributionPolicy {
    private DeathRetributionPolicy(){}
    public static final int MAX_TICKS=1200;
    public static final double MAX_BONUS=4;
    public static void validate(Definition.Effect effect){
        double bonus=effect.amountPerRank();
        if(!Double.isFinite(bonus)||bonus<=0||bonus>MAX_BONUS||
            !effect.attribute().isEmpty()||!effect.selector().isEmpty()||!effect.weapon().isEmpty()
            ||!effect.damageTag().isEmpty()||effect.emptyHand()||effect.unarmored()
            ||!Set.of("duration_ticks_per_rank").containsAll(effect.params().keySet()))
            throw new IllegalArgumentException("Retribution requires positive damage bonus and duration per rank");
        ParameterValues.integer(effect.params(),"duration_ticks_per_rank",120,1,MAX_TICKS);
    }
    public record Benefit(int ticks,double bonus){
        public Benefit{
            if(ticks<0||ticks>MAX_TICKS||!Double.isFinite(bonus)||bonus<0||bonus>MAX_BONUS)
                throw new IllegalArgumentException("Invalid retribution benefit");
        }
        public boolean active(){return ticks>0&&bonus>0;}
    }
    public static Benefit benefit(int rank,int ticksPerRank,double bonusPerRank){
        if(rank<=0||ticksPerRank<=0||!Double.isFinite(bonusPerRank)||bonusPerRank<=0)
            return new Benefit(0,0);
        return new Benefit((int)Math.min(MAX_TICKS,(long)rank*ticksPerRank),
            Math.min(MAX_BONUS,rank*bonusPerRank));
    }
    public record Window(long start,long until,double bonus){
        public static Window empty(){return new Window(0,0,0);}
        public boolean active(long now){
            return start>=0&&until>start&&until-start<=MAX_TICKS&&now>=start&&now<until
                &&Double.isFinite(bonus)&&bonus>0&&bonus<=MAX_BONUS;
        }
        public String encode(){return start+"/"+until+"/"+Double.toString(bonus).toLowerCase(java.util.Locale.ROOT).replace("e+","e");}
        public static Window decode(String raw){
            try{
                var fields=raw.split("/",-1);
                if(fields.length!=3)return empty();
                var w=new Window(Long.parseLong(fields[0]),Long.parseLong(fields[1]),Double.parseDouble(fields[2]));
                return w.active(w.start())?w:empty();
            }catch(RuntimeException invalid){return empty();}
        }
    }
    /** Replace, never accumulate, and never refresh from login or read. */
    public static Window start(long now,Benefit benefit){
        if(now<0||now>Long.MAX_VALUE-MAX_TICKS||!benefit.active())return Window.empty();
        return new Window(now,now+benefit.ticks(),benefit.bonus());
    }
    public static boolean active(Window window,long now,Benefit live){
        return live.active()&&window.active(now)&&now-window.start()<live.ticks();
    }
    public static float damage(float original,Window window,long now,Benefit live){
        if(!Float.isFinite(original)||original<=0||!active(window,now,live))return original;
        return (float)Math.min(Float.MAX_VALUE,original*(1+Math.min(window.bonus(),live.bonus())));
    }
}
