package com.ftr.common.events;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** orderId, paymentId, amount and currency are optional; the customer may only give free text. */
public record ComplaintReceivedEvent(
        UUID complaintId,
        String customerId,
        String orderId,
        String paymentId,
        BigDecimal amount,
        String currency,
        String description,
        Instant occurredAt) {
}
