#!/usr/bin/env python3
"""Maintenance tool for the keystoneqa-guard wiki. See wiki/AGENTS.md.

Commands:
  status                 raw sources that are new, changed or deleted since their last stamp
  stamp [paths...]       record the current content of sources (all in scope when none) in sources.lock
  lint [--strict]        check front matter, links, anchors, index, orphans and stale pages
  search <words...>      rank wiki pages by the words
"""

from __future__ import annotations

import hashlib
import math
import re
import sys
from collections import Counter
from pathlib import Path

WIKI = Path(__file__).resolve().parents[1]
ROOT = WIKI.parent
LOCK = WIKI / "sources.lock"

# Raw sources: everything the wiki is compiled from. Paths are relative to the repository root.
SCOPE = [
    "README.md",
    "CHANGELOG.md",
    "PLANS.md",
    "CONTRIBUTING.md",
    "SECURITY.md",
    "CODE_OF_CONDUCT.md",
    "NOTICE",
    "pom.xml",
    "docs/**/*.md",
    "src/main/**/*",
    "src/it/**/*",
    ".github/**/*",
]
SKIP_PARTS = {"target", ".idea", ".git"}
SKIP_SUFFIXES = {".png", ".jpg", ".jpeg", ".gif", ".ico", ".jar", ".class"}

TYPES = {
    "sources": "source",
    "entities": "entity",
    "concepts": "concept",
    "decisions": "decision",
    "gotchas": "gotcha",
    "questions": "question",
}
SPECIAL = {"index.md", "log.md", "AGENTS.md", "README.md"}
FIELDS = ("title", "type", "summary", "sources", "updated")

LINK = re.compile(r"(?<!!)\[([^\]]*)\]\(([^)\s]+)(?:\s+\"[^\"]*\")?\)")
IMAGE = re.compile(r"!\[[^\]]*\]\(([^)\s]+)\)")
FENCE = re.compile(r"^(```|~~~).*?^\1[^\n]*$", re.S | re.M)
INLINE_CODE = re.compile(r"`[^`\n]*`")
HEADING = re.compile(r"^(#{1,6})\s+(.+?)\s*#*\s*$", re.M)
DATE = re.compile(r"^\d{4}-\d{2}-\d{2}$")


# ---------------------------------------------------------------- sources


def in_scope() -> dict[str, Path]:
    files: dict[str, Path] = {}
    for pattern in SCOPE:
        for path in ROOT.glob(pattern):
            if not path.is_file() or path.suffix.lower() in SKIP_SUFFIXES:
                continue
            rel = path.relative_to(ROOT)
            if SKIP_PARTS.intersection(rel.parts):
                continue
            files[rel.as_posix()] = path
    return dict(sorted(files.items()))


def digest(path: Path) -> str:
    # Line endings are normalised so that a Windows and a Linux checkout give the same hash.
    data = path.read_bytes().replace(b"\r\n", b"\n")
    return hashlib.sha256(data).hexdigest()[:16]


def read_lock() -> dict[str, str]:
    if not LOCK.exists():
        return {}
    lock = {}
    for line in LOCK.read_text(encoding="utf-8").splitlines():
        if line and not line.startswith("#"):
            value, _, rel = line.partition("  ")
            lock[rel] = value
    return lock


def write_lock(lock: dict[str, str]) -> None:
    lines = [
        "# Content hashes of the raw sources at their last ingest. Managed by: python wiki/tools/wiki.py stamp",
        *(f"{lock[rel]}  {rel}" for rel in sorted(lock)),
    ]
    LOCK.write_text("\n".join(lines) + "\n", encoding="utf-8", newline="\n")


def changes() -> tuple[list[str], list[str], list[str]]:
    lock = read_lock()
    files = in_scope()
    new = [rel for rel in files if rel not in lock]
    changed = [rel for rel, path in files.items() if rel in lock and lock[rel] != digest(path)]
    deleted = [rel for rel in lock if rel not in files]
    return new, changed, deleted


def status(_: list[str]) -> int:
    new, changed, deleted = changes()
    for label, items in (("new", new), ("changed", changed), ("deleted", deleted)):
        for rel in items:
            print(f"{label:8} {rel}")
    if not (new or changed or deleted):
        print("All raw sources are ingested.")
    else:
        print(f"\n{len(new)} new, {len(changed)} changed, {len(deleted)} deleted. Ingest them, then stamp.")
    return 0


def stamp(args: list[str]) -> int:
    files = in_scope()
    lock = read_lock()
    count = 0
    if not args:
        lock = {rel: digest(path) for rel, path in files.items()}
        count = len(lock)
    else:
        for arg in args:
            prefix = Path(arg).as_posix().rstrip("/")
            matched = [rel for rel in files if rel == prefix or rel.startswith(prefix + "/")]
            gone = [rel for rel in lock if (rel == prefix or rel.startswith(prefix + "/")) and rel not in files]
            if not matched and not gone:
                print(f"Not a raw source in scope: {arg}", file=sys.stderr)
                return 2
            for rel in matched:
                lock[rel] = digest(files[rel])
            count += len(matched)
            for rel in gone:
                del lock[rel]
    write_lock(lock)
    print(f"Stamped {count} sources; {len(lock)} in sources.lock.")
    return 0


# ---------------------------------------------------------------- pages


class Page:
    def __init__(self, path: Path):
        self.path = path
        self.rel = path.relative_to(WIKI).as_posix()
        self.text = path.read_text(encoding="utf-8")
        self.meta, self.body, self.meta_error = parse_front_matter(self.text)

    @property
    def special(self) -> bool:
        return self.rel in SPECIAL

    def title(self) -> str:
        return str(self.meta.get("title", self.path.stem))

    def summary(self) -> str:
        return str(self.meta.get("summary", ""))


def parse_front_matter(text: str) -> tuple[dict, str, str | None]:
    """Parses the small YAML subset the wiki uses: scalars, [] and block lists of scalars."""
    if not text.startswith("---\n"):
        return {}, text, "no front matter"
    end = text.find("\n---\n", 4)
    if end < 0:
        return {}, text, "front matter is not closed with ---"
    meta: dict = {}
    key = None
    for number, line in enumerate(text[4:end].splitlines(), start=2):
        stripped = line.split(" #", 1)[0].rstrip()
        if not stripped.strip():
            continue
        if stripped.startswith("  - ") and key is not None and isinstance(meta.get(key), list):
            meta[key].append(unquote(stripped[4:].strip()))
            continue
        match = re.match(r"^([a-z_]+):\s*(.*)$", stripped)
        if not match:
            return meta, text[end + 5 :], f"front matter line {number} is not 'key: value' or '  - item'"
        key, value = match.group(1), match.group(2).strip()
        meta[key] = [] if value in ("", "[]") else unquote(value)
    return meta, text[end + 5 :], None


def unquote(value: str) -> str:
    if len(value) >= 2 and value[0] == value[-1] and value[0] in "\"'":
        return value[1:-1]
    return value


def strip_code(text: str) -> str:
    return INLINE_CODE.sub("", FENCE.sub("", text))


def slug(heading: str) -> str:
    heading = re.sub(r"<[^>]+>", "", heading)
    heading = re.sub(r"\[([^\]]*)\]\([^)]*\)", r"\1", heading)
    heading = heading.replace("`", "").strip().lower()
    heading = re.sub(r"[^\w\- ]", "", heading)
    return heading.replace(" ", "-")


_anchors: dict[Path, set[str]] = {}


def anchors(path: Path) -> set[str]:
    if path not in _anchors:
        text = FENCE.sub("", path.read_text(encoding="utf-8"))
        seen: Counter = Counter()
        found = set()
        for match in HEADING.finditer(text):
            base = slug(match.group(2))
            found.add(base if seen[base] == 0 else f"{base}-{seen[base]}")
            seen[base] += 1
        _anchors[path] = found
    return _anchors[path]


def load_pages() -> list[Page]:
    return [Page(p) for p in sorted(WIKI.rglob("*.md")) if "tools" not in p.relative_to(WIKI).parts]


# ---------------------------------------------------------------- lint


def lint(args: list[str]) -> int:
    strict = "--strict" in args
    errors: list[str] = []
    warnings: list[str] = []
    pages = load_pages()
    by_path = {p.path.resolve(): p for p in pages}
    inbound: Counter = Counter()
    indexed: set[Path] = set()
    lock = read_lock()
    files = in_scope()

    for page in pages:
        where = f"wiki/{page.rel}"
        if not page.special:
            check_meta(page, where, errors)
        body = strip_code(page.body)
        if "[[" in body:
            errors.append(f"{where}: [[wikilinks]] do not render on GitHub; use relative Markdown links")
        for target in [m.group(2) for m in LINK.finditer(body)] + IMAGE.findall(body):
            if re.match(r"^[a-z][a-z0-9+.-]*:", target, re.I):
                continue
            file_part, _, anchor = target.partition("#")
            resolved = (page.path.parent / file_part).resolve() if file_part else page.path.resolve()
            if not resolved.exists():
                errors.append(f"{where}: broken link {target}")
                continue
            if anchor and resolved.suffix == ".md" and anchor not in anchors(resolved):
                errors.append(f"{where}: no heading for anchor #{anchor} in {rel_to_root(resolved)}")
            if resolved in by_path and resolved != page.path.resolve():
                if page.rel == "index.md":
                    indexed.add(resolved)
                elif page.rel != "log.md":
                    inbound[resolved] += 1

        stale = []
        for source in page.meta.get("sources", []) if isinstance(page.meta.get("sources"), list) else []:
            prefix = source.rstrip("/")
            for rel, path in files.items():
                if (rel == prefix or rel.startswith(prefix + "/")) and lock.get(rel) != digest(path):
                    stale.append(rel)
        if stale:
            shown = ", ".join(stale[:3]) + (f" and {len(stale) - 3} more" if len(stale) > 3 else "")
            (errors if strict else warnings).append(f"{where}: sources changed since the last stamp: {shown}")

    for page in pages:
        if page.special:
            continue
        if page.path.resolve() not in indexed:
            errors.append(f"wiki/{page.rel}: not listed in index.md")
        if page.rel != "overview.md" and inbound[page.path.resolve()] == 0:
            warnings.append(f"wiki/{page.rel}: orphan, no page other than the index links to it")

    for message in warnings:
        print(f"warning  {message}")
    for message in errors:
        print(f"error    {message}")
    new, changed, deleted = changes()
    print(
        f"\n{len(pages)} pages, {len(errors)} errors, {len(warnings)} warnings. "
        f"Raw sources: {len(new)} new, {len(changed)} changed, {len(deleted)} deleted since the last stamp."
    )
    return 1 if errors else 0


def check_meta(page: Page, where: str, errors: list[str]) -> None:
    if page.meta_error:
        errors.append(f"{where}: {page.meta_error}")
        return
    for field in FIELDS:
        if field not in page.meta:
            errors.append(f"{where}: front matter lacks '{field}'")
    folder = page.rel.split("/")[0] if "/" in page.rel else None
    expected = "overview" if page.rel == "overview.md" else TYPES.get(folder or "")
    if expected is None:
        errors.append(f"{where}: pages belong in one of {', '.join(TYPES)}")
    elif page.meta.get("type") != expected:
        errors.append(f"{where}: type is '{page.meta.get('type')}', expected '{expected}'")
    if "updated" in page.meta and not DATE.match(str(page.meta["updated"])):
        errors.append(f"{where}: updated must be YYYY-MM-DD")
    sources = page.meta.get("sources")
    if "sources" in page.meta and not isinstance(sources, list):
        errors.append(f"{where}: sources must be a list")
    for source in sources if isinstance(sources, list) else []:
        if not (ROOT / source).exists():
            errors.append(f"{where}: source does not exist: {source}")
    match = re.search(r"^# (.+)$", page.body, re.M)
    if not match:
        errors.append(f"{where}: no '# Title' heading")
    elif match.group(1).strip() != page.title():
        errors.append(f"{where}: heading '{match.group(1).strip()}' differs from title '{page.title()}'")
    if re.match(r"^[a-z0-9-]+\.md$", page.path.name) is None:
        errors.append(f"{where}: file names are lower-case kebab-case")


def rel_to_root(path: Path) -> str:
    try:
        return path.relative_to(ROOT).as_posix()
    except ValueError:
        return str(path)


# ---------------------------------------------------------------- search


def words(text: str) -> list[str]:
    return re.findall(r"[a-z0-9]+", text.lower())


def search(args: list[str]) -> int:
    terms = words(" ".join(args))
    if not terms:
        print("Usage: wiki.py search <words...>", file=sys.stderr)
        return 2
    pages = [p for p in load_pages() if p.rel not in ("AGENTS.md", "log.md", "README.md")]
    bags = {p.rel: Counter(words(p.body)) for p in pages}
    df = Counter(t for bag in bags.values() for t in set(bag) if t in terms)
    results = []
    for page in pages:
        title, summary, bag = Counter(words(page.title())), Counter(words(page.summary())), bags[page.rel]
        length = sum(bag.values()) or 1
        score = 0.0
        for term in terms:
            idf = math.log(1 + len(pages) / (1 + df[term]))
            tf = bag[term] / (bag[term] + 1.2 * (0.25 + 0.75 * length / 400))
            score += idf * (tf + 2.0 * title[term] + 1.0 * summary[term])
        if score > 0:
            results.append((score, page))
    for score, page in sorted(results, key=lambda r: -r[0])[:10]:
        print(f"{score:5.2f}  wiki/{page.rel}  {page.summary()}")
    if not results:
        print("No page matches.")
    return 0


COMMANDS = {"status": status, "stamp": stamp, "lint": lint, "search": search}


def main(argv: list[str]) -> int:
    if not argv or argv[0] not in COMMANDS:
        print(__doc__.strip())
        return 2
    return COMMANDS[argv[0]](argv[1:])


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
