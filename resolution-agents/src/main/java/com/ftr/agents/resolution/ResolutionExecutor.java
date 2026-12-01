package com.ftr.agents.resolution;

import com.ftr.common.events.ResolutionAction;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

/**
 * Carries out an approved action against order-service. Plain code, no model involved.
 * Both endpoints are idempotent, so a redelivered event cannot confirm or refund twice.
 */
@Component
public class ResolutionExecutor {

    /** order-service refused the action (HTTP 409 or 404): its own checks disagree with ours. */
    public static class ActionRejectedException extends RuntimeException {

        public ActionRejectedException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    private final RestClient orders;

    public ResolutionExecutor(RestClient.Builder builder, @Value("${ftr.order-service-url}") String orderServiceUrl) {
        this.orders = builder.baseUrl(orderServiceUrl).build();
    }

    public void execute(ResolutionAction action, String orderId) {
        switch (action) {
            case CONFIRM_ORDER -> post("/api/orders/{id}/confirm", orderId);
            case REFUND -> post("/api/orders/{id}/refund", orderId);
            case NO_ACTION, ESCALATE -> {
            }
        }
    }

    private void post(String path, String orderId) {
        try {
            orders.post().uri(path, orderId).retrieve().toBodilessEntity();
        } catch (HttpClientErrorException.Conflict | HttpClientErrorException.NotFound e) {
            throw new ActionRejectedException("order-service rejected " + path.substring(path.lastIndexOf('/') + 1)
                    + " for order " + orderId + ": " + e.getStatusText(), e);
        }
    }
}
