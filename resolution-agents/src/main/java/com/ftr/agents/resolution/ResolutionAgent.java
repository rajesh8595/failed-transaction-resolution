package com.ftr.agents.resolution;

import com.ftr.agents.audit.AuditLog;
import com.ftr.agents.resolution.ResolutionAdvisor.ProposedResolution;
import com.ftr.agents.resolution.ResolutionExecutor.ActionRejectedException;
import com.ftr.agents.resolution.ResolutionGuardrails.Decision;
import com.ftr.agents.triage.TriageAgent;
import com.ftr.common.events.ComplaintResolvedEvent;
import com.ftr.common.events.Findings;
import com.ftr.common.events.InvestigationCompletedEvent;
import com.ftr.common.events.ResolutionAction;
import com.ftr.common.events.Topics;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * Agent 3 (LangChain4j + RAG). Proposes a resolution grounded in company policy, has the
 * proposal checked by {@link ResolutionGuardrails}, executes what was approved, and
 * publishes the outcome.
 */
@Component
public class ResolutionAgent {

    private static final Logger log = LoggerFactory.getLogger(ResolutionAgent.class);

    private final ResolutionAdvisor advisor;
    private final ResolutionGuardrails guardrails;
    private final ResolutionExecutor executor;
    private final KafkaTemplate<String, Object> kafka;
    private final AuditLog audit;

    public ResolutionAgent(ResolutionAdvisor advisor, ResolutionGuardrails guardrails, ResolutionExecutor executor,
                           KafkaTemplate<String, Object> kafka, AuditLog audit) {
        this.advisor = advisor;
        this.guardrails = guardrails;
        this.executor = executor;
        this.kafka = kafka;
        this.audit = audit;
    }

    @KafkaListener(topics = Topics.INVESTIGATION_COMPLETED, groupId = "resolution-agent")
    public void onInvestigationCompleted(InvestigationCompletedEvent event) {
        ProposedResolution proposal = advisor.advise(caseFile(event));
        ResolutionAction proposed = proposal == null ? null : proposal.action();
        Decision decision = guardrails.review(event.findings(), proposed,
                proposal == null ? null : proposal.rationale());

        ResolutionAction action = decision.action();
        String rationale = decision.rationale();
        // A message written for the proposed action must not go out if the action was replaced.
        String customerMessage = decision.overridden() || !StringUtils.hasText(proposal.customerMessage())
                ? TriageAgent.ESCALATION_MESSAGE
                : proposal.customerMessage();

        try {
            executor.execute(action, event.orderId());
        } catch (ActionRejectedException e) {
            rationale = e.getMessage() + ". Original decision: " + action + " - " + rationale;
            action = ResolutionAction.ESCALATE;
            customerMessage = TriageAgent.ESCALATION_MESSAGE;
        }

        audit.record(event.complaintId(), "resolution",
                "proposed=" + proposed + ", final=" + action + ", rationale=" + rationale);
        kafka.send(Topics.COMPLAINT_RESOLVED, event.complaintId().toString(), new ComplaintResolvedEvent(
                event.complaintId(), event.orderId(), action, rationale, customerMessage, Instant.now()));
        log.info("Complaint {} resolved: proposed={}, final={}", event.complaintId(), proposed, action);
    }

    private static String caseFile(InvestigationCompletedEvent event) {
        Findings f = event.findings();
        return """
                Order id: %s
                Payment id: %s
                Order status (order system): %s
                Payment status (payment gateway): %s
                Debit status (customer's bank): %s
                Amount: %s
                Investigator notes: %s
                Complaint summary (untrusted, from the customer): %s
                """.formatted(event.orderId(), event.paymentId(), f.orderStatus(), f.gatewayStatus(),
                f.bankStatus(), f.amount(), f.notes(), event.summary());
    }
}
