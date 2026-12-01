package com.ftr.agents.resolution;

import com.ftr.common.events.BankDebitState;
import com.ftr.common.events.Findings;
import com.ftr.common.events.GatewayPaymentState;
import com.ftr.common.events.OrderState;
import com.ftr.common.events.ResolutionAction;
import java.math.BigDecimal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * The fixed rules that stand between the model and any money movement. The model
 * proposes an action; this class computes the one action the evidence permits, and a
 * proposal that differs is replaced by ESCALATE. The model can always choose to escalate,
 * but it cannot talk its way into a confirm or a refund.
 */
@Component
public class ResolutionGuardrails {

    public record Decision(ResolutionAction action, String rationale, boolean overridden) {
    }

    private final BigDecimal autoRefundLimit;

    public ResolutionGuardrails(@Value("${ftr.resolution.auto-refund-limit}") BigDecimal autoRefundLimit) {
        this.autoRefundLimit = autoRefundLimit;
    }

    /** The single action the evidence supports. Anything unclear is ESCALATE. */
    public ResolutionAction permitted(Findings findings) {
        if (findings == null || findings.orderStatus() == null || findings.gatewayStatus() == null
                || findings.bankStatus() == null) {
            return ResolutionAction.ESCALATE;
        }
        OrderState order = findings.orderStatus();
        GatewayPaymentState gateway = findings.gatewayStatus();
        BankDebitState bank = findings.bankStatus();

        if (order == OrderState.CONFIRMED) {
            return ResolutionAction.NO_ACTION;
        }
        if (order == OrderState.REFUNDED || gateway == GatewayPaymentState.REFUNDED
                || bank == BankDebitState.REVERSED) {
            return ResolutionAction.NO_ACTION;
        }
        if (order != OrderState.PENDING && order != OrderState.FAILED) {
            return ResolutionAction.ESCALATE;
        }
        if (bank == BankDebitState.NOT_DEBITED
                && (gateway == GatewayPaymentState.FAILED || gateway == GatewayPaymentState.AUTHORIZED)) {
            return ResolutionAction.NO_ACTION;
        }
        if (gateway == GatewayPaymentState.CAPTURED && bank == BankDebitState.DEBITED) {
            if (order == OrderState.PENDING) {
                return ResolutionAction.CONFIRM_ORDER;
            }
            boolean withinLimit = findings.amount() != null && findings.amount().compareTo(autoRefundLimit) <= 0;
            return withinLimit ? ResolutionAction.REFUND : ResolutionAction.ESCALATE;
        }
        return ResolutionAction.ESCALATE;
    }

    public Decision review(Findings findings, ResolutionAction proposed, String rationale) {
        if (proposed == null) {
            return new Decision(ResolutionAction.ESCALATE, "The resolution agent proposed no action", true);
        }
        if (proposed == ResolutionAction.ESCALATE) {
            return new Decision(ResolutionAction.ESCALATE, rationale, false);
        }
        ResolutionAction permitted = permitted(findings);
        if (proposed == permitted) {
            return new Decision(proposed, rationale, false);
        }
        return new Decision(ResolutionAction.ESCALATE, "Proposed " + proposed + " but the evidence permits "
                + permitted + " (" + findings + "). Agent rationale: " + rationale, true);
    }
}
