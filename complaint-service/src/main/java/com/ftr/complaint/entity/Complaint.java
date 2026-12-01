package com.ftr.complaint.entity;

import com.ftr.common.events.ResolutionAction;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "complaints")
public class Complaint {

    @Id
    private UUID id;

    @Column(name = "customer_id", nullable = false)
    private String customerId;

    @Column(name = "order_id")
    private String orderId;

    @Column(name = "payment_id")
    private String paymentId;

    private BigDecimal amount;

    private String currency;

    @Column(nullable = false)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ComplaintStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "resolution_action")
    private ResolutionAction resolutionAction;

    @Column(name = "resolution_rationale")
    private String resolutionRationale;

    @Column(name = "customer_message")
    private String customerMessage;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Complaint() {
    }

    public Complaint(UUID id, String customerId, String orderId, String paymentId,
                     BigDecimal amount, String currency, String description) {
        this.id = id;
        this.customerId = customerId;
        this.orderId = orderId;
        this.paymentId = paymentId;
        this.amount = amount;
        this.currency = currency;
        this.description = description;
        this.status = ComplaintStatus.RECEIVED;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    /** Records the agents' outcome. Safe to call again with the same event (redelivery). */
    public void resolve(ResolutionAction action, String orderId, String rationale, String customerMessage) {
        this.status = action == ResolutionAction.ESCALATE ? ComplaintStatus.ESCALATED : ComplaintStatus.RESOLVED;
        this.resolutionAction = action;
        if (orderId != null) {
            this.orderId = orderId;
        }
        this.resolutionRationale = rationale;
        this.customerMessage = customerMessage;
        this.updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public String getCustomerId() {
        return customerId;
    }

    public String getOrderId() {
        return orderId;
    }

    public String getPaymentId() {
        return paymentId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    public String getDescription() {
        return description;
    }

    public ComplaintStatus getStatus() {
        return status;
    }

    public ResolutionAction getResolutionAction() {
        return resolutionAction;
    }

    public String getResolutionRationale() {
        return resolutionRationale;
    }

    public String getCustomerMessage() {
        return customerMessage;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
