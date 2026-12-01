create table complaints (
    id                   uuid primary key,
    customer_id          varchar(64)  not null,
    order_id             varchar(64),
    payment_id           varchar(64),
    amount               numeric(14, 2),
    currency             varchar(3),
    description          text         not null,
    status               varchar(32)  not null,
    resolution_action    varchar(32),
    resolution_rationale text,
    customer_message     text,
    created_at           timestamptz  not null,
    updated_at           timestamptz  not null
);

create index idx_complaints_customer on complaints (customer_id);
