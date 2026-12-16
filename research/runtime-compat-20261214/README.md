# Published driver qualification · 2026-12-14

See the [server retirement trial](server-retirement.md) for the Plumeria and ring-chez results.

The [December 15 qualification](drivers-published.md) covers the current published driver.

See the [subsequent published DB qualification](db-published.md) for the new DB pin and native fixture isolation.

[Driver PR 304](https://github.com/chucklehead-dev/jolt-chdb/pull/304) merged with 20 successful checks. Root, embedded and minimal app classpaths each selected one driver at `2b340febd5b700f2ed50d388c61dd1cdf32917e7` from Git. The writer uses the fixture's ordinary profile. No local driver checkout or local dependency substitution was used. The fixture references this repository's embedded profile by design.

See the [published run receipts](published.edn), [fork decisions](forks.md) and [provider inventory](providers.tsv). The [baseline](receipt.edn) and [intermediate results](upgrade.edn) predate publication.

| Linux x86-64 gate | Result |
| --- | --- |
| Stock Jolt 0.8.34 headless | 364 tests and 3,565 assertions passed on rerun |
| UI on stock 0.8.34 and floor 0.8.6 | 282 tests and 2,413 assertions passed on each |
| Hegel 0.9.2 with libhegel 0.53.2 | 6 tests, 34 assertions, 60 valid swarm cases with a 20-step budget |
| Typed sockets and restart | 5 tests, 158 assertions |
| Durable | 131 tests, 1,719 assertions plus 6 isolated native fixtures with 86 assertions |
| Native UI adapter and time fixture controls | 11 tests, 58 assertions |
| Chromium | 7 passed |
| Upstream HTTP and JSON together | 364 headless and 282 UI tests passed |
| Embedded writer, independent reader and later-generation mutant | Passed on both default and upstream HTTP |

The first aggregate saw a native connect error 2 on loopback. The full rerun and ten consecutive HTTP executor suites passed. The cause remains open. Early socket and Durable runs reproduced an old FFI signature in isolated children. The compatibility flag now selects the same published networking revision for these children. The successful Durable run included real storage tests. S3, woven recovery, GTK packaging, hosted oscope CI and performance remain outside these results.

## Reproduction

Set `JOLT_BIN` to the absolute stock 0.8.34 executable and `JOLT_CHDB_LIB` to verified libchdb 26.7.3. The embedded exporter rejects 26.9.0. Use separate writable `HEGEL_CACHE_DIR` and `JOLT_CACHE_DIR` directories and a private `RUNNER_TEMP` directory. Run from oscope.

```sh
C=/home/chuck/ai-src/tools/jolt-with-chez-10.4.1
export OSCOPE_TEST_RUNTIME_COMPAT=1 JOLT_TEST_CHILD_EXECUTABLE="$JOLT_BIN"
"$C" "$JOLT_BIN" -Srepro -A:runtime-compat:test-headless -m hegel.install
HEGEL_SEED=18446744073709551615 "$C" "$JOLT_BIN" -Srepro -A:runtime-compat:test-headless -m oscope.runtime-compat-test
"$C" "$JOLT_BIN" -Srepro -M:runtime-compat:test-headless
"$C" "$JOLT_BIN" -Srepro -M:runtime-compat:test
"$C" "$JOLT_BIN" -Srepro -M:runtime-compat:test-typed-socket
"$C" timeout -k 5s 415s "$JOLT_BIN" -Srepro -M:runtime-compat:test-durable
JOLT_WRAPPER="$C env PATH=$(dirname "$JOLT_BIN"):/usr/bin:/bin" npm run test:browser
for suite in test test-headless; do
  "$C" "$JOLT_BIN" -Srepro \
    -Sdeps '{:mvn/repos {"central" {:url "https://repo.maven.apache.org/maven2/"}}}' \
    "-M:runtime-compat:upstream-json:upstream-http-client:$suite"
done
for http in 0 1; do
  OSCOPE_TEST_UPSTREAM_HTTP=$http OSCOPE_EMBEDDED_NATIVE_RECEIPT="$RUNNER_TEMP/embedded-$http.edn" \
    "$C" bash test/run_embedded_native_profile.sh
done
```

The combined comparison selects Maven data.json 2.5.2 and jolt-lang/http-client 7e522ac in the parent. Ordinary dependency controls and the minimal writer deliberately start fresh processes with their own manifests. The separate embedded comparison switches both HTTP coordinates while keeping embedded JSON fixed. It checks one stalled POST, cancellation within 3.5 seconds, a successful local export and generation identity after shutdown.

The Hegel swarm updates and removes file, environment and CLI layers. It checks precedence, leaf provenance and serialization against an independent model. Fixed histories cover defaults, boundary ports and removal. Mutation controls reject incorrect provenance and ignored higher-priority values.
