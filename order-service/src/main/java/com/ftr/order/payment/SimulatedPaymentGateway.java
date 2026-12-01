package com.ftr.order.payment;

import com.ftr.common.events.GatewayPaymentState;
import com.ftr.order.repository.OrderRepository;
import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Default gateway: answers from the seeded orders table so the system runs without any keys. */
@Component
@ConditionalOnProperty(name = "payment.gateway.provider", havingValue = "simulated", matchIfMissing = true)
public class SimulatedPaymentGateway implements PaymentGateway {

    private final OrderRepository orders;

    public SimulatedPaymentGateway(OrderRepository orders) {
        this.orders = orders;
    }

    @Override
    public PaymentInfo fetch(String paymentId) {
        return orders.findByPaymentId(paymentId)
                .map(o -> new PaymentInfo(paymentId, o.getSimulatedGatewayStatus(), o.getAmount(), o.getCurrency()))
                .orElseGet(() -> PaymentInfo.notFound(paymentId));
    }

    @Override
    public String refund(String paymentId, BigDecimal amount) {
        orders.findByPaymentId(paymentId)
                .orElseThrow(() -> new IllegalArgumentException("Unknown payment " + paymentId))
                .setSimulatedGatewayStatus(GatewayPaymentState.REFUNDED);
        return "rfnd_sim_" + UUID.randomUUID().toString().substring(0, 12);
    }
}
