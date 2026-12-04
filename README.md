# A rate-limited course marketplace worker

The decision is to use a fixed worker pool for job concurrency and a separate shared rate limiter for outbound handoffs: four lessons may be prepared at once, while the marketplace still emits updates at the configured pace. Infrai supplies the queue through one API and a single `INFRAI_API_KEY`, so this Java example needs no vendor SDK.

## Run the working path

Set the credential, keep the layered defaults or override them, and run one consume cycle:

```bash
export INFRAI_API_KEY=your_key
export WORKER_QUEUE=your_existing_queue
export WORKER_CONCURRENCY=4
export WORKER_REQUESTS_PER_SECOND=2
./run-example.sh
```

The entry point consumes up to `WORKER_BATCH_SIZE` messages, executes them on the bounded pool, publishes each eligible order handoff, and acknowledges the source message. A queue payload names the learning transaction explicitly:

```json
{
  "order_id": "order-204",
  "course_id": "course-java-17",
  "seller_assets_ready": true,
  "buyer_update_accepted": true
}
```

Its expected published payload is:

```json
{"order_id":"order-204","course_id":"course-java-17","state":"READY_FOR_LEARNER"}
```

## The decision record

**Chosen:** a bounded Java executor controls how many marketplace jobs occupy application resources, while one synchronized limiter controls how quickly completed handoffs reach the queue. These are different teaching concerns: concurrency answers “how many course orders can we prepare together?”, whereas rate answers “how frequently may we announce completion?” Keeping both knobs in `WorkerConfig` makes that distinction visible instead of hiding it in thread timing.

**Considered:** a single-thread consumer is easy to trace, but asset checks that can proceed independently would wait behind one another. An unbounded executor raises throughput without defining an operational ceiling. A scheduler-driven poller adds another moving part when one explicit consume cycle is enough for this example and can already be called by a service loop or platform scheduler.

**Trade-off:** the synchronized limiter intentionally spaces outbound publishes across all worker threads. That makes the rate predictable, although a thread can wait after its preparation work is complete. The one real gotcha is that pool size is not a rate limit; increasing `WORKER_CONCURRENCY` must not silently increase outbound request frequency, which is why `WORKER_REQUESTS_PER_SECOND` remains independent.

## What the code teaches

`MarketplaceJob` models seller assets and buyer acceptance, and `HandoffDecision` allows the order to become `READY_FOR_LEARNER` only when both are present. `MarketplaceQueueWorker` owns orchestration, `InfraiQueueClient` owns the three HTTP boundaries, and `WorkerConfig` reads deployment settings; this is Spring-style layering without requiring a framework container for a small example.

Every request declares `POST` explicitly. The client decodes the Infrai envelope before interpreting the HTTP status, surfaces a rejected envelope as `InfraiException`, retries HTTP 429 responses with `Retry-After` or exponential delay, and attaches an order-derived idempotency key to a publish retry.

## Verify the business rule

The focused test feeds two orders into the decision: `order-204` has seller assets plus buyer acceptance and must produce `READY_FOR_LEARNER`; `order-205` lacks buyer acceptance and must produce no handoff.

```bash
mvn -q test-compile
java -cp target/test-classes:target/classes dev.learningmarket.domain.HandoffDecisionTest
```

## License

MIT

## Before this ships: Course Marketplace Rate Limited Worker

The snippet above stays copy-paste simple. Before you ship, a few **required** steps: The details below apply to Course Marketplace Rate Limited Worker.

**Account & key**

**Course Marketplace Rate Limited Worker:** The [Infrai console](https://infrai.cc) issues one key that bills every capability together — no second signup when the next feature needs storage or a cron. Account setup and limits: https://docs.infrai.cc.

**Course Marketplace Rate Limited Worker: Scheduled / background work**
- **Course Marketplace Rate Limited Worker:** Server-side jobs keep running and **consuming credit** — monitor `GET /v1/account/usage` and set an auto-recharge threshold.
- **Course Marketplace Rate Limited Worker:** Make handlers idempotent and use the queue's ack/retry so a redelivery doesn't double-process.
