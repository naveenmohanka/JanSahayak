#!/usr/bin/env python3
"""Keep Android Kotlin sources small for maintainability; not a performance benchmark."""
import argparse
from pathlib import Path


def too_long_files(root: Path, max_lines: int) -> list[tuple[str, int]]:
    violations = []
    for path in sorted((root / "app" / "src").rglob("*.kt")):
        with path.open(encoding="utf-8-sig") as source:
            count = sum(1 for _ in source)
        if count > max_lines:
            violations.append((path.relative_to(root).as_posix(), count))
    return violations


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--max-lines", type=int, default=250)
    args = parser.parse_args()
    root = Path(__file__).resolve().parent.parent
    violations = too_long_files(root, args.max_lines)
    if violations:
        for path, count in violations:
            print(f"TOO LONG ({count} > {args.max_lines}): {path}")
        return 1
    print(f"PASS: all Kotlin files under app/src contain at most {args.max_lines} lines")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
