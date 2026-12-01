package com.ftr.agents.audit;

import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
public class AuditLog {

    private final JdbcClient jdbc;

    public AuditLog(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public void record(UUID complaintId, String agent, String detail) {
        jdbc.sql("insert into agent_audit (complaint_id, agent, detail) values (?, ?, ?)")
                .params(complaintId, agent, detail)
                .update();
    }
}
