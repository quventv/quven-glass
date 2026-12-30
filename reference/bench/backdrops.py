#!/usr/bin/env python3
"""Draws the backdrops of the bench, the same pixels under the glass of both apps.

Each is 420 by 1600 points at three pixels a point, taller than a phone so that it can scroll. Usage::

    python backdrops.py <folder>

It requires ``numpy``, ``pillow`` and ``scipy``.
"""

import sys
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFont
from scipy.ndimage import gaussian_filter

SCALE = 3
WIDTH, HEIGHT = 420, 1600
FONT = Path(__file__).resolve().parents[2] / "fonts/res/font/inter_variable.ttf"
POSTERS = (
    ((255, 243, 176), (255, 195, 0), (255, 255, 255), "SOLSTICE", (26, 26, 26)),
    ((11, 26, 58), (0, 0, 0), (46, 107, 255), "ABYSS", (255, 255, 255)),
    ((255, 45, 85), (106, 0, 24), (255, 179, 193), "CRIMSON", (255, 255, 255)),
    ((0, 200, 83), (0, 61, 26), (185, 255, 209), "VERDANT", (255, 255, 255)),
    ((0, 229, 255), (0, 64, 255), (255, 255, 255), "LAGOON", (255, 255, 255)),
    ((225, 190, 231), (123, 31, 162), (255, 255, 255), "LILAC", (255, 255, 255)),
)
WORDS = (
    "The glass bends what lies under it towards its rim, blurs it a little, parts its colours along the edge and keeps "
    "them alive. Over bright posters the labels stay legible; over dark ones the light lifts the ground."
)


def px(value: float) -> int:
    """Turns points into pixels."""
    return round(value * SCALE)


def font(size: float, weight: int) -> ImageFont.FreeTypeFont:
    """Gives Inter at a size and weight."""
    face = ImageFont.truetype(str(FONT), px(size))
    axes = face.get_variation_axes()
    face.set_variation_by_axes([weight if b"eight" in axis["name"] else axis["default"] for axis in axes])
    return face


def gradient(width: int, height: int, top, bottom) -> Image.Image:
    """Draws a vertical gradient."""
    share = np.linspace(0, 1, height)[:, None, None]
    pixels = np.asarray(top)[None, None] * (1 - share) + np.asarray(bottom)[None, None] * share
    return Image.fromarray(np.broadcast_to(pixels, (height, width, 3)).round().astype(np.uint8))


def wrapped(draw, words: str, face, left: float, top: float, width: float, leading: float, fill) -> None:
    """Draws words wrapped into a width."""
    line = ""
    y = top
    for word in words.split():
        longer = f"{line} {word}".strip()
        if draw.textlength(longer, font=face) > px(width) and line:
            draw.text((px(left), px(y)), line, font=face, fill=fill)
            y += leading
            line = word
        else:
            line = longer
    draw.text((px(left), px(y)), line, font=face, fill=fill)


def hard() -> Image.Image:
    """Draws content that is hard for glass: colour, posters, text, bands and a checkerboard."""
    image = Image.new("RGB", (px(WIDTH), px(HEIGHT)), (10, 10, 10))
    draw = ImageDraw.Draw(image)
    y, x = np.mgrid[0 : px(230), 0 : px(WIDTH)]
    share = (x / px(WIDTH) * 0.65 + y / px(230) * 0.35)[..., None]
    stops = np.array([(58, 12, 163), (247, 37, 133), (255, 214, 10)], float)
    low = stops[0] * (1 - np.clip(share * 2, 0, 1)) + stops[1] * np.clip(share * 2, 0, 1)
    high = stops[1] * (1 - np.clip(share * 2 - 1, 0, 1)) + stops[2] * np.clip(share * 2 - 1, 0, 1)
    image.paste(Image.fromarray(np.where(share < 0.5, low, high).round().astype(np.uint8)), (0, 0))
    draw.text((px(24), px(120)), "Quven Glass", font=font(48, 900), fill="white")
    draw.text((px(24), px(180)), "Liquid Glass for Compose", font=font(22, 400), fill=(235, 235, 235))

    def posters(top: float, first: int) -> None:
        for column in range(3):
            above, below, mark, title, ink = POSTERS[(first + column) % len(POSTERS)]
            left = 16 + column * 132
            card = gradient(px(124), px(190), above, below)
            inner = ImageDraw.Draw(card)
            inner.ellipse((px(38), px(30), px(112), px(104)), fill=mark)
            inner.text((px(10), px(158)), title, font=font(16, 800), fill=ink)
            mask = Image.new("L", card.size, 0)
            ImageDraw.Draw(mask).rounded_rectangle((0, 0, card.size[0] - 1, card.size[1] - 1), px(14), fill=255)
            image.paste(card, (px(left), px(top)), mask)

    posters(246, 0)
    wrapped(draw, WORDS, font(20, 400), 20, 456, 380, 28, (245, 245, 245))
    draw.rectangle((0, px(640), px(WIDTH), px(720)), fill="white")
    draw.text((px(20), px(660)), "A WHITE BAND", font=font(30, 700), fill="black")
    colours = ((255, 59, 48), (255, 149, 0), (255, 204, 0), (52, 199, 89), (0, 199, 190), (0, 122, 255), (175, 82, 222))
    for index, colour in enumerate(colours):
        draw.rectangle((px(index * 60), px(720), px(index * 60 + 60) - 1, px(790)), fill=colour)
    for row in range(10):
        for column in range(35):
            if (row + column) % 2 == 0:
                draw.rectangle((px(column * 12), px(790 + row * 12), px(column * 12 + 12) - 1, px(802 + row * 12) - 1), fill=(240, 240, 240))
    posters(926, 3)
    wrapped(draw, WORDS, font(20, 400), 20, 1136, 380, 28, (245, 245, 245))
    ramp = np.tile(np.linspace(0, 255, px(WIDTH))[None, :, None], (px(90), 1, 3)).round().astype(np.uint8)
    image.paste(Image.fromarray(ramp), (0, px(1310)))
    posters(1410, 1)
    return image


def page() -> Image.Image:
    """Draws the dark page of an app: rows of a picture, a title and a line under it."""
    image = Image.new("RGB", (px(WIDTH), px(HEIGHT)), (11, 11, 12))
    draw = ImageDraw.Draw(image)
    draw.text((px(20), px(76)), "Library", font=font(34, 700), fill="white")
    titles = ("The Glasshouse Affair", "Glass Orchard", "Solstice", "A Winter in Lagoon", "Ember and Ash", "Nightfall")
    for row in range(20):
        top = 132 + row * 73
        above, below, *_ = POSTERS[row % len(POSTERS)]
        picture = gradient(px(48), px(56), above, below)
        image.paste(picture, (px(20), px(top + 8)))
        draw.text((px(84), px(top + 14)), titles[row % len(titles)], font=font(17, 600), fill="white")
        draw.text((px(84), px(top + 38)), f"20{10 + row}, {row + 1} seasons", font=font(14, 400), fill=(150, 150, 156))
        draw.rectangle((px(84), px(top + 72), px(WIDTH), px(top + 72)), fill=(44, 44, 46))
    return image


def photo() -> Image.Image:
    """Draws what a photograph gives glass: soft shapes of light and colour, and grain."""
    noise = np.random.default_rng(27)
    size = (px(HEIGHT) // 6, px(WIDTH) // 6)
    layers = [gaussian_filter(noise.standard_normal((*size, 3)), (sigma, sigma, 0)) for sigma in (28, 11, 4)]
    field = sum(weight * layer / layer.std() for weight, layer in zip((0.26, 0.12, 0.05), layers))
    warm = np.array([0.46, 0.38, 0.34])
    small = Image.fromarray((np.clip(field + warm, 0, 1) * 255).round().astype(np.uint8))
    large = np.asarray(small.resize((px(WIDTH), px(HEIGHT)), Image.BICUBIC), float)
    grain = gaussian_filter(noise.standard_normal(large.shape[:2]), 1.1)
    return Image.fromarray(np.clip(large + grain[..., None] / grain.std() * 4, 0, 255).round().astype(np.uint8))


def light() -> Image.Image:
    """Draws a white page of text and pale cards."""
    image = Image.new("RGB", (px(WIDTH), px(HEIGHT)), "white")
    draw = ImageDraw.Draw(image)
    for block in range(5):
        top = 40 + block * 316
        draw.rounded_rectangle((px(16), px(top), px(404), px(top + 120)), px(16), fill=(236, 238, 242))
        draw.text((px(32), px(top + 40)), f"Chapter {block + 1}", font=font(30, 700), fill=(17, 17, 17))
        wrapped(draw, WORDS, font(18, 400), 20, top + 136, 380, 26, (34, 34, 34))
    return image


if __name__ == "__main__":
    folder = Path(sys.argv[1])
    folder.mkdir(parents=True, exist_ok=True)
    for name, draw_backdrop in (("hard", hard), ("page", page), ("photo", photo), ("light", light)):
        draw_backdrop().save(folder / f"backdrop_{name}.png", optimize=True)
        print(name)
