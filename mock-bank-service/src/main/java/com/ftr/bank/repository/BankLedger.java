package com.ftr.bank.repository;

import com.ftr.bank.entity.BankTransaction;
import com.ftr.common.events.BankDebitState;
import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;

/** In-memory ledger keyed by payment reference. Seeded to match order-service's demo orders. */
@Repository
public class BankLedger {

    private final Map<String, BankTransaction> transactions = new ConcurrentHashMap<>();

    public BankLedger() {
        put("pay_1001", BankDebitState.DEBITED, "1499.00");
        put("pay_1002", BankDebitState.DEBITED, "2599.00");
        put("pay_1003", BankDebitState.DEBITED, "899.00");
        put("pay_1004", BankDebitState.NOT_DEBITED, "349.00");
        put("pay_1005", BankDebitState.DEBITED, "1250.00");
        put("pay_1006", BankDebitState.DEBITED, "75000.00");
    }

    public Optional<BankTransaction> find(String reference) {
        return Optional.ofNullable(transactions.get(reference));
    }

    public BankTransaction save(BankTransaction transaction) {
        transactions.put(transaction.reference(), transaction);
        return transaction;
    }

    private void put(String reference, BankDebitState status, String amount) {
        save(new BankTransaction(reference, status, new BigDecimal(amount), "INR"));
    }
}
