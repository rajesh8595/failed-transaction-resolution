package com.ftr.mcp;

import java.math.BigDecimal;
import java.util.function.Supplier;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Read-only lookups only. Nothing here can change an order or move money: the agents
 * gather evidence through MCP, and the state-changing calls are made by deterministic
 * code after the guardrails have approved an action.
 */
@Component
public class TransactionTools {

    public record OrderView(String id, String customerId, BigDecimal amount, String currency, String status,
                            String paymentId) {
    }

    public record PaymentView(String paymentId, String status, BigDecimal amount, String currency) {
    }

    public record BankView(String reference, String status, BigDecimal amount, String currency) {
    }

    private final RestClient orders;
    private final RestClient bank;

    public TransactionTools(RestClient.Builder builder,
                            @Value("${ftr.order-service-url}") String orderServiceUrl,
                            @Value("${ftr.bank-service-url}") String bankServiceUrl) {
        this.orders = builder.clone().baseUrl(orderServiceUrl).build();
        this.bank = builder.clone().baseUrl(bankServiceUrl).build();
    }

    @Tool(description = "Look up an order. Returns its status (PENDING, CONFIRMED, FAILED, REFUNDED, "
            + "NOT_FOUND or UNKNOWN), amount, and the paymentId used to pay for it.")
    public OrderView getOrder(@ToolParam(description = "Order id, for example ORD-1001") String orderId) {
        return lookup(
                () -> orders.get().uri("/api/orders/{id}", orderId).retrieve().body(OrderView.class),
                status -> new OrderView(orderId, null, null, null, status, null));
    }

    @Tool(description = "Ask the payment gateway for a payment's status: CAPTURED (money collected), "
            + "AUTHORIZED, FAILED, REFUNDED, NOT_FOUND or UNKNOWN.")
    public PaymentView getPaymentStatus(
            @ToolParam(description = "Gateway payment id, for example pay_1001") String paymentId) {
        return lookup(
                () -> orders.get().uri("/api/payments/{id}", paymentId).retrieve().body(PaymentView.class),
                status -> new PaymentView(paymentId, status, null, null));
    }

    @Tool(description = "Ask the customer's bank whether the payment was debited: DEBITED, NOT_DEBITED, "
            + "REVERSED, NOT_FOUND or UNKNOWN. The reference is the gateway payment id.")
    public BankView getBankTransactionStatus(
            @ToolParam(description = "Payment reference, same value as the gateway payment id") String reference) {
        return lookup(
                () -> bank.get().uri("/api/bank/transactions/{ref}", reference).retrieve().body(BankView.class),
                status -> new BankView(reference, status, null, null));
    }

    /** A failed lookup is reported as data (NOT_FOUND / UNKNOWN) so the model never has to guess. */
    private static <T> T lookup(Supplier<T> call, java.util.function.Function<String, T> fallback) {
        try {
            T result = call.get();
            return result != null ? result : fallback.apply("UNKNOWN");
        } catch (HttpClientErrorException.NotFound e) {
            return fallback.apply("NOT_FOUND");
        } catch (RestClientException e) {
            return fallback.apply("UNKNOWN");
        }
    }
}
