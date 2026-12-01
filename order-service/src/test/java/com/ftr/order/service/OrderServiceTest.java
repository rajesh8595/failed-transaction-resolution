package com.ftr.order.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ftr.common.events.GatewayPaymentState;
import com.ftr.common.events.OrderState;
import com.ftr.order.entity.OrderEntity;
import com.ftr.order.payment.PaymentGateway;
import com.ftr.order.payment.PaymentGateway.PaymentInfo;
import com.ftr.order.repository.OrderRepository;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    private static final BigDecimal AMOUNT = new BigDecimal("1499.00");

    @Mock
    OrderRepository orders;

    @Mock
    PaymentGateway gateway;

    @InjectMocks
    OrderService service;

    @Test
    void confirmsPendingOrderWhenPaymentIsCaptured() {
        OrderEntity order = order(OrderState.PENDING);
        gatewayReports(GatewayPaymentState.CAPTURED);

        assertThat(service.confirm("ORD-1").getStatus()).isEqualTo(OrderState.CONFIRMED);
    }

    @Test
    void refusesToConfirmWhenPaymentIsNotCaptured() {
        order(OrderState.PENDING);
        gatewayReports(GatewayPaymentState.FAILED);

        assertThatThrownBy(() -> service.confirm("ORD-1")).isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void confirmingAConfirmedOrderIsANoOp() {
        order(OrderState.CONFIRMED);

        assertThat(service.confirm("ORD-1").getStatus()).isEqualTo(OrderState.CONFIRMED);
        verify(gateway, never()).fetch(any());
    }

    @Test
    void refundsFailedOrderWhenPaymentIsCaptured() {
        order(OrderState.FAILED);
        gatewayReports(GatewayPaymentState.CAPTURED);
        when(gateway.refund("pay_1", AMOUNT)).thenReturn("rfnd_1");

        OrderEntity refunded = service.refund("ORD-1");

        assertThat(refunded.getStatus()).isEqualTo(OrderState.REFUNDED);
        assertThat(refunded.getRefundReference()).isEqualTo("rfnd_1");
    }

    @Test
    void refusesToRefundAConfirmedOrder() {
        order(OrderState.CONFIRMED);

        assertThatThrownBy(() -> service.refund("ORD-1")).isInstanceOf(ResponseStatusException.class);
        verify(gateway, never()).refund(any(), any());
    }

    @Test
    void refundingARefundedOrderDoesNotRefundTwice() {
        order(OrderState.REFUNDED);

        service.refund("ORD-1");

        verify(gateway, never()).refund(any(), any());
    }

    private OrderEntity order(OrderState status) {
        OrderEntity order = new OrderEntity("ORD-1", "cust-1", AMOUNT, "INR", status, "pay_1",
                GatewayPaymentState.CAPTURED);
        when(orders.findById("ORD-1")).thenReturn(Optional.of(order));
        return order;
    }

    private void gatewayReports(GatewayPaymentState state) {
        when(gateway.fetch("pay_1")).thenReturn(new PaymentInfo("pay_1", state, AMOUNT, "INR"));
    }
}
