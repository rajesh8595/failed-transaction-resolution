package com.ftr.common.events;

import java.time.Instant;
import java.util.UUID;

public record ComplaintResolvedEvent(
        UUID complaintId,
        String orderId,
        ResolutionAction action,
        String rationale,
        String customerMessage,
        Instant occurredAt) {
}
