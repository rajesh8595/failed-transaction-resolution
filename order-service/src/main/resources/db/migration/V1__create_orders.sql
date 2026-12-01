create table orders (
    id                       varchar(64) primary key,
    customer_id              varchar(64)    not null,
    amount                   numeric(14, 2) not null,
    currency                 varchar(3)     not null,
    status                   varchar(32)    not null,
    payment_id               varchar(64)    not null unique,
    -- Only read by the simulated gateway; ignored when provider=razorpay.
    simulated_gateway_status varchar(32)    not null,
    refund_reference         varchar(64)
);
