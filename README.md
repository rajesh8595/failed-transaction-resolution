# failed-transaction-resolution

Money is debited but the order is not confirmed, and customers wait days for support to reconcile it.
This is an event-driven multi-agent system that resolves those complaints automatically: it checks
the order, the payment gateway and the bank, then confirms the order, refunds the payment, or hands
the case to a human.

> **Status: scaffold, not yet built.** The code was written without a JDK 21 / Maven / Docker
> toolchain available, so it has not been compiled or run. Expect to fix some compile errors on the
> first `mvn verify`, most likely in `resolution-agents`, where the Spring AI and LangChain4j APIs
> are used.

## How a complaint is resolved

```mermaid
flowchart LR
    C[Customer] -->|POST /api/complaints| GW[api-gateway]
    GW --> CS[complaint-service]
    CS -->|ftr.complaint.received| T[Triage agent]
    T -->|ftr.complaint.triaged| I[Investigation agent]
    I -->|ftr.investigation.completed| R[Resolution agent]
    R -->|ftr.complaint.resolved| CS
    T -.->|not in scope: escalate| CS
    I <-->|MCP tools| MCP[transaction-mcp-server]
    MCP --> OS[order-service]
    MCP --> B[mock-bank-service]
    OS --> PG[Razorpay test mode or simulated gateway]
    R <-->|RAG| V[(pgvector: policies)]
    R -->|confirm / refund| OS
```

1. **complaint-service** stores the complaint and publishes `ftr.complaint.received`. The API answers
   `202 Accepted`; the outcome is read later with `GET /api/complaints/{id}`.
2. **Triage agent** (Spring AI) classifies the complaint and extracts the order and payment ids from
   the free text. Anything that is not a "debited but not confirmed" case is escalated at once.
3. **Investigation agent** (Spring AI + MCP) calls three read-only tools to get the order status, the
   gateway payment status and the bank debit status.
4. **Resolution agent** (LangChain4j + RAG) retrieves the relevant company policy from pgvector and
   proposes one of `CONFIRM_ORDER`, `REFUND`, `NO_ACTION`, `ESCALATE`, with a rationale and a message
   for the customer.
5. **Guardrails** (plain Java) compute the one action the evidence permits. A proposal that differs
   is replaced by `ESCALATE`. Only then is the action executed against order-service.
6. **complaint-service** consumes `ftr.complaint.resolved` and records the outcome.

### Why the model cannot move money on its own

- The MCP tools are read-only. Confirm and refund are called by `ResolutionExecutor`, ordinary code.
- `ResolutionGuardrails` decides what is allowed from the three statuses and the refund limit; the
  model's proposal is only accepted if it matches.
- order-service re-checks the gateway itself before confirming or refunding, and both endpoints are
  idempotent, so a redelivered Kafka event cannot refund twice.
- Complaint text is treated as untrusted input in every prompt.
- The gateway exposes complaints and read-only order lookups; confirm and refund are not routed.

### Decision rules

| Order | Gateway | Bank | Action |
|---|---|---|---|
| PENDING | CAPTURED | DEBITED | CONFIRM_ORDER |
| FAILED | CAPTURED | DEBITED | REFUND (ESCALATE above the auto-refund limit) |
| CONFIRMED | any | any | NO_ACTION |
| PENDING / FAILED | FAILED / AUTHORIZED | NOT_DEBITED | NO_ACTION |
| any REFUNDED, or bank REVERSED | | | NO_ACTION |
| PENDING / FAILED | FAILED | DEBITED | ESCALATE (bank reversal needed) |
| anything NOT_FOUND / UNKNOWN | | | ESCALATE |

## Modules

| Module | Port | Purpose |
|---|---|---|
| [common-events](common-events/) | | Kafka topic names and event records shared by all services |
| [api-gateway](api-gateway/) | 8080 | Spring Cloud Gateway, the public entry point |
| [complaint-service](complaint-service/) | 8081 | Complaint API, Postgres, Kafka producer and consumer |
| [order-service](order-service/) | 8082 | Orders, payment gateway client, confirm and refund |
| [mock-bank-service](mock-bank-service/) | 8083 | Mock bank transaction-status API |
| [transaction-mcp-server](transaction-mcp-server/) | 8084 | MCP server exposing the three lookup tools |
| [resolution-agents](resolution-agents/) | 8085 | The three agents, guardrails, RAG index, audit log |

## Tech stack

Java 21, Spring Boot 3.5, Spring Cloud 2025.0 (Gateway), Spring AI 1.1 (Anthropic chat model, MCP
client and server), LangChain4j 1.24 (AiServices, pgvector store, in-process MiniLM embeddings),
Apache Kafka, PostgreSQL with pgvector, Flyway, Razorpay test mode or a simulated gateway, a mock
bank API, JUnit 5, Mockito, Testcontainers, Docker Compose, Kubernetes.

The agents use Claude (`claude-opus-5-5` by default, set `ANTHROPIC_MODEL` to change it).

## Run it

Prerequisites: Docker with Compose, and an Anthropic API key.

Create a `.env` file in the repository root:

```
ANTHROPIC_API_KEY=your-key
# Optional
ANTHROPIC_MODEL=claude-opus-5-5
AUTO_REFUND_LIMIT=50000
PAYMENT_GATEWAY_PROVIDER=simulated
RAZORPAY_KEY_ID=
RAZORPAY_KEY_SECRET=
```

Then:

```
docker compose up --build
```

File a complaint and read the outcome:

```
curl -X POST http://localhost:8080/api/complaints -H "Content-Type: application/json" \
  -d '{"customerId":"cust-1","orderId":"ORD-1001","description":"Rs 1499 was debited from my account but the order still shows pending."}'

curl http://localhost:8080/api/complaints/<id-from-the-response>
```

### Seeded scenarios

| Order | Situation | Expected outcome |
|---|---|---|
| ORD-1001 | captured, debited, order pending | order confirmed |
| ORD-1002 | captured, debited, order failed | refund issued |
| ORD-1003 | order already confirmed | no action |
| ORD-1004 | payment failed, bank not debited | no action |
| ORD-1005 | payment failed, bank debited | escalated |
| ORD-1006 | refund of 75,000, above the limit | escalated |

The audit trail for a complaint is in the `agent_audit` table of the `agents` database.

### Razorpay test mode

Set `PAYMENT_GATEWAY_PROVIDER=razorpay` with `rzp_test_...` keys. Orders must then carry real
test-mode payment ids, so insert your own rows into `orders` (and matching bank records with
`PUT /api/bank/transactions/{paymentId}` on mock-bank-service) instead of using the seeded ones.

## Build and test

Requires JDK 21 and Maven 3.9+.

```
mvn test      # unit tests, no Docker needed
mvn verify    # also runs ComplaintFlowIT (Testcontainers: needs Docker)
```

- `ResolutionGuardrailsTest`: every row of the decision table, plus overridden proposals.
- `OrderServiceTest`: confirm and refund rules and idempotency.
- `BankControllerTest`: mock bank API.
- `ComplaintFlowIT`: complaint API against real Postgres and Kafka containers.

There is no automated test that calls the model; the agents' prompts are exercised only by running
the stack.

## Kubernetes

```
kubectl apply -f k8s/00-namespace.yaml
cp k8s/01-secret.example.yaml k8s/01-secret.yaml   # fill in, then:
kubectl apply -f k8s/01-secret.yaml
kubectl apply -f k8s/02-config.yaml -f k8s/03-postgres.yaml -f k8s/04-kafka.yaml
kubectl apply -f k8s/10-apps.yaml
```

Build and push the six images first (see the comment at the top of
[k8s/10-apps.yaml](k8s/10-apps.yaml)). The Kafka and Postgres manifests are single-node and meant
for development.

## Known gaps

- Events that fail three times go to `<topic>-dlt`; nothing consumes those topics yet, so a
  complaint stuck there stays `RECEIVED` until someone replays it.
- complaint-service publishes inside its database transaction rather than through an outbox.
- `resolution-agents` must run as a single replica because it rebuilds the policy index at startup.
- No authentication on any API.
