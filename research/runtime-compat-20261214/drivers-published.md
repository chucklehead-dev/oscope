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

The 0.8.34 UI and HTTP job installs the GTK 4 runtime and compiles the test
namespaces in a separate process before opening the loopback listener.
On two hosted runs and locally, the cold compilation path reported
`jolt.net wake-read` with native error 2 and the listener refused the export.
Resolving `jolt.ffi/errno` ahead of time alone did not help. The same 53
assertions passed locally with the compiled namespaces. This gate tests a
fresh process with a populated compilation cache. Cold-cache startup remains
an open networking issue for promotion. No socket error is suppressed or
retried, and the production runtime selection is unchanged.

Two source-built 0.8.6 jobs also set Git's local abbreviation length to
eight. The default grew to nine on the hosted checkouts. The source SHAs,
expected version strings and exact equality checks remain unchanged.
