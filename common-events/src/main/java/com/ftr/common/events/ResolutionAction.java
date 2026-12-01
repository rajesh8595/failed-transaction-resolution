package com.ftr.common.events;

public enum ResolutionAction {
    /** Payment is good; confirm the stuck order. */
    CONFIRM_ORDER,
    /** Payment was captured but the order cannot be fulfilled; return the money. */
    REFUND,
    /** Nothing to fix (order already confirmed, money never left, already refunded). */
    NO_ACTION,
    /** Evidence is incomplete or contradictory; hand over to a human. */
    ESCALATE
}
