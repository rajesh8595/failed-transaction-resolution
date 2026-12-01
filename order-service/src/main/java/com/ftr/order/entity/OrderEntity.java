package com.ftr.order.entity;

import com.ftr.common.events.GatewayPaymentState;
import com.ftr.common.events.OrderState;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "orders")
public class OrderEntity {

    @Id
    private String id;

    @Column(name = "customer_id", nullable = false)
    private String customerId;

    @Column(nullable = false)
    private BigDecimal amount;

    @Column(nullable = false)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderState status;

    @Column(name = "payment_id", nullable = false, unique = true)
    private String paymentId;

    @Enumerated(EnumType.STRING)
    @Column(name = "simulated_gateway_status", nullable = false)
    private GatewayPaymentState simulatedGatewayStatus;

    @Column(name = "refund_reference")
    private String refundReference;

    protected OrderEntity() {
    }

    public OrderEntity(String id, String customerId, BigDecimal amount, String currency, OrderState status,
                       String paymentId, GatewayPaymentState simulatedGatewayStatus) {
        this.id = id;
        this.customerId = customerId;
        this.amount = amount;
        this.currency = currency;
        this.status = status;
        this.paymentId = paymentId;
        this.simulatedGatewayStatus = simulatedGatewayStatus;
    }

    public String getId() {
        return id;
    }

    public String getCustomerId() {
        return customerId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    public OrderState getStatus() {
        return status;
    }

    public void setStatus(OrderState status) {
        this.status = status;
    }

    public String getPaymentId() {
        return paymentId;
    }

    public GatewayPaymentState getSimulatedGatewayStatus() {
        return simulatedGatewayStatus;
    }

    public void setSimulatedGatewayStatus(GatewayPaymentState simulatedGatewayStatus) {
        this.simulatedGatewayStatus = simulatedGatewayStatus;
    }

    public String getRefundReference() {
        return refundReference;
    }

    public void setRefundReference(String refundReference) {
        this.refundReference = refundReference;
    }
}
