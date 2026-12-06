package io.github.heatwaveqc.tyr.progression.foundation;

import java.util.*;

/** Read-only routing over provider-owned charged records. A plan is never a
 * debit receipt, permission to load a chunk, or authorization to cancel death. */
public final class PhylacteryRescuePlan {
    private PhylacteryRescuePlan(){}
    public enum Charge { LESSER, GREATER }
    public enum Stage { GREATER, ARCA, LESSER }
    public static List<Stage> priority(){return List.of(Stage.GREATER,Stage.ARCA,Stage.LESSER);}
    public record Anchor(String dimension,long position,long boundAt,Charge charge,boolean loadedConfirmed){
        public Anchor {
            Objects.requireNonNull(dimension);
            Objects.requireNonNull(charge);
            if(dimension.isBlank()||boundAt<0)throw new IllegalArgumentException("Invalid anchor");
        }
    }
    public record Snapshot(String localDimension,Set<Charge> nativeLocalCharges,List<Anchor> anchors){
        public Snapshot{
            Objects.requireNonNull(localDimension);
            nativeLocalCharges=Set.copyOf(nativeLocalCharges);
            anchors=List.copyOf(anchors);
        }
        public long chargedDimensions(){return anchors.stream().map(Anchor::dimension).distinct().count();}
        public boolean deedReady(int required){return required>0&&chargedDimensions()>=required;}
        /** Local-first within a soul type only. A local lesser never hides a
         * remote greater. A local unverified charge of the requested type
         * keeps native priority until reconciled. Cross-dimensional access
         * is explicitly supplied by the live deed gate, not inferred here. */
        public List<Anchor> candidates(Charge charge,boolean remoteUnlocked){
            Objects.requireNonNull(charge);
            var order=Comparator.comparingLong(Anchor::boundAt).reversed()
                .thenComparing(Anchor::dimension).thenComparingLong(Anchor::position);
            var local=anchors.stream().filter(a->a.charge()==charge&&a.dimension().equals(localDimension))
                .sorted(order).toList();
            if(!local.isEmpty()||nativeLocalCharges.contains(charge)||!remoteUnlocked)return local;
            return anchors.stream().filter(a->a.charge()==charge&&!a.dimension().equals(localDimension))
                .sorted(order).toList();
        }
    }
}
