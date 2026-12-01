package com.ftr.common.events;

/** Kafka topics, in the order a complaint travels through them. */
public final class Topics {

    /** complaint-service -> triage agent. Payload: {@link ComplaintReceivedEvent}. */
    public static final String COMPLAINT_RECEIVED = "ftr.complaint.received";

    /** triage agent -> investigation agent. Payload: {@link ComplaintTriagedEvent}. */
    public static final String COMPLAINT_TRIAGED = "ftr.complaint.triaged";

    /** investigation agent -> resolution agent. Payload: {@link InvestigationCompletedEvent}. */
    public static final String INVESTIGATION_COMPLETED = "ftr.investigation.completed";

    /** any agent -> complaint-service. Payload: {@link ComplaintResolvedEvent}. */
    public static final String COMPLAINT_RESOLVED = "ftr.complaint.resolved";

    private Topics() {
    }
}
