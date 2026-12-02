package io.github.heatwaveqc.tyr.progression.state;

import io.github.heatwaveqc.tyr.library.state.ImmutableState;
import io.github.heatwaveqc.tyr.library.transaction.ReceiptHistory;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Local "first since joining" progress, separate from permanent paid MXP receipts. */
public record PathDiscoveries(Map<String,List<String>> consumed) {
    public PathDiscoveries {
        consumed=ImmutableState.copyLists(consumed);
    }
    public static PathDiscoveries empty(){return new PathDiscoveries(Map.of());}
    public boolean contains(String path,String item){
        return consumed.getOrDefault(path,List.of()).contains(item);
    }
    public PathDiscoveries discover(String path,String item){
        return ReceiptHistory.claimOnce(consumed.getOrDefault(path,List.of()),item,65536)
            .map(history->new PathDiscoveries(ImmutableState.with(consumed,path,history))).orElse(this);
    }
    public PathDiscoveries clear(String path){
        if(!consumed.containsKey(path))return this;
        var rows=new HashMap<>(consumed);rows.remove(path);
        return new PathDiscoveries(rows);
    }
}
