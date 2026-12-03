package io.github.heatwaveqc.tyr.progression.foundation;

import io.github.heatwaveqc.tyr.library.area.BoundedAreaScheduler;
import java.util.List;
import java.util.Objects;
import java.util.function.IntUnaryOperator;

/** Progression's area budgets; shared execution mechanics are owned by Tyr Library. */
public final class AreaScheduler {
    private AreaScheduler(){}
    public record Operation(String occurrence,int interval,int maxTargets,IntUnaryOperator execute){
        public Operation{
            Objects.requireNonNull(occurrence);Objects.requireNonNull(execute);
            if(interval<1||maxTargets<1||maxTargets>32)throw new IllegalArgumentException("Invalid area budget");
        }
        public boolean due(int tick){return BoundedAreaScheduler.due(tick,interval,5);}
        private BoundedAreaScheduler.Operation shared(){
            return new BoundedAreaScheduler.Operation(occurrence,interval,maxTargets,execute);
        }
    }
    public record Settlement(int operations,int targets){}
    public static Settlement periodic(int tick,List<Operation> operations){
        if(tick%5!=0)return new Settlement(0,0);
        var result=BoundedAreaScheduler.periodic(tick,5,4,32,operations.stream().map(Operation::shared).toList());
        return new Settlement(result.operations(),result.targets());
    }
    /** Landing preserves configuration order, separate 16-target budget, no periodic operation cap. */
    public static Settlement landing(List<Operation> operations){
        var result=BoundedAreaScheduler.ordered(operations.stream().map(Operation::shared).toList(),operations.size(),16);
        return new Settlement(result.operations(),result.targets());
    }
}
