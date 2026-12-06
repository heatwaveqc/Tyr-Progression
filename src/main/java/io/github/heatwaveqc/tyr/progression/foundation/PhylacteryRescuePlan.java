package io.github.heatwaveqc.tyr.progression.foundation;

import java.util.*;

/** Read-only routing over provider-owned charged records. A plan is never a
 * debit receipt, permission to load a chunk, or authorization to cancel death. */
public final class PhylacteryRescuePlan {
    private PhylacteryRescuePlan(){}
    public enum Charge { LESSER, GREATER }
    public record Anchor(String dimension,long position,long boundAt,Charge charge,boolean loadedConfirmed){
        public Anchor {
            Objects.requireNonNull(dimension);
            Objects.requireNonNull(charge);
            if(dimension.isBlank()||boundAt<0)throw new IllegalArgumentException("Invalid anchor");
        }
    }
    public record Snapshot(String localDimension,boolean nativeLocalCharged,List<Anchor> anchors){
        public Snapshot{
            Objects.requireNonNull(localDimension);
            anchors=List.copyOf(anchors);
        }
        public long chargedDimensions(){return anchors.stream().map(Anchor::dimension).distinct().count();}
        public boolean deedReady(int required){return required>0&&chargedDimensions()>=required;}
        /** Preserve native local priority even if a local record is inconsistent.
         * Remote candidates still require live revalidation before any native debit.
         * Newest-bound first, deterministic ties; don't silently change charge type. */
        public List<Anchor> remoteCandidates(){
            if(nativeLocalCharged||anchors.stream().anyMatch(a->a.dimension().equals(localDimension)))return List.of();
            return anchors.stream().filter(a->!a.dimension().equals(localDimension))
                .sorted(Comparator.comparingLong(Anchor::boundAt).reversed()
                    .thenComparing(Anchor::dimension).thenComparingLong(Anchor::position))
                .toList();
        }
    }
}
