package io.github.heatwaveqc.tyr.progression.data;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** One continuous night, distinct native lightning entities; bounded by the configured threshold. */
public final class NightStrikeCounter {
    private long night=Long.MIN_VALUE, lastTime=Long.MIN_VALUE;
    private final Set<UUID> bolts=new HashSet<>();
    private boolean update(long time){
        long day=Math.floorDiv(time,24000L), local=Math.floorMod(time,24000L);
        if(day!=night||time<lastTime||local<13000||local>=23000)bolts.clear();
        night=day;lastTime=time;
        return local>=13000&&local<23000;
    }
    public void strike(long time,UUID bolt,int target){
        if(update(time)&&bolt!=null&&target>0&&target<=64&&bolts.size()<target)bolts.add(bolt);
    }
    public boolean complete(long time,int target){
        return update(time)&&target>0&&bolts.size()>=target;
    }
}
