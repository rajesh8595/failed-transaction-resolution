package com.ftr.agents.investigation;

import com.ftr.agents.audit.AuditLog;
import com.ftr.common.events.BankDebitState;
import com.ftr.common.events.ComplaintTriagedEvent;
import com.ftr.common.events.Findings;
import com.ftr.common.events.GatewayPaymentState;
import com.ftr.common.events.InvestigationCompletedEvent;
import com.ftr.common.events.OrderState;
import com.ftr.common.events.Topics;
import java.math.BigDecimal;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * Agent 2 (Spring AI + MCP). Gathers the three facts a decision needs: order status,
 * gateway payment status and bank debit status. Its only tools are the read-only lookups
 * served by transaction-mcp-server.
 */
@Component
public class InvestigationAgent {

    private static final Logger log = LoggerFactory.getLogger(InvestigationAgent.class);

    private static final String SYSTEM = """
            You investigate "money debited but order not confirmed" complaints for a payments team.

            Use the tools to establish three facts:
            1. The order's status. The order record also gives the payment id used for that order.
            2. The payment's status at the payment gateway.
            3. Whether the customer's bank debited the payment. The bank reference is the payment id.

            Prefer the payment id from the order record. If the customer supplied a different \
            payment id, investigate the order's own payment id and mention the mismatch in the notes.

            Report each status exactly as the tool returned it. If a tool reports NOT_FOUND or \
            UNKNOWN, or you could not call it, report that value; never infer a status from the \
            customer's account of events. Report the amount from the payment gateway, or from the \
            order if the gateway gave none. In the notes, state in one or two sentences anything a \
            reviewer should know, such as amounts that disagree between systems; otherwise say the \
            records are consistent.
            """;

    private static final String USER = """
            Order id: {orderId}
            Payment id supplied by the customer: {paymentId}
            Complaint summary: {summary}
            """;

    public record InvestigationResult(String paymentId, OrderState orderStatus, GatewayPaymentState gatewayStatus,
                                      BankDebitState bankStatus, BigDecimal amount, String notes) {
    }

    private final ChatClient chat;
    private final KafkaTemplate<String, Object> kafka;
    private final AuditLog audit;

    public InvestigationAgent(ChatClient.Builder chatClientBuilder, ToolCallbackProvider mcpTools,
                              KafkaTemplate<String, Object> kafka, AuditLog audit) {
        this.chat = chatClientBuilder.defaultSystem(SYSTEM).defaultToolCallbacks(mcpTools).build();
        this.kafka = kafka;
        this.audit = audit;
    }

    @KafkaListener(topics = Topics.COMPLAINT_TRIAGED, groupId = "investigation-agent")
    public void onComplaintTriaged(ComplaintTriagedEvent event) {
        InvestigationResult result = chat.prompt()
                .user(user -> user.text(USER)
                        .param("orderId", event.orderId())
                        .param("paymentId", StringUtils.hasText(event.paymentId()) ? event.paymentId() : "(not given)")
                        .param("summary", event.summary() == null ? "" : event.summary()))
                .call()
                .entity(InvestigationResult.class);
        if (result == null) {
            throw new IllegalStateException("Investigation returned no result for complaint " + event.complaintId());
        }

        Findings findings = new Findings(
                result.orderStatus() != null ? result.orderStatus() : OrderState.UNKNOWN,
                result.gatewayStatus() != null ? result.gatewayStatus() : GatewayPaymentState.UNKNOWN,
                result.bankStatus() != null ? result.bankStatus() : BankDebitState.UNKNOWN,
                result.amount(),
                result.notes());
        String paymentId = StringUtils.hasText(result.paymentId()) ? result.paymentId() : event.paymentId();

        audit.record(event.complaintId(), "investigation", findings.toString());
        kafka.send(Topics.INVESTIGATION_COMPLETED, event.complaintId().toString(), new InvestigationCompletedEvent(
                event.complaintId(), event.customerId(), event.orderId(), paymentId, event.summary(), findings,
                Instant.now()));
        log.info("Complaint {} investigated: order={}, gateway={}, bank={}", event.complaintId(),
                findings.orderStatus(), findings.gatewayStatus(), findings.bankStatus());
    }
}
