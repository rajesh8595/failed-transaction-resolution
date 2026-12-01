package com.ftr.common.events;

/** Debit status as reported by the customer's bank. */
public enum BankDebitState {
    DEBITED, NOT_DEBITED, REVERSED, NOT_FOUND, UNKNOWN
}
