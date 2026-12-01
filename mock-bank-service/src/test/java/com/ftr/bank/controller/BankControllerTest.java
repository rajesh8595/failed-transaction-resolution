package com.ftr.bank.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ftr.bank.repository.BankLedger;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(BankController.class)
@Import(BankLedger.class)
class BankControllerTest {

    @Autowired
    MockMvc mvc;

    @Test
    void returnsSeededTransaction() throws Exception {
        mvc.perform(get("/api/bank/transactions/pay_1001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DEBITED"))
                .andExpect(jsonPath("$.amount").value(1499.00));
    }

    @Test
    void unknownReferenceIs404() throws Exception {
        mvc.perform(get("/api/bank/transactions/pay_missing")).andExpect(status().isNotFound());
    }

    @Test
    void upsertChangesWhatTheBankReports() throws Exception {
        mvc.perform(put("/api/bank/transactions/pay_9001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"REVERSED\",\"amount\":10.00,\"currency\":\"INR\"}"))
                .andExpect(status().isOk());

        mvc.perform(get("/api/bank/transactions/pay_9001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REVERSED"));
    }
}
