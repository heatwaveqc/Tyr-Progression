package io.github.heatwaveqc.tyr.progression.mxp.core;

import io.github.heatwaveqc.tyr.library.transaction.MeasuredPayment;

/** Compatibility facade for measured native debit evidence. */
public final class CommittedDebit {
    private CommittedDebit(){}
    public static double measured(double beforePersonal,double afterPersonal,double beforeReserve,double afterReserve,double quote){
        return MeasuredPayment.measured(beforePersonal,afterPersonal,beforeReserve,afterReserve,quote);
    }
}
