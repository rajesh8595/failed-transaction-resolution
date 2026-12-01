package com.ftr.bank.entity;

import com.ftr.common.events.BankDebitState;
import java.math.BigDecimal;

/** One debit as the bank sees it, keyed by payment reference. */
public record BankTransaction(String reference, BankDebitState status, BigDecimal amount, String currency) {
}
