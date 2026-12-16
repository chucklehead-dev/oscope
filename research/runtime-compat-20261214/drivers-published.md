# Published driver qualification · 2026-12-15

[Driver PR 305](https://github.com/chucklehead-dev/jolt-chdb/pull/305)
merged as `6e30933169a39fb4f2f1fcf25150802f81e8e5f0` after 20 checks.
The merged tree matches tested head 6a6516f. The root, embedded profile,
minimal app and Durable producer and reader selected the published driver
and a single DB source at `3f724e7e1119161a44a70a47f0d9a0f3f365f704`.
The ordinary pin, workflow checkout refs and fixture assertions agree.
No local DB or driver overrides participated.

## Results

Linux amd64, Chez 10.4.1, stock Jolt 0.8.34 and chDB 26.7.3.
The runtime-compat alias selects the compatible published networking
dependency. See the [reproduction commands](README.md#reproduction) and
[additional native suites](db-published.md).

| Gate | Passed |
|---|---|
| Headless | 364 tests and 3,565 assertions |
| UI on 0.8.34 and 0.8.6 | 282 tests and 2,413 assertions on each runtime |
| Hegel | 6 tests, 34 assertions including 60 configuration histories at seed 18446744073709551615 |
| chDB | 16 isolated fixtures and 243 assertions |
| Typed sockets | 5 fixtures and 158 assertions |
| Durable | 131 tests and 1,719 assertions plus 6 native fixtures and 86 assertions |
| Native UI, Langfuse profile and time controls | 15 tests and 89 assertions |
| Embedded profile | 20 tests and 532 assertions |
| Independent clickhouse-local reader | 1 test and 2 assertions |
| Chromium | 7 tests |
| Upstream JSON and HTTP comparison | Both headless and UI passed with the same counts |
| Embedded writer, reader and generation control | Passed with default and upstream HTTP |

The minimal fixture still reports a transitive time dependency conflict.
The resolved graph uses upstream time 80e5fc22. Selmer still reports a
dependency preparation warning. Neither warning prevented these checks.

In a separate consumer with only the two published driver dependencies,
[jolt-duckdb PR 1](https://github.com/chucklehead-dev/jolt-duckdb/pull/1)
at `435ee0497b4c216102f332dfbb57775977236282` and jolt-chdb shared the
same DB provider. Both require orders passed on both runtimes. Reusing
prepared statements preserved separate rows in identically named tables
and empty submissions returned no counts. DuckDB is not an oscope dependency.

The local evidence root is
`artifacts/jolt-0834-compat-20261214/land-drivers-15` in the workspace.
This run excludes external AWS, woven compiler recovery, GTK packaging
and hosted oscope CI. The 0.8.6 UI result does not qualify Durable on that
runtime.

## Hosted qualification boundary

The original 0.8.34 UI and HTTP job precompiled the test namespaces after
cold runs reported native error 2 in `jolt.net wake-read`. The [published
fix](https://github.com/casselc/jolt-net/pull/19) captures errno at the
native boundary. The compatibility alias now selects 7305478. CI starts
the listener tests in a separate empty compilation cache and checks the
log for reactor errors. Production selection is unchanged.

Two source-built 0.8.6 jobs also set Git's local abbreviation length to
eight. The default grew to nine on the hosted checkouts. The source SHAs,
expected version strings and exact equality checks remain unchanged.

## Published jolt-net requalification, December 15

Local Linux amd64, stock Jolt 0.8.34, Chez 10.4.1 and chDB 26.7.3.
The compatibility HTTP classpath contained exactly one published jolt-net
at 730547884ae5480a97448e8b9d94804ee1ef773c. No local library overrides.

| Gate | Passing tests / assertions |
|---|---|
| Empty-cache UI and Langfuse HTTP | 8 / 53 |
| Upstream JSON and HTTP together | 282 / 2,413 |
| Embedded HTTP | All five native receipt checks passed |
| Hegel properties and configuration swarm | 6 / 34, seed 20261215, 60 valid swarm cases |
| Headless | 364 / 3,565 |
| Typed sockets | 5 / 158 |
| Durable | 131 / 1,719 plus 6 native fixtures / 86 |

The first Durable run found a hard-coded /tmp expectation with an isolated
TMPDIR. The assertion now uses java.io.tmpdir, matching the runtime default.
Durable passed with that same isolated directory. No runtime code changed.
The [server trial](server-retirement.md) runs separately from these gates.
