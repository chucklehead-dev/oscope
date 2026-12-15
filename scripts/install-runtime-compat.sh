#!/usr/bin/env bash
# Isolated official artifacts; no global installation and no moving release URL.
set -euo pipefail
destination=${1:?usage: install-runtime-compat.sh absolute-destination}
[[ "$destination" == /* ]]
mkdir -p "$destination"
native_version=${CHDB_COMPAT_VERSION:-26.7.3}
case "$native_version" in
  26.7.3) native_sha=bc33260c32acf78eade2ac41a9115f38e00404651fa42e3bb4c419e4f011c031 ;;
  26.9.0) native_sha=c6398bcc71dc58d12fb81548540aacd5d8248830ec81cec537f51c114670543b ;;
  26.11.1) native_sha=210f34d85596f8580176bee4c58b688e05d9389d87eb51f4ff94ae08294c65a7 ;;
  *) echo "Unsupported comparison version" >&2; exit 64 ;;
esac
fetch_verified() {
  local url=$1 target=$2 checksum=$3
  if [[ ! -f "$target" ]]; then
    curl -fsSL --connect-timeout 15 --max-time 300 "$url" -o "$target.partial"
    mv "$target.partial" "$target"
  fi
  printf '%s  %s\n' "$checksum" "$target" | sha256sum -c -
}
fetch_verified \
  https://github.com/jolt-lang/jolt/releases/download/v0.8.34/jolt-v0.8.34-x86_64-linux.tar.gz \
  "$destination/jolt.tar.gz" \
  d486cdd8c87c4ad65851e437e2c18c8ee5decce156b5bc7b016882bc22484462
tar -xzf "$destination/jolt.tar.gz" -C "$destination"
fetch_verified \
  "https://github.com/chdb-io/chdb-core/releases/download/v$native_version/linux-x86_64-libchdb.tar.gz" \
  "$destination/chdb-$native_version.tar.gz" "$native_sha"
# Resolve exactly one library member before extraction.
member=$(tar -tzf "$destination/chdb-$native_version.tar.gz" | grep -E '(^|/)libchdb\.so$')
[[ $(printf '%s\n' "$member" | wc -l) == 1 ]]
tar -xOzf "$destination/chdb-$native_version.tar.gz" -- "$member" > "$destination/libchdb.so"
sha256sum "$destination/jolt-v0.8.34-x86_64-linux/jolt" "$destination/libchdb.so"
[[ $("$destination/jolt-v0.8.34-x86_64-linux/jolt" --version) == 'jolt v0.8.34' ]]
# Retain archives on failure. CI workspaces are ephemeral; local callers decide
# retention after the final test gate, never from an unconditional EXIT trap.
