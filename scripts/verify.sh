#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

GRADLE_EXTRA_ARGS="${GRADLE_EXTRA_ARGS:-}"

echo "==> [1/6] Assemble debug"
./gradlew assembleDebug --stacktrace $GRADLE_EXTRA_ARGS

echo "==> [2/6] Unit tests"
./gradlew testDebugUnitTest :core:model:test :core:dsp:test :core:calc:test :core:reference:test --stacktrace $GRADLE_EXTRA_ARGS

echo "==> [3/6] License check"
./gradlew :app:licensee --stacktrace $GRADLE_EXTRA_ARGS

echo "==> [4/6] Android Lint"
./gradlew lintDebug --stacktrace $GRADLE_EXTRA_ARGS

echo "==> [5/6] Static prohibited-term check"
PROHIBITED_PATTERN='ProGate|ProStatus|ProSource|ProAccess|PRE_RELEASE_UNLOCK|debugProOverride|FREE_SAVE_LIMIT|FREE_LIMITED|requiresPro|core:billing|FakeProGate|BillingConfig|BillingModule|ProCalcTabs|Phase[[:space:]]*[0-9]|PHASE5|Claude|Anthropic|ChatGPT|Copilot|Gemini|Co-Authored-By|/c/Program Files'

if grep -rnE \
  --exclude-dir=.git \
  --exclude-dir=.gradle \
  --exclude-dir=build \
  --exclude-dir=dist \
  --exclude=verify.sh \
  "$PROHIBITED_PATTERN" .; then
  echo "ERROR: Prohibited legacy/billing/phase/AI references found above." >&2
  exit 1
fi
echo "OK: No prohibited terms found."

echo "==> [6/6] Markdown relative link check"
python3 - << 'PYEOF'
import re
import sys
from pathlib import Path

root = Path(".")
link_re = re.compile(r'\[[^\]]*\]\(([^)]+)\)')
broken = []

for md in sorted(root.rglob("*.md")):
    if any(part in {".git", ".gradle", "build"} for part in md.parts):
        continue
    text = md.read_text(encoding="utf-8")
    for m in link_re.finditer(text):
        target = m.group(1).strip()
        if target.startswith(("http://", "https://", "mailto:", "#")):
            continue
        rel_path = target.split("#", 1)[0]
        if not rel_path:
            continue
        resolved = (md.parent / rel_path).resolve()
        if not resolved.exists():
            broken.append(f"{md}: broken link -> {target}")

if broken:
    for item in broken:
        print(f"ERROR: {item}", file=sys.stderr)
    sys.exit(1)

print("OK: All Markdown relative links are valid.")
PYEOF

echo "==> ALL CHECKS PASSED!"
