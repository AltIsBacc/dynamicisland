"""Enforce the Java bridge rule: copied Java under next/ may shrink, never grow."""

import os
import sys
from pathlib import Path

SKIP_DIRS = {"build", ".gradle"}
BASELINE = Path("next") / "java-bridge-baseline.txt"


def java_files(root):
    root = Path(root)
    files = []
    for current, dirs, names in os.walk(root):
        dirs[:] = [name for name in dirs if name not in SKIP_DIRS]
        for name in names:
            if name.endswith(".java"):
                files.append(Path(current) / name)
    return sorted(files)


def count_lines(root):
    return sum(len(path.read_text(encoding="utf-8", errors="replace").splitlines())
               for path in java_files(root))


def read_baseline(path=BASELINE):
    return int(Path(path).read_text().strip())


def check(root, baseline):
    """Return (ok, actual, message)."""
    actual = count_lines(root)
    if actual > baseline:
        return False, actual, "Java bridge grew: %d lines, baseline is %d (+%d)" % (
            actual, baseline, actual - baseline)
    message = "Java bridge OK: %d lines, baseline %d" % (actual, baseline)
    if actual < baseline:
        message += " (lower %s to %d)" % (BASELINE, actual)
    return True, actual, message


def main(argv=None):
    baseline_path = Path(argv[1]) if argv and len(argv) > 1 else BASELINE
    try:
        baseline = read_baseline(baseline_path)
    except (OSError, ValueError) as error:
        print("cannot read Java bridge baseline %s: %s" % (baseline_path, error))
        return 1
    ok, _, message = check(Path("next"), baseline)
    print(message)
    return 0 if ok else 1


if __name__ == "__main__":
    sys.exit(main(sys.argv))
