#!/usr/bin/env python3
"""Static design-token and dependency gate for Android UI (d:\\NEUQ_classroom\\android)."""

from __future__ import annotations

import argparse
import pathlib
import re
import sys

ROOT = pathlib.Path(__file__).resolve().parents[1]
GRADLE_FILE = ROOT / "app" / "build.gradle.kts"
SRC_DIR = ROOT / "app" / "src" / "main" / "java" / "com" / "yuruan" / "neuqassist"

FORBIDDEN_DEPS = (
    "material-icons-extended",
    "haze",
    "androidliquidglass",
    "renderscript",
)

LEGACY_THEME_TOKENS = (
    "TextPrimary",
    "TextSecondary",
    "TextTertiary",
    "CardBg",
    "PageBg",
    "SurfaceLight",
    "SurfaceGrey",
    "ErrorRed",
    "ErrorRedDeep",
    "WarnOrange",
    "WarnBg",
    "CampusSouthBg",
    "CampusSouthText",
    "CampusMainBg",
    "CampusMainText",
    "GridLineLight",
    "GridLineSolid",
    "FrameLine",
    "ScheduleTextPrimary",
    "ScheduleTextSecondary",
    "ScheduleTextTertiary",
    "ScheduleGridDashNormal",
    "ScheduleGridDashSolid",
    "SchedulePanelBg",
    "SchedulePanelShadow",
    "ScheduleOverlayTop",
    "ScheduleOverlayBottom",
    "GlassBorderTopLeft",
    "GlassBorderMid",
    "GlassBorderBottomRight",
    "GlassTopHighlight",
    "GlassFallbackSurface",
    "GlassShadowColor",
    "ScheduleRestBadge",
    "ScheduleWorkBadge",
    "SchedulePastBg",
    "SchedulePastBar",
    "SchedulePastText",
    "ScheduleFoldPillBg",
    "ScheduleBreakLine",
)

RAW_COLOR_RE = re.compile(r"\bColor\s*\(\s*0x[0-9A-Fa-f]+")
LEGACY_TOKEN_RE = re.compile(r"\b(" + "|".join(LEGACY_THEME_TOKENS) + r")\b")
SP_RE = re.compile(r"\b(\d+(?:\.\d+)?)\.sp\b")
NAMED_SP_RE = re.compile(r"\bAppFontSize\.([A-Za-z0-9_]+)\b")
ROUNDED_SHAPE_RE = re.compile(r"RoundedCornerShape\(([^)]*)\)")
DP_RE = re.compile(r"\b(\d+(?:\.\d+)?)\.dp\b")
NAMED_RAD_RE = re.compile(r"\bAppRadius\.([A-Za-z0-9_]+)\b")


def strip_line_comments(lines: list[str]) -> list[tuple[int, str, str]]:
    """Returns (line_no, raw_line, code_without_comments) stripping // and /* ... */."""
    result: list[tuple[int, str, str]] = []
    in_block = False
    for idx, raw in enumerate(lines, start=1):
        out: list[str] = []
        i = 0
        n = len(raw)
        in_str = False
        while i < n:
            ch = raw[i]
            nxt = raw[i + 1] if i + 1 < n else ""
            if in_block:
                if ch == "*" and nxt == "/":
                    in_block = False
                    i += 2
                else:
                    i += 1
                continue
            if not in_str and ch == "/" and nxt == "*":
                in_block = True
                i += 2
                continue
            if not in_str and ch == "/" and nxt == "/":
                break
            if ch == '"' and (i == 0 or raw[i - 1] != "\\"):
                in_str = not in_str
            out.append(ch)
            i += 1
        result.append((idx, raw, "".join(out)))
    return result


def check_gradle() -> list[str]:
    if not GRADLE_FILE.exists():
        return [f"Missing gradle file: {GRADLE_FILE}"]
    issues: list[str] = []
    lines = GRADLE_FILE.read_text(encoding="utf-8").splitlines()
    for line_no, _raw, code in strip_line_comments(lines):
        low = code.lower()
        for dep in FORBIDDEN_DEPS:
            if dep in low:
                issues.append(f"app/build.gradle.kts:{line_no} contains forbidden dep '{dep}'")
    return issues


def scan_kotlin() -> dict:
    raw_color_hits: list[str] = []
    legacy_token_hits: list[str] = []
    sp_values: dict[str, set[str]] = {}
    named_sp_values: set[str] = set()
    radii_values: dict[str, set[str]] = {}
    named_radii_values: set[str] = set()

    for path in sorted(SRC_DIR.rglob("*.kt")):
        rel = path.relative_to(ROOT).as_posix()
        in_theme = "/ui/theme/" in rel
        is_grid = path.name == "CourseGridView.kt"
        lines = path.read_text(encoding="utf-8").splitlines()
        for line_no, raw, code in strip_line_comments(lines):
            if not code.strip():
                continue
            if not in_theme:
                if "// token-exempt:" not in raw:
                    for m in RAW_COLOR_RE.finditer(code):
                        raw_color_hits.append(f"{rel}:{line_no}: {m.group(0)}")
                for m in LEGACY_TOKEN_RE.finditer(code):
                    legacy_token_hits.append(f"{rel}:{line_no}: {m.group(1)}")
                if not is_grid:
                    for m in SP_RE.finditer(code):
                        val = m.group(1)
                        sp_values.setdefault(val, set()).add(f"{rel}:{line_no}")
                    for m in NAMED_SP_RE.finditer(code):
                        named_sp_values.add(m.group(1))
                    for sm in ROUNDED_SHAPE_RE.finditer(code):
                        for dm in DP_RE.finditer(sm.group(1)):
                            val = dm.group(1)
                            radii_values.setdefault(val, set()).add(f"{rel}:{line_no}")
                        for nm in NAMED_RAD_RE.finditer(sm.group(1)):
                            named_radii_values.add(nm.group(1))

    return {
        "raw_color_hits": raw_color_hits,
        "legacy_token_hits": legacy_token_hits,
        "sp_values": sp_values,
        "named_sp_values": named_sp_values,
        "radii_values": radii_values,
        "named_radii_values": named_radii_values,
    }


def main() -> int:
    parser = argparse.ArgumentParser(description="Check Android UI design token compliance.")
    parser.add_argument("--max-raw-colors", type=int, default=8)
    parser.add_argument("--max-legacy-tokens", type=int, default=0)
    parser.add_argument("--max-font-sizes", type=int, default=8)
    parser.add_argument("--max-radii", type=int, default=6)
    parser.add_argument("--verbose", action="store_true")
    args = parser.parse_args()

    gradle_issues = check_gradle()
    stats = scan_kotlin()

    raw_count = len(stats["raw_color_hits"])
    legacy_count = len(stats["legacy_token_hits"])
    sp_count = len(stats["sp_values"]) + len(stats["named_sp_values"])
    radii_count = len(stats["radii_values"]) + len(stats["named_radii_values"])

    print(
        "Android Token Gate: "
        f"gradle_issues={len(gradle_issues)}, "
        f"raw_colors={raw_count}/{args.max_raw_colors}, "
        f"legacy_tokens={legacy_count}/{args.max_legacy_tokens}, "
        f"non_grid_sp={sp_count}/{args.max_font_sizes} "
        f"(raw={sorted(stats['sp_values'].keys())}, tokens={sorted(stats['named_sp_values'])}), "
        f"non_grid_radii={radii_count}/{args.max_radii} "
        f"(raw={sorted(stats['radii_values'].keys())}, tokens={sorted(stats['named_radii_values'])})"
    )

    if args.verbose or gradle_issues or raw_count > args.max_raw_colors or legacy_count > args.max_legacy_tokens:
        for item in gradle_issues:
            print(f"  [GRADLE] {item}")
        for item in stats["raw_color_hits"]:
            print(f"  [RAW_COLOR] {item}")
        for item in stats["legacy_token_hits"]:
            print(f"  [LEGACY] {item}")

    failed = bool(gradle_issues) or (
        raw_count > args.max_raw_colors
        or legacy_count > args.max_legacy_tokens
        or sp_count > args.max_font_sizes
        or radii_count > args.max_radii
    )
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main())
