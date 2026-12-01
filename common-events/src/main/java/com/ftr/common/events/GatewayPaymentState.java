package com.ftr.common.events;

/** Payment status as reported by the payment gateway (Razorpay / simulated). */
public enum GatewayPaymentState {
    CAPTURED, AUTHORIZED, FAILED, REFUNDED, NOT_FOUND, UNKNOWN
}
