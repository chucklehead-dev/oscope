# Published DB fork qualification

[DB fork PR 9](https://github.com/casselc/db/pull/9) merged as
`3f724e7e1119161a44a70a47f0d9a0f3f365f704`. The root, embedded profile
and minimal app each selected that commit in one DB source directory.
All three resolved published jolt-chdb `2b340feb`. The direct DB pin takes
precedence over the older transitive pin. No local substitution for either
library was used. The minimal app still references its own embedded profile.

Linux amd64, stock Jolt 0.8.34, Chez 10.4.1 and libchdb 26.7.3.
The runtime-compat alias selects the published networking dependency.
Use the [driver qualification commands](README.md#reproduction) and the
following additional suites with the same environment.

```sh
"$C" "$JOLT_BIN" -Srepro -M:runtime-compat:test-embedded-profile
"$C" "$JOLT_BIN" -Srepro -M:runtime-compat:test-chdb
```

| Gate | Passed |
|---|---|
| Headless | 364 tests, 3,565 assertions |
| UI | 282 tests, 2,413 assertions on each of 0.8.34 and 0.8.6 |
| Hegel | 6 tests, 34 assertions including 60 configuration histories |
| Embedded profile | 20 tests, 532 assertions |
| Native chDB | 16 fixtures, 243 assertions |
| Typed socket | 5 fixtures, 158 assertions |
| Durable | 131 tests, 1,719 assertions and 6 native fixtures with 86 assertions |
| Independent clickhouse-local reader | 1 test, 2 assertions |
| Chromium | 7 tests |
| Minimal native app | Writer, reader and generation mismatch control passed |

The initial single-process chDB suite produced nine failures from retained
rows and three errors from changing a process-owned storage path. A fresh
process per discovered test eliminated these failures without changing
assertions or application behavior. The cost is a Jolt startup per fixture.
Each child must exit successfully and report one matching result with at
least one passing assertion. The test harness uses the existing child
timeout and settlement logic.

The receipts are under the workspace artifact directory
`jolt-0834-compat-20261214/db-retirement/published9`. Hosted oscope CI,
external object storage and GTK packaging were outside this qualification.
