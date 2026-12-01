# Payment reconciliation policy

This policy covers complaints of the form "money was debited but my order was not confirmed".

## Evidence required

A decision needs three independent facts: the order status from the order system, the payment
status from the payment gateway, and the debit status from the customer's bank. A decision must
never be based on what the customer says alone.

## Payment captured, bank debited, order still pending

The payment succeeded and the confirmation was lost between the gateway and the order system,
usually a missed webhook or a timeout. The correct action is CONFIRM_ORDER. Do not refund: the
customer wants the order and has paid for it.

## Payment captured, bank debited, order failed

The order could not be completed (stock released, order expired, or fulfilment rejected it) but
the money was collected. The correct action is REFUND for the full captured amount.

## Order already confirmed

The complaint is out of date or the customer has not seen the confirmation. The correct action is
NO_ACTION. Tell the customer the order is confirmed.

## Bank not debited and payment not captured

No money left the customer's account. Banks often show a temporary hold that disappears on its
own. The correct action is NO_ACTION. Tell the customer no money was taken and they can retry.

## Payment failed at the gateway but the bank shows a debit

The gateway never collected the money, so the gateway cannot refund it. The bank must reverse the
debit, which normally happens automatically within 5 to 7 working days. This needs a payments
operations specialist to raise a reconciliation request with the bank. The correct action is
ESCALATE.

## Already refunded or reversed

If the gateway reports REFUNDED, the order is REFUNDED, or the bank reports REVERSED, the money is
already on its way back. The correct action is NO_ACTION.

## Missing, unknown or contradictory evidence

If any system reports NOT_FOUND or UNKNOWN, or the amounts reported by the systems disagree, the
correct action is ESCALATE. Never guess.
