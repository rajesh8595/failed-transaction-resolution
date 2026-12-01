package com.ftr.common.events;

import java.time.Instant;
import java.util.UUID;

public record InvestigationCompletedEvent(
        UUID complaintId,
        String customerId,
        String orderId,
        String paymentId,
        String summary,
        Findings findings,
        Instant occurredAt) {
}
