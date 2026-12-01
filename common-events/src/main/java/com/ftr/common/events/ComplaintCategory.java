package com.ftr.common.events;

public enum ComplaintCategory {
    /** Customer says money left their account but the order was not confirmed. */
    DEBITED_ORDER_NOT_CONFIRMED,
    /** Anything else; handled by a human. */
    OTHER
}
