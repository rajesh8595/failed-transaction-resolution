package com.ftr.complaint.dto;

import com.ftr.common.events.ResolutionAction;
import com.ftr.complaint.entity.Complaint;
import com.ftr.complaint.entity.ComplaintStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class ComplaintDtos {

    private ComplaintDtos() {
    }

    public record CreateComplaintRequest(
            @NotBlank @Size(max = 64) String customerId,
            @Size(max = 64) String orderId,
            @Size(max = 64) String paymentId,
            @Positive BigDecimal amount,
            @Size(min = 3, max = 3) String currency,
            @NotBlank @Size(max = 4000) String description) {
    }

    public record ComplaintResponse(
            UUID id,
            ComplaintStatus status,
            String orderId,
            ResolutionAction resolutionAction,
            String customerMessage,
            Instant createdAt,
            Instant updatedAt) {

        public static ComplaintResponse from(Complaint c) {
            return new ComplaintResponse(c.getId(), c.getStatus(), c.getOrderId(),
                    c.getResolutionAction(), c.getCustomerMessage(), c.getCreatedAt(), c.getUpdatedAt());
        }
    }
}
