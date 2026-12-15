#!/usr/bin/env python3
"""Ratchet lint: comment lines in app/src must not exceed the .comment-ratchet baseline.

Comments are banned in this repo (see docs/adr/ and the /delete-comment skill).
The baseline records the debt accepted today; any increase fails.

Usage:
  python tools/lint_comments.py          # check against baseline
  python tools/lint_comments.py --init   # (re)set baseline to current count

Excluded from the count: vendored files (upstream code), license/copyright
and @author headers, and functional directives (//noinspection,
//region, //endregion).
"""
import os
import re
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from extract_comments import VENDORED, comment_blocks  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
DIRECTIVE = re.compile(r'^//\s*(region|endregion|noinspection)\b')
ATTR = re.compile(r'Copyright|Licensed under|@author')
BASELINE = os.path.join(ROOT, '.comment-ratchet')


def count_comments():
    total = 0
    for r, dirs, fs in os.walk(os.path.join(ROOT, 'app', 'src')):
        dirs[:] = [d for d in dirs if d != 'build']
        for fn in fs:
            if not fn.endswith(('.kt', '.java')):
                continue
            p = os.path.join(r, fn).replace(os.sep, '/')
            if VENDORED.search(p):
                continue
            src = open(p, encoding='utf-8', errors='replace').read()
            for _, text in comment_blocks(src):
                first = text.strip().splitlines()[0].strip() if text.strip() else ''
                if DIRECTIVE.match(first) or ATTR.search(text):
                    continue
                total += text.count('\n') + 1
    return total


def main():
    n = count_comments()
    if not os.path.exists(BASELINE):
        print(f"comment lines: {n}; no .comment-ratchet baseline. "
              f"Run 'python tools/lint_comments.py --init' to set one.", file=sys.stderr)
        return 1
    baseline = int(open(BASELINE).read().strip())
    if n > baseline:
        print(f"FAIL: {n} comment lines exceed the ratchet baseline ({baseline}, +{n - baseline}).\n"
              f"Comments are banned in this repo. Delete them, or move decision records\n"
              f"into docs/adr/ and update .comment-ratchet deliberately (--init).", file=sys.stderr)
        return 1
    if n < baseline:
        print(f"OK: {n} comment lines ({baseline - n} below baseline {baseline}). "
              f"Ratchet down: python tools/lint_comments.py --init")
    else:
        print(f"OK: {n} comment lines = baseline {baseline}")
    return 0


if __name__ == '__main__':
    if '--init' in sys.argv:
        open(BASELINE, 'w').write(str(count_comments()) + '\n')
        print(f"baseline set to {count_comments()}")
    sys.exit(main())
