package com.ftr.order.payment;

import com.ftr.common.events.GatewayPaymentState;
import java.math.BigDecimal;

public interface PaymentGateway {

    /** Never throws for an unknown id; returns status NOT_FOUND instead. */
    PaymentInfo fetch(String paymentId);

    /** Refunds the given amount and returns the gateway's refund reference. */
    String refund(String paymentId, BigDecimal amount);

    record PaymentInfo(String paymentId, GatewayPaymentState status, BigDecimal amount, String currency) {

        public static PaymentInfo notFound(String paymentId) {
            return new PaymentInfo(paymentId, GatewayPaymentState.NOT_FOUND, null, null);
        }
    }
}
