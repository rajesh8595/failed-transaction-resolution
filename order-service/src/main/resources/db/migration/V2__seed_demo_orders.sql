-- Demo scenarios. The matching bank records are seeded in mock-bank-service (BankLedger).
insert into orders (id, customer_id, amount, currency, status, payment_id, simulated_gateway_status) values
    -- captured + debited, order stuck            -> CONFIRM_ORDER
    ('ORD-1001', 'cust-1', 1499.00,  'INR', 'PENDING',   'pay_1001', 'CAPTURED'),
    -- captured + debited, order failed            -> REFUND
    ('ORD-1002', 'cust-2', 2599.00,  'INR', 'FAILED',    'pay_1002', 'CAPTURED'),
    -- already confirmed                           -> NO_ACTION
    ('ORD-1003', 'cust-3', 899.00,   'INR', 'CONFIRMED', 'pay_1003', 'CAPTURED'),
    -- payment failed, bank never debited          -> NO_ACTION
    ('ORD-1004', 'cust-4', 349.00,   'INR', 'PENDING',   'pay_1004', 'FAILED'),
    -- payment failed at gateway but bank debited  -> ESCALATE (bank reversal needed)
    ('ORD-1005', 'cust-5', 1250.00,  'INR', 'PENDING',   'pay_1005', 'FAILED'),
    -- refund above the auto-refund limit          -> ESCALATE
    ('ORD-1006', 'cust-6', 75000.00, 'INR', 'FAILED',    'pay_1006', 'CAPTURED');
