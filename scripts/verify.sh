#!/usr/bin/env bash
# The whole local verification: the 200-line cap, the tests and the 100% coverage gate (CLAUDE.md rules 1, 4, 5).
# Run by the pre-push hook and by scripts/suite.sh, the merge gate.
set -euo pipefail
cd "$(git rev-parse --show-toplevel)"
# shellcheck source=/dev/null
source .githooks/env.sh

echo "verify: checking file lengths (<= 200)"
./scripts/check-file-length.sh

echo "verify: running tests + 100% coverage gate"
./gradlew --quiet test koverVerify </dev/null
