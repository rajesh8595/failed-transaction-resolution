-- One row per agent step, so every automated decision can be traced afterwards.
create table agent_audit (
    id           bigserial primary key,
    complaint_id uuid        not null,
    agent        varchar(32) not null,
    detail       text        not null,
    created_at   timestamptz not null default now()
);

create index idx_agent_audit_complaint on agent_audit (complaint_id);
