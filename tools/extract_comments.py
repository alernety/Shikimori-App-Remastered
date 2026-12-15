#!/usr/bin/env python3
"""Extract every comment block from Kotlin/Java sources as JSON.

Usage: python tools/extract_comments.py [root]   (default root: app/src)
Prints JSON: {file: [{line, text}]}.

String-safe: string/char literals (including triple-quoted Kotlin strings)
are blanked before scanning, so URLs inside JSON fixtures are never
mistaken for comments. Vendored files are skipped (see VENDORED).
"""
import json
import os
import re
import sys

VENDORED = re.compile(
    r'(TouchImageView\.java|PlayerView\.java|/spinner/|RuntimeTypeAdapterFactory'
    r'|ViewStatePagerAdapter|FastBlur\.java|/infideap/|CustomSpinner\.java)')


def mask_strings(src):
    """Blank out string/char literals (keep newlines); leave comments intact."""
    out = []
    i, n = 0, len(src)
    while i < n:
        if src.startswith('"""', i) or src.startswith("'''", i):
            q = src[i:i + 3]
            j = src.find(q, i + 3)
            j = n if j < 0 else j + 3
            out.append(''.join(ch if ch == '\n' else ' ' for ch in src[i:j]))
            i = j
        elif src[i] in ('"', "'"):
            q = src[i]
            j = i + 1
            while j < n:
                if src[j] == '\\':
                    j += 2
                    continue
                if src[j] == q or src[j] == '\n':
                    j += 1
                    break
                j += 1
            out.append(' ' * (j - i))
            i = j
        elif src[i] == '\\':
            out.append(' ')
            i += 1
        else:
            out.append(src[i])
            i += 1
    return ''.join(out)


def comment_blocks(src):
    """Return [(line_number, text)] for every comment block."""
    masked = mask_strings(src)
    blocks = []
    i, n = 0, len(src)
    line = 1
    while i < n:
        if src[i] == '\n':
            line += 1
            i += 1
            continue
        if masked.startswith('//', i):
            j = src.find('\n', i)
            j = n if j < 0 else j
            blocks.append((line, src[i:j]))
            i = j
        elif masked.startswith('/*', i):
            j = src.find('*/', i + 2)
            j = n if j < 0 else j + 2
            blocks.append((line, src[i:j]))
            i = j
        else:
            i += 1
    return blocks


def extract(root='app/src'):
    per_file = {}
    for r, dirs, fs in os.walk(root):
        dirs[:] = [d for d in dirs if d != 'build']
        for fn in fs:
            if not fn.endswith(('.kt', '.java')):
                continue
            p = os.path.join(r, fn).replace(os.sep, '/')
            if VENDORED.search(p):
                continue
            src = open(p, encoding='utf-8', errors='replace').read()
            blocks = comment_blocks(src)
            if blocks:
                per_file[p] = [{'line': ln, 'text': t} for ln, t in blocks]
    return per_file


if __name__ == '__main__':
    root = sys.argv[1] if len(sys.argv) > 1 else 'app/src'
    data = extract(root)
    json.dump(data, sys.stdout, ensure_ascii=False)
