package io.github.heatwaveqc.tyr.progression.mxp.core;

import io.github.heatwaveqc.tyr.library.transaction.MeasuredPayment;

/** Compatibility facade for native expenditure evidence. */
public final class ObservedPayment {
    private ObservedPayment(){}
    public static double delta(double before,double after){return MeasuredPayment.delta(before,after);}
    public static double proven(double before,double after,double reported,double requested){return MeasuredPayment.proven(before,after,reported,requested);}
    public static boolean funded(double actual,double price){return MeasuredPayment.funded(actual,price);}
    public static double credited(double actual,double price){return MeasuredPayment.credited(actual,price);}
}
