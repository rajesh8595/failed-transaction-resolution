package com.ftr.bank.controller;

import com.ftr.bank.entity.BankTransaction;
import com.ftr.bank.repository.BankLedger;
import com.ftr.common.events.BankDebitState;
import java.math.BigDecimal;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/bank/transactions")
public class BankController {

    private final BankLedger ledger;

    public BankController(BankLedger ledger) {
        this.ledger = ledger;
    }

    @GetMapping("/{reference}")
    public ResponseEntity<BankTransaction> status(@PathVariable String reference) {
        return ledger.find(reference).map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
    }

    /** Test hook: create or change a transaction to set up a scenario. */
    @PutMapping("/{reference}")
    public BankTransaction upsert(@PathVariable String reference, @RequestBody UpsertRequest request) {
        return ledger.save(new BankTransaction(reference, request.status(), request.amount(), request.currency()));
    }

    public record UpsertRequest(BankDebitState status, BigDecimal amount, String currency) {
    }
}
