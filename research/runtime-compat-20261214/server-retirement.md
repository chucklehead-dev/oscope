# Can oscope retire jolt-net?

Evaluate Plumeria first in an opt-in Jolt 0.8.34 profile. Keep the published
network fix in the compatibility job throughout the trial. The production
floor is 0.8.6. [Plumeria](https://github.com/jlt-commons/plumeria/tree/4ecd647288a6535ff2b43bfe9656a57ea06865db)
requires 0.8.15 and [ring-chez-adapter](https://github.com/jolt-lang/ring-chez-adapter/tree/1e8c5bc27af897110a9ccb20aa00dc4370e1b425)
requires 0.8.22. A full switch requires a separate runtime decision.

The inbound dependency path is casselc/jolt-http → jolt-tcp → jolt-net.
These are independently maintained libraries. Replacing them reduces the
networking code we maintain. Switching the outbound HTTP client has no
effect on this path.

## Isolated measurements

Run from oscope with JOLT_BIN set to the stock binary and OUT a new path.

```sh
"$C" python3 research/runtime-compat-20261214/server-probe.py "$OUT"
```

C is the workspace jolt-with-chez-10.4.1 wrapper. The probe copies the root
manifest, substitutes the direct server dependency and resolves with -Srepro
without aliases. Both resolved classpaths omitted all three Git dependencies.
Both listeners bound 127.0.0.1 on port zero, answered POSTs and stopped cleanly
on Linux amd64. This tests a small Ring handler with ASCII input. It does
not load oscope or exercise binary exports, OTLP decoding or concurrency.

| Body bytes | Plumeria fixed / chunked | ring-chez fixed / chunked |
|---|---|---|
| 5 | 200 / 200 | 200 / 200 |
| 1,048,576 | 200 / 200 | 413 / 200 |
| 1,048,577 | 413 / 413 | 413 / 413 |

The final chunk carried one byte. In an earlier run with two bytes in the
first chunk and the rest in the second, both listeners closed early enough
for the client to see a broken pipe on oversized input. Exercise client
disconnects and vary chunk boundaries in the next tests.

Plumeria's buffered :max-body matches the OTLP body limit directly.
Ring-chez's :max-request-bytes includes headers for fixed-length requests.
It needs an explicit header budget and a separate body check. Either
implementation needs a bounded reader on streamed requests. Check aggregate
memory with slow clients since buffering before admission can multiply the
per-request limit by the number of connections.

## Trial and decisions

1. Isolate start, actual port, stop and body operations behind an oscope
   adapter. Move jolt.http.body protocol references out of OTLP, the editor
   and web downloads. Keep the existing bounded InputStream path. Exercise
   both the standalone server and embedded viewer. Use an independent socket
   client in the seven test namespaces using teensyp.client. Resolve root,
   test and embedded graphs again and check the physical providers.
2. Keep blocking chDB calls off Plumeria's connection fibers. Try its
   [handler pool](https://github.com/jlt-commons/plumeria/blob/4ecd647288a6535ff2b43bfe9656a57ea06865db/docs/guide/handlers.md)
   with bounded admission before enqueue. The current worker-plus-queue cap
   rejects synchronously and closes the connection before invoking the
   handler. A connection cap, parked waiters or a 503 response each change
   that contract. Review any change before rollout. Test ring-chez as a
   fallback if bounded admission or draining needs invasive changes.
3. Run Hegel properties over sizes, framing, malformed input and disconnects.
   Swarm saturation, cancellation, shutdown and restart. Assert one release
   of each binary export on success or disconnect, bounded queues and no
   database close while handlers are active. Repeat the cold, embedded,
   typed socket and Durable gates.
4. Pair runs against the fixed stack with alternating order, identical
   worker limits and real OTLP and download traffic. Report throughput,
   p95/p99 latency, peak RSS, rejection latency and drain time. Review
   repeatable regressions and the runtime floor before changing defaults.
   No throughput comparison was made by this probe.
