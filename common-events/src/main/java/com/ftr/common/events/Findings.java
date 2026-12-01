package com.ftr.common.events;

import java.math.BigDecimal;

/** What the investigation agent learned from the order, gateway and bank systems. */
public record Findings(
        OrderState orderStatus,
        GatewayPaymentState gatewayStatus,
        BankDebitState bankStatus,
        BigDecimal amount,
        String notes) {
}
