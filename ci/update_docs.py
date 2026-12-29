"""Rebuild the two source maps from public Git trees without checking out app code."""
import argparse
import json
import os
import re
from collections import defaultdict
from pathlib import Path
from urllib.parse import quote
from urllib.request import Request, urlopen

ROOT = Path(__file__).resolve().parents[1]
REPO = "naveenmohanka/JanSahayak"
WEB = f"https://github.com/{REPO}"
ANDROID = {
    "Civic": "feature/android-civic-ui-refresh",
    "Mitra": "feature/mitra-ui-polish",
    "Motion": "feature/android-mitra-motion",
    "Release": "release/v1.0.0",
    "About": "feature/android-about-developer-credits",
}
BACKEND = "jan-sahayak-backend"
PACKAGE = "app/src/main/java/com/kiit/jansahayak/"
START = "<!-- android-map:start -->"
END = "<!-- android-map:end -->"


def api(path):
    headers = {"Accept": "application/vnd.github+json", "User-Agent": "JanSahayak-docs"}
    if token := os.getenv("GITHUB_TOKEN"):
        headers["Authorization"] = f"Bearer {token}"
    with urlopen(Request(f"https://api.github.com/repos/{REPO}/{path}", headers=headers),
                 timeout=30) as response:
        return json.load(response)


def snapshot(branch):
    revision = api("branches/" + quote(branch))["commit"]["sha"]
    tree = api(f"git/trees/{revision}?recursive=1")
    if tree["truncated"] or not re.fullmatch("[a-f0-9]{40}", revision):
        raise ValueError(f"Incomplete snapshot for {branch}")
    files = {entry["path"]: entry["sha"] for entry in tree["tree"] if entry["type"] == "blob"}
    if not files:
        raise ValueError(f"No files in {branch}")
    return revision, files


def section(path):
    if path.startswith(PACKAGE):
        parts = path[len(PACKAGE):].split("/")
        if len(parts) == 1:
            return "App entry points"
        return " / ".join(parts[:min(2, len(parts) - 1)])
    for prefix, name in (
        ("app/src/main/res/", "Resources"),
        ("app/src/androidTest/", "Android device tests"),
        ("app/src/test/", "JVM tests and fixtures"),
        ("app/src/", "Manifests and keep rules"),
        ("app/schemas/", "Room schema history"),
        (".github/", "GitHub Actions"),
        ("ci/", "Checks"),
        ("docs/", "Documentation"),
    ):
        if path.startswith(prefix):
            return name
    return "Build, wrapper and project files"


def code(value):
    if any(c in value for c in "\r\n`|<>"):
        raise ValueError(f"Review Markdown formatting for {value!r}")
    return f"`{value}`"


def inventory(snapshots, android):
    paths = sorted(set().union(*(set(files) for _, files in snapshots.values())))
    groups = defaultdict(list)
    for path in paths:
        if android:
            name = section(path)
        else:
            parts = path.split("/")
            name = "/".join(parts[:2]) if parts[0] == "app" and len(parts) > 2 else (
                parts[0] if len(parts) > 1 else "Entry point and configuration")
        groups[name].append(path)
    lines = [f"**{len(paths)} distinct paths** in {len(groups)} groups. " +
             (f"Includes {sum(p.endswith('.kt') for p in paths)} Kotlin files across the indexed Android branches."
              if android else "Includes source code, scripts, data, migrations, workflows and tests."), ""]
    if android:
        lines.extend(["| Key | Branch history | Indexed revision | Files |", "|---|---|---|---:|"])
        for key, (revision, files) in snapshots.items():
            lines.append(f"| {key} | [{code(ANDROID[key])}]({WEB}/commits/{ANDROID[key]}) | "
                         f"[{revision[:8]}]({WEB}/tree/{revision}) | {len(files)} |")
        lines.extend(["", "Expand a group to browse the files. **All** means the same file content across "
                      "every snapshot. Separate links open different versions. A missing branch label "
                      "means the path is absent there. Paths under the app package start at "
                      f"{code(PACKAGE)}. Other paths start at the project root.", ""])
    for name, members in sorted(groups.items()):
        unit = "file" if len(members) == 1 else "files"
        lines.extend(["<details>", f"<summary><strong>{name}</strong> · {len(members)} {unit}</summary>", "",
                      "| File | Source |", "|---|---|"])
        for path in members:
            variants = {}
            for label, (sha, files) in snapshots.items():
                if path in files:
                    variants.setdefault(files[path], (sha, []))[1].append(label)
            links = []
            for sha, labels in variants.values():
                key = "All" if android and len(labels) == len(snapshots) else " / ".join(labels)
                links.append(f"[{key}]({WEB}/blob/{sha}/{quote(path)})")
            lines.append(f"| {code(path.removeprefix(PACKAGE) if android else path)} | {' · '.join(links)} |")
        lines.extend(["", "</details>", ""])
    return "\n".join(lines).strip()


def build(readme, android, backend):
    if readme.count(START) != 1 or readme.count(END) != 1 or readme.index(END) < readme.index(START):
        raise ValueError("Expected exactly one Android source map in README.md")
    before = readme.split(START)[0]
    after = readme.split(END)[1]
    updated = before + START + "\n\n" + inventory(android, True) + "\n\n" + END + after
    revision, files = backend
    index = ("# Backend source index\n\n"
             f"[Engine walkthrough](../README.md#scheme-engine) · [Backend history]({WEB}/commits/{BACKEND}) · "
             f"[Snapshot {revision[:8]}]({WEB}/tree/{revision})\n\n"
             "This index follows the backend development branch. The scheduled worker uses the revision "
             "pinned in [its workflow](../.github/workflows/autonomous-catalogue.yml). "
             "Run `python ci/update_docs.py` on `main` to refresh both indexes.\n\n"
             + inventory({"Open": (revision, files)}, False) + "\n")
    return {"README.md": updated, "docs/backend-files.md": index}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true", help="Report stale snapshots without writing files")
    args = parser.parse_args()
    android = {label: snapshot(branch) for label, branch in ANDROID.items()}
    current = (ROOT / "README.md").read_text(encoding="utf-8")
    changed = []
    for filename, content in build(current, android, snapshot(BACKEND)).items():
        path = ROOT / filename
        if path.exists() and path.read_text(encoding="utf-8") == content:
            continue
        changed.append(filename)
        if not args.check:
            path.write_text(content, encoding="utf-8", newline="\n")
    if args.check and changed:
        raise SystemExit("Refresh " + ", ".join(changed) + " with python ci/update_docs.py")
    print("Updated " + ", ".join(changed) if changed else "Source indexes are current.")


if __name__ == "__main__":
    main()
