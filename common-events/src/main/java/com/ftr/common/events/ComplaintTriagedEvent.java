package com.ftr.common.events;

import java.time.Instant;
import java.util.UUID;

public record ComplaintTriagedEvent(
        UUID complaintId,
        String customerId,
        String orderId,
        String paymentId,
        ComplaintCategory category,
        String summary,
        Instant occurredAt) {
}
