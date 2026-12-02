package io.github.heatwaveqc.tyr.progression.mxp.core;

import io.github.heatwaveqc.tyr.library.transaction.MeasuredPayment;

/** Native unit validation delegated; provider transaction identity remains product-owned. */
public final class PaymentReceiptPolicy {
    private PaymentReceiptPolicy(){}
    public static boolean positive(double x){return MeasuredPayment.positive(x);}
    public static boolean bounded(double actual,double quoted){return MeasuredPayment.bounded(actual,quoted);}
    public static boolean fullyFunded(double actual,double quoted){return MeasuredPayment.fullyFunded(actual,quoted);}
    public static String ansTransaction(java.util.UUID id){
        return "ans:payment:"+java.util.Objects.requireNonNull(id);
    }
}
