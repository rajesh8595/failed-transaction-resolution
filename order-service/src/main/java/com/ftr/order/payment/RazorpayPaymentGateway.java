package com.ftr.order.payment;

import com.fasterxml.jackson.databind.JsonNode;
import com.ftr.common.events.GatewayPaymentState;
import java.math.BigDecimal;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.util.Assert;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

/**
 * Razorpay REST API, intended for test-mode keys (rzp_test_...).
 * Amounts on the wire are in the smallest currency unit (paise).
 */
@Component
@ConditionalOnProperty(name = "payment.gateway.provider", havingValue = "razorpay")
public class RazorpayPaymentGateway implements PaymentGateway {

    private final RestClient client;

    public RazorpayPaymentGateway(RestClient.Builder builder,
                                  @Value("${payment.gateway.razorpay.base-url}") String baseUrl,
                                  @Value("${payment.gateway.razorpay.key-id}") String keyId,
                                  @Value("${payment.gateway.razorpay.key-secret}") String keySecret) {
        Assert.hasText(keyId, "RAZORPAY_KEY_ID is required when payment.gateway.provider=razorpay");
        Assert.hasText(keySecret, "RAZORPAY_KEY_SECRET is required when payment.gateway.provider=razorpay");
        this.client = builder.baseUrl(baseUrl)
                .defaultHeaders(headers -> headers.setBasicAuth(keyId, keySecret))
                .build();
    }

    @Override
    public PaymentInfo fetch(String paymentId) {
        try {
            JsonNode body = client.get().uri("/payments/{id}", paymentId).retrieve().body(JsonNode.class);
            if (body == null) {
                return new PaymentInfo(paymentId, GatewayPaymentState.UNKNOWN, null, null);
            }
            return new PaymentInfo(paymentId, mapStatus(body.path("status").asText()),
                    BigDecimal.valueOf(body.path("amount").asLong()).movePointLeft(2),
                    body.path("currency").asText(null));
        } catch (HttpClientErrorException.NotFound | HttpClientErrorException.BadRequest e) {
            // Razorpay answers 400 BAD_REQUEST_ERROR for ids that do not exist.
            return PaymentInfo.notFound(paymentId);
        }
    }

    @Override
    public String refund(String paymentId, BigDecimal amount) {
        JsonNode body = client.post().uri("/payments/{id}/refund", paymentId)
                .body(Map.of("amount", amount.movePointRight(2).longValueExact()))
                .retrieve()
                .body(JsonNode.class);
        Assert.state(body != null && body.hasNonNull("id"), "Razorpay refund returned no refund id");
        return body.get("id").asText();
    }

    static GatewayPaymentState mapStatus(String razorpayStatus) {
        return switch (razorpayStatus) {
            case "captured" -> GatewayPaymentState.CAPTURED;
            case "created", "authorized" -> GatewayPaymentState.AUTHORIZED;
            case "refunded" -> GatewayPaymentState.REFUNDED;
            case "failed" -> GatewayPaymentState.FAILED;
            default -> GatewayPaymentState.UNKNOWN;
        };
    }
}
