package com.ftr.order.service;

import com.ftr.common.events.GatewayPaymentState;
import com.ftr.common.events.OrderState;
import com.ftr.order.entity.OrderEntity;
import com.ftr.order.payment.PaymentGateway;
import com.ftr.order.payment.PaymentGateway.PaymentInfo;
import com.ftr.order.repository.OrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Owns the money-moving rules. Confirm and refund re-check the gateway themselves, so a
 * caller (including an LLM-driven agent) cannot push an order into a state the payment
 * does not support. Both are idempotent: repeating a completed action is a no-op.
 */
@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private final OrderRepository orders;
    private final PaymentGateway gateway;

    public OrderService(OrderRepository orders, PaymentGateway gateway) {
        this.orders = orders;
        this.gateway = gateway;
    }

    @Transactional(readOnly = true)
    public OrderEntity get(String orderId) {
        return orders.findById(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found: " + orderId));
    }

    @Transactional(readOnly = true)
    public PaymentInfo payment(String paymentId) {
        return gateway.fetch(paymentId);
    }

    @Transactional
    public OrderEntity confirm(String orderId) {
        OrderEntity order = get(orderId);
        if (order.getStatus() == OrderState.CONFIRMED) {
            return order;
        }
        if (order.getStatus() != OrderState.PENDING) {
            throw conflict("Order " + orderId + " is " + order.getStatus() + " and cannot be confirmed");
        }
        requireCaptured(order);
        order.setStatus(OrderState.CONFIRMED);
        log.info("Order {} confirmed", orderId);
        return order;
    }

    @Transactional
    public OrderEntity refund(String orderId) {
        OrderEntity order = get(orderId);
        if (order.getStatus() == OrderState.REFUNDED) {
            return order;
        }
        if (order.getStatus() == OrderState.CONFIRMED) {
            throw conflict("Order " + orderId + " is confirmed; refunds for confirmed orders are not automatic");
        }
        requireCaptured(order);
        String reference = gateway.refund(order.getPaymentId(), order.getAmount());
        order.setRefundReference(reference);
        order.setStatus(OrderState.REFUNDED);
        log.info("Order {} refunded, reference {}", orderId, reference);
        return order;
    }

    private void requireCaptured(OrderEntity order) {
        GatewayPaymentState state = gateway.fetch(order.getPaymentId()).status();
        if (state != GatewayPaymentState.CAPTURED) {
            throw conflict("Payment " + order.getPaymentId() + " is " + state + ", not CAPTURED");
        }
    }

    private static ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
