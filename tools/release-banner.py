#!/usr/bin/env python3
"""Draws the banner of a release of Quven Glass, in the language of the header drawing.

The banner is a strip of 1280 by 220 units made like ``docs/assets/header.svg``: the colour bars of a television test
card under two black rules, a frosted capsule of glass holding the version in Bricolage Grotesque ExtraBold, a second
capsule with the name of the library and the date, and a lens that shows the bars under it a quarter larger. Every glyph
is outlined to a path while the file is made, so the SVG holds no font and shows the same everywhere. The output is
deterministic: the same version and date give the same bytes.

The font is read from the machine and never committed. It is found by the environment variable ``QVG_FONT_BRICOLAGE``
(a path to a variable Bricolage Grotesque, any container fontTools opens), then by its file name in the folders of the
system fonts.

Usage::

    python tools/release-banner.py --version 2.36.0 --date 2026-12-28

The banner is written to ``docs/assets/releases/v<version>.svg``. It requires ``fontTools`` (``pip install fonttools brotli``).
"""

from __future__ import annotations

import argparse
import os
import re
import sys
from pathlib import Path

from fontTools.pens.boundsPen import BoundsPen
from fontTools.pens.svgPathPen import SVGPathPen
from fontTools.pens.transformPen import TransformPen
from fontTools.ttLib import TTFont
from fontTools.varLib import instancer

WIDTH = 1280
HEIGHT = 220
BARS = ("#d8d8d8", "#c0c000", "#00c0c0", "#00c000", "#c000c0", "#c00000", "#0000c0", "#101010")
RULES = (26, 186)
RULE_HEIGHT = 8
CAPSULE_TOP = 46
CAPSULE_HEIGHT = HEIGHT - 2 * CAPSULE_TOP
VERSION_LEFT = 46
VERSION_PADDING = 48
VERSION_SIZE = 96
LENS_SIZE = CAPSULE_HEIGHT
# The lens stands astride the edge of the last two bars, which it shows enlarged.
LENS_LEFT = WIDTH // len(BARS) * (len(BARS) - 1) - LENS_SIZE // 2
LENS_ZOOM = 1.25
NAME_GAP = 40
NAME_HEIGHT = 72
NAME_SIZE = 34
NAME_PADDING = 36
NAME = "Quven Glass"

FONT_FILES = ("BricolageGrotesque[opsz,wdth,wght].ttf", "BricolageGrotesque-VariableFont_opsz,wdth,wght.ttf")
FONT_DIRECTORIES = (
    Path(os.environ.get("WINDIR", "C:/Windows")) / "Fonts",
    Path.home() / "AppData/Local/Microsoft/Windows/Fonts",
    Path.home() / ".fonts",
    Path("/usr/share/fonts"),
    Path("/Library/Fonts"),
    Path.home() / "Library/Fonts",
)


def find_font() -> Path:
    """Finds the variable font by the environment variable, then by file name in the folders of the system fonts."""
    given = os.environ.get("QVG_FONT_BRICOLAGE")
    if given:
        path = Path(given)
        if not path.is_file():
            raise SystemExit(f"QVG_FONT_BRICOLAGE names a file that does not exist: {path}")
        return path
    for directory in FONT_DIRECTORIES:
        for name in FONT_FILES:
            found = directory / name
            if found.is_file():
                return found
    raise SystemExit(f"No font found: set QVG_FONT_BRICOLAGE to the file, or install {FONT_FILES[0]}.")


def number(value: float) -> str:
    """Writes a coordinate with one decimal at most, without a trailing zero, so that the output is stable."""
    text = f"{value:.1f}"
    return text.rstrip("0").rstrip(".")


class Outline:
    """Turns a line of text into the path of its glyphs, at a size, from one cut of the variable font."""

    def __init__(self, path: Path, size: float, weight: float, width: float) -> None:
        font = instancer.instantiateVariableFont(TTFont(path), {"wght": weight, "wdth": width, "opsz": min(96.0, max(12.0, size))})
        self.glyphs = font.getGlyphSet()
        self.cmap = font.getBestCmap()
        self.scale = size / font["head"].unitsPerEm

    def path(self, text: str, left: float, baseline: float) -> str:
        """Gives the path data of the text with its first glyph at `left` and its baseline at `baseline`."""
        pieces: list[str] = []
        cursor = left
        for character in text:
            glyph = self._glyph(character)
            pen = SVGPathPen(self.glyphs, ntos=number)
            glyph.draw(TransformPen(pen, (self.scale, 0, 0, -self.scale, cursor, baseline)))
            if pen.getCommands():
                pieces.append(pen.getCommands())
            cursor += glyph.width * self.scale
        return "".join(pieces)

    def ink(self, text: str) -> tuple[float, float, float, float]:
        """Gives the box of the ink of the text laid out from zero, with y growing downward from the baseline."""
        box = BoundsPen(self.glyphs)
        cursor = 0.0
        for character in text:
            glyph = self._glyph(character)
            glyph.draw(TransformPen(box, (self.scale, 0, 0, -self.scale, cursor, 0)))
            cursor += glyph.width * self.scale
        return box.bounds

    def _glyph(self, character: str):
        """Gives the glyph of a character, or ends the run when the font has none."""
        name = self.cmap.get(ord(character))
        if name is None:
            raise SystemExit(f"The font has no glyph for {character!r}.")
        return self.glyphs[name]


def bars() -> str:
    """Draws the colour bars and the two black rules across them."""
    width = WIDTH / len(BARS)
    parts = [f'<rect x="{number(i * width)}" y="0" width="{number(width + 0.5)}" height="{HEIGHT}" fill="{colour}"/>' for i, colour in enumerate(BARS)]
    parts += [f'<rect x="0" y="{y}" width="{WIDTH}" height="{RULE_HEIGHT}" fill="#101010"/>' for y in RULES]
    return "".join(parts)


def glass(name: str, x: float, y: float, width: float, height: float, *, zoom: float = 1.0, frost: str = "frost", shade: float = 0.34) -> str:
    """Draws a capsule of glass over the bars: the bars under it blurred and enlarged, shaded, with a lit rim."""
    shape = f'x="{number(x)}" y="{number(y)}" width="{number(width)}" height="{number(height)}" rx="{number(height / 2)}"'
    cx, cy = x + width / 2, y + height / 2
    return (
        f'<clipPath id="{name}"><rect {shape}/></clipPath>'
        f'<g clip-path="url(#{name})"><g filter="url(#{frost})">'
        f'<g transform="translate({number(cx)} {number(cy)}) scale({number(zoom)}) translate({number(-cx)} {number(-cy)})">{bars()}</g></g>'
        f'<rect {shape} fill="#000" fill-opacity="{shade}"/></g>'
        f'<rect {shape} fill="none" stroke="url(#rim)" stroke-width="2.5"/>'
    )


def banner(version: str, date: str, font: Path) -> str:
    """Makes the SVG of one banner."""
    big = Outline(font, VERSION_SIZE, 800, 100)
    small = Outline(font, NAME_SIZE, 600, 75)

    left, top, right, bottom = big.ink(version)
    version_width = right - left + 2 * VERSION_PADDING
    version_baseline = CAPSULE_TOP + (CAPSULE_HEIGHT - (bottom - top)) / 2 - top
    version_path = big.path(version, VERSION_LEFT + VERSION_PADDING - left, version_baseline)

    name_left = VERSION_LEFT + version_width + NAME_GAP
    name_width = LENS_LEFT - NAME_GAP - name_left
    name_top = (HEIGHT - NAME_HEIGHT) / 2
    _, ink_top, _, ink_bottom = small.ink(NAME)
    name_baseline = name_top + (NAME_HEIGHT - (ink_bottom - ink_top)) / 2 - ink_top
    date_left, _, date_right, _ = small.ink(date)
    name_path = small.path(NAME, name_left + NAME_PADDING, name_baseline)
    date_path = small.path(date, name_left + name_width - NAME_PADDING - date_right, name_baseline)

    triangle_x, triangle_y = LENS_LEFT + LENS_SIZE / 2 - 14, HEIGHT / 2
    definitions = (
        '<filter id="frost" x="-10%" y="-30%" width="120%" height="160%"><feGaussianBlur stdDeviation="14"/></filter>'
        '<filter id="clear"><feGaussianBlur stdDeviation="1.2"/></filter>'
        '<linearGradient id="rim" x1="0" y1="0" x2="0.35" y2="1"><stop offset="0" stop-color="#fff" stop-opacity="0.95"/>'
        '<stop offset="0.5" stop-color="#fff" stop-opacity="0.15"/><stop offset="1" stop-color="#fff" stop-opacity="0.7"/></linearGradient>'
    )
    body = (
        bars()
        + glass("version", VERSION_LEFT, CAPSULE_TOP, version_width, CAPSULE_HEIGHT)
        + f'<path fill="#fff" d="{version_path}"/>'
        + glass("name", name_left, name_top, name_width, NAME_HEIGHT)
        + f'<path fill="#fff" d="{name_path}{date_path}"/>'
        + glass("lens", LENS_LEFT, CAPSULE_TOP, LENS_SIZE, LENS_SIZE, zoom=LENS_ZOOM, frost="clear", shade=0.04)
        + f'<path d="M{number(triangle_x)} {number(triangle_y - 24)}l44 24l-44 24z" fill="#fff"/>'
    )
    label = f"{NAME} {version}, {date}, over television colour bars"
    return (
        f'<svg xmlns="http://www.w3.org/2000/svg" width="{WIDTH}" height="{HEIGHT}" viewBox="0 0 {WIDTH} {HEIGHT}" role="img" aria-label="{label}">'
        f'<clipPath id="card"><rect width="{WIDTH}" height="{HEIGHT}" rx="6"/></clipPath><defs>{definitions}</defs>'
        f'<g clip-path="url(#card)">{body}</g></svg>\n'
    )


def main(arguments: list[str]) -> int:
    """Reads the command line and writes the banner."""
    parser = argparse.ArgumentParser(description="Draws the banner of a release.")
    parser.add_argument("--version", required=True, help="the version, such as 2.36.0")
    parser.add_argument("--date", required=True, help="the date of the release, such as 2026-12-28")
    given = parser.parse_args(arguments)
    if not re.fullmatch(r"\d+\.\d+\.\d+", given.version) or not re.fullmatch(r"\d{4}-\d{2}-\d{2}", given.date):
        parser.error("--version is like 2.36.0 and --date like 2026-12-28")
    target = Path("docs/assets/releases") / f"v{given.version}.svg"
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text(banner(given.version, given.date, find_font()), encoding="utf-8", newline="\n")
    print(target)
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
