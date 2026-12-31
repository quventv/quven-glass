#!/usr/bin/env python3
"""Draws the README's pairs from the captures fidelity.py scores, Apple's device at the left and the Android one at the right, and writes their scores there.

Usage: gallery.py <captures of the phones> <captures of the tablets> <output folder> <README>. Needs Pillow and what fidelity.py needs.
"""
import pathlib
import re
import sys

import numpy as np
from PIL import Image, ImageDraw

from fidelity import AIM, canvas_of, captured, load, scores

GAP = 24
CORNER = 36
SHOWN = 2

# Each picture by its capture and its crop on the bench, x, y, width and height in points.
PAIRS = {
    'glass': ('glass-photo', (0, 48, 420, 672)),
    'buttons': ('buttons-hard', (0, 72, 420, 424)),
    'controls': ('values-hard', (0, 66, 420, 510)),
    'tab-bar': ('tabs-hard', (0, 792, 420, 112)),
    'tab-bar-held': ('held-tab-hard', (0, 792, 420, 112)),
    'menu': ('options-hard', (0, 60, 420, 400)),
    'submenu': ('submenu-rising-last-hard', (0, 560, 420, 316)),
    'context-menu': ('context-hard', (0, 150, 420, 460)),
    'alert': ('alert-hard', (0, 340, 420, 270)),
    'popover': ('popover-hard', (0, 280, 420, 260)),
    'sheet': ('sheet-hard', (0, 400, 420, 512)),
}
TABLET_PAIRS = {
    'tablet-confirmation': ('tablet-ask-hard', (0, 36, 470, 170)),
    'tablet-submenu': ('tablet-submenu-hard', (0, 520, 500, 270)),
    'tablet-sheet': ('tablet-sheet-hard', (270, 340, 640, 480)),
}


def rounded(image):
    """Rounds the corners of a crop, clear outside them."""
    mask = Image.new('L', image.size)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, image.width - 1, image.height - 1), CORNER, fill=255)
    image.putalpha(mask)
    return image


def pair(captures, name, box):
    """Lays the two devices' crops side by side."""
    canvas = canvas_of(name)
    x, y, width, height = (side * canvas.scale for side in box)
    crops = [Image.fromarray((load(captures / device / f'{name}.png', canvas)[y:y + height, x:x + width] * 255).round().astype(np.uint8)) for device in ('ios', 'android')]
    crops = [rounded(crop.resize((box[2] * SHOWN, box[3] * SHOWN), Image.LANCZOS)) for crop in crops]
    plate = Image.new('RGBA', (crops[0].width * 2 + GAP, crops[0].height))
    for index, crop in enumerate(crops):
        plate.paste(crop, (index * (crop.width + GAP), 0))
    return plate


def between(shares):
    """Writes the lowest and the highest of some shares, or the one they all are."""
    return ' to '.join(dict.fromkeys(f'{end(shares):.1f}%' for end in (min, max)))


def written(text, pattern, words):
    """Puts the words where the pattern's middle stands, and stops where the text no longer has that place."""
    text, places = re.subn(pattern, lambda found: found[1] + words + found[2], text)
    if places != 1:
        sys.exit(f'the README has {places} places for: {words}')
    return text


def titled(text, pairs, scored):
    """Writes over each picture the shares of its widgets."""
    for title, (name, _) in pairs.items():
        own = between([share for capture, *_, share in scored if capture == name])
        text = written(text, rf'(\*\*[^*\n]+\*\*, )[^\n]*(\n\n<img src="docs/assets/gallery/{title}\.webp")', own)
    return text


def summed(scored):
    """Says how many of the widgets reach the aim, the lowest and the average."""
    shares = [share for *_, share in scored]
    return f'Of {len(shares)} controls, open and held states {sum(share >= AIM for share in shares)} score at least {AIM}%. The lowest is at {min(shares):.1f}% and the average at {sum(shares) / len(shares):.1f}%.'


def draw(captures, pairs, output):
    """Draws every pair of one kind of device."""
    for title, (name, box) in pairs.items():
        file = output / f'{title}.webp'
        pair(captures, name, box).save(file, quality=88, method=6)
        print(f'{file.name}: {file.stat().st_size // 1024} KB')


def main():
    phones, tablets, output, readme = (pathlib.Path(argument) for argument in sys.argv[1:5])
    output.mkdir(parents=True, exist_ok=True)
    draw(phones, PAIRS, output)
    draw(tablets, TABLET_PAIRS, output)
    scored = scores(phones, captured(phones))
    text = titled(written(readme.read_text(), r'(takes it\. )Of [^\n]*?(\n)', summed(scored)), PAIRS, scored)
    readme.write_text(titled(text, TABLET_PAIRS, scores(tablets, captured(tablets))))


if __name__ == '__main__':
    main()
