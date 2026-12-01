package com.ftr.order.controller;

import com.ftr.common.events.GatewayPaymentState;
import com.ftr.common.events.OrderState;
import com.ftr.order.entity.OrderEntity;
import com.ftr.order.payment.PaymentGateway.PaymentInfo;
import com.ftr.order.service.OrderService;
import java.math.BigDecimal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class OrderController {

    private final OrderService service;

    public OrderController(OrderService service) {
        this.service = service;
    }

    @GetMapping("/orders/{orderId}")
    public OrderResponse order(@PathVariable String orderId) {
        return OrderResponse.from(service.get(orderId));
    }

    /** Internal: called by the resolution agent, not routed through the gateway. */
    @PostMapping("/orders/{orderId}/confirm")
    public OrderResponse confirm(@PathVariable String orderId) {
        return OrderResponse.from(service.confirm(orderId));
    }

    /** Internal: called by the resolution agent, not routed through the gateway. */
    @PostMapping("/orders/{orderId}/refund")
    public OrderResponse refund(@PathVariable String orderId) {
        return OrderResponse.from(service.refund(orderId));
    }

    @GetMapping("/payments/{paymentId}")
    public PaymentResponse payment(@PathVariable String paymentId) {
        PaymentInfo info = service.payment(paymentId);
        return new PaymentResponse(info.paymentId(), info.status(), info.amount(), info.currency());
    }

    public record OrderResponse(String id, String customerId, BigDecimal amount, String currency,
                                OrderState status, String paymentId, String refundReference) {

        static OrderResponse from(OrderEntity o) {
            return new OrderResponse(o.getId(), o.getCustomerId(), o.getAmount(), o.getCurrency(),
                    o.getStatus(), o.getPaymentId(), o.getRefundReference());
        }
    }

    public record PaymentResponse(String paymentId, GatewayPaymentState status, BigDecimal amount,
                                  String currency) {
    }
}
