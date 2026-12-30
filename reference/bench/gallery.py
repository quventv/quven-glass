#!/usr/bin/env python3
"""Draws the README's pairs from the captures fidelity.py scores: the iPhone at the left, the Android phone at the right, the same crop of both.

Usage: gallery.py <captures> <output folder>. Needs Pillow and what fidelity.py needs.
"""
import pathlib
import sys

import numpy as np
from PIL import Image, ImageDraw

from fidelity import SCALE, load

GAP = 24
CORNER = 36
SHOWN = 2

# Each picture by its capture and its crop on the bench, x, y, width and height in points.
PAIRS = {
    'glass': ('glass-photo', (0, 48, 420, 672)),
    'buttons': ('buttons-hard', (0, 72, 420, 424)),
    'controls': ('values-hard', (0, 66, 420, 510)),
    'tab-bar': ('tabs-hard', (0, 792, 420, 112)),
    'menu': ('options-hard', (0, 60, 420, 400)),
    'submenu': ('submenu-rising-last-hard', (0, 560, 420, 316)),
    'context-menu': ('context-hard', (0, 150, 420, 460)),
    'alert': ('alert-hard', (0, 340, 420, 270)),
    'popover': ('popover-hard', (0, 280, 420, 260)),
    'sheet': ('sheet-hard', (0, 400, 420, 512)),
}


def rounded(image):
    """Rounds the corners of a crop, clear outside them."""
    mask = Image.new('L', image.size)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, image.width - 1, image.height - 1), CORNER, fill=255)
    image.putalpha(mask)
    return image


def pair(captures, name, box):
    """Lays the two phones' crops side by side."""
    x, y, width, height = (side * SCALE for side in box)
    crops = [Image.fromarray((load(captures / phone / f'{name}.png')[y:y + height, x:x + width] * 255).round().astype(np.uint8)) for phone in ('ios', 'android')]
    crops = [rounded(crop.resize((box[2] * SHOWN, box[3] * SHOWN), Image.LANCZOS)) for crop in crops]
    plate = Image.new('RGBA', (crops[0].width * 2 + GAP, crops[0].height))
    for index, crop in enumerate(crops):
        plate.paste(crop, (index * (crop.width + GAP), 0))
    return plate


def main():
    captures, output = (pathlib.Path(argument) for argument in sys.argv[1:3])
    output.mkdir(parents=True, exist_ok=True)
    for title, (name, box) in PAIRS.items():
        file = output / f'{title}.webp'
        pair(captures, name, box).save(file, quality=88, method=6)
        print(f'{file.name}: {file.stat().st_size // 1024} KB')


if __name__ == '__main__':
    main()
