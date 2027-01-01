#!/usr/bin/env python3
"""Scores the Android bench against the iOS one, widget by widget, from captures of the two phones at 1260 by 2736.

Fidelity is the share of a widget's pixels whose colour is within a CIEDE2000 difference of 5 of the iPhone's, at the same place give or take
two pixels, which are two thirds of a point. A widget's pixels are those it changes from the bare picture on either phone, so the picture
never counts. A wait is compared with the iPhone's capture nearest to it in its turn.

Usage: fidelity.py <captures> [--below 96]

The folder holds `ios/` and `android/`, each with `<scene>-<backdrop>.png` for the scenes and states below, `backdrops/<backdrop>.png`,
`backdrops/tablet-<backdrop>.png` for those of a tablet, and `ios/wait-<n>.png` for the wait at other moments. Needs numpy, scipy, scikit-image and Pillow.
"""
import argparse
import io
import pathlib
from concurrent.futures import ProcessPoolExecutor
from typing import NamedTuple

import numpy as np
from PIL import Image, ImageCms
from scipy.ndimage import binary_dilation
from skimage.color import deltaE_ciede2000, rgb2lab



class Canvas(NamedTuple):
    """The screen a scene is read on: its size in points and its pixels to the point."""

    width: int
    height: int
    scale: int


PHONE = Canvas(420, 912, 3)
TABLET = Canvas(1180, 820, 2)
PHONE_ON_ITS_SIDE = Canvas(912, 420, 3)
# The scenes read on a tablet held on its side; every other is read on a phone.
ON_TABLET = {'sidebar', 'tablet-ask', 'tablet-submenu', 'tablet-sheet', 'tablet-sheet-full', 'tablet-sheet-tall', 'tablet-bars'}
# The scenes read on a phone held on its side.
ON_ITS_SIDE = {'tabs-side', 'tab-side-first', 'tab-side-second', 'tab-side-last'}
NEAR = 5
REACH = 2
MARGIN = 14
# A pixel that is pure black where the iPhone's is lighter than this failed to draw; a few lie on the edge of black ink.
FAILED_OVER = 0.25
FAILED_AT_MOST = 20
# The share of its pixels every widget is held to.
AIM = 96
OWN_PAGE = {'fields', 'wheel', 'calendar', 'list', 'swiped', 'pulled', 'sidebar'}
# How far the picture of a scene that scrolls it stands up, in points.
SCROLLED = {'edges-soft': 78, 'edges-hard': 78, 'folded': 475 / 3}

GLASS = {
    'disc 36': (24, 90, 36, 36), 'disc 51': (84, 82, 51, 51), 'disc 70': (159, 73, 70, 70), 'disc 100': (253, 58, 100, 100),
    'capsule 62': (24, 190, 240, 62), 'disc 62': (290, 190, 62, 62), 'panel 170': (24, 282, 372, 170), 'capsule 48': (24, 482, 372, 48),
    'disc 140': (24, 560, 140, 140), 'card 140': (200, 560, 190, 140), 'capsule 34': (24, 740, 150, 34), 'capsule 28': (200, 743, 110, 28),
    'disc 44': (340, 735, 44, 44),
}

# Each scene's widgets by their boxes on the bench, x, y, width and height in points.
SCENES = {
    'glass': GLASS, 'clear': GLASS, 'tinted': GLASS,
    'buttons': {
        'mini': (24, 86, 60, 36), 'small': (106, 86, 70, 36), 'regular': (206, 82, 96, 42), 'large': (24, 136, 96, 58),
        'extra large': (146, 136, 136, 58), 'icon and text': (24, 216, 98, 42), 'icon': (136, 216, 52, 42), 'round icon': (204, 216, 48, 42),
        'disabled': (266, 216, 104, 42), 'blue': (24, 286, 66, 42), 'orange': (97, 286, 98, 42), 'red': (216, 286, 88, 42),
        'large blue': (24, 340, 96, 58), 'large disabled': (136, 340, 118, 58), 'disc 46': (24, 430, 46, 46), 'disc 56': (100, 425, 56, 56),
        'disc 69': (190, 418, 69, 69),
    },
    'values': {
        'switch on': (22, 78, 68, 34), 'switch off': (108, 78, 68, 34), 'switch disabled': (194, 78, 68, 34), 'slider': (20, 126, 380, 40),
        'stepped slider': (20, 176, 380, 44), 'segments': (20, 236, 380, 40), 'stepper': (20, 296, 102, 42), 'page control': (150, 296, 160, 40),
        'progress': (20, 350, 380, 12), 'orange progress': (20, 370, 380, 12), 'gauge': (20, 408, 380, 82), 'ring': (20, 496, 66, 66),
        'full ring': (106, 496, 66, 66),
    },
    'fields': {
        'empty field': (20, 86, 380, 42), 'field': (20, 136, 380, 42), 'closed group': (20, 196, 380, 50), 'open group': (20, 256, 380, 80),
        'wait': (20, 345, 160, 44),
    },
    'wheel': {'wheel': (56, 96, 308, 224)},
    'sidebar': {'docked sidebar': (0, 14, 320, 792)}, 'tablet-ask': {'confirmation beside its control, on a tablet': (118, 53, 290, 126)},
    'tablet-submenu': {'menu and submenu beside it, on a tablet': (24, 538, 446, 228)}, 'tablet-sheet': {'sheet on a tablet': (300, 373, 580, 422)},
    'tablet-sheet-full': {'sheet drawn up on a tablet': (300, 32, 580, 762)}, 'tablet-sheet-tall': {'sheet of full height alone on a tablet': (300, 80, 580, 660)},
    'tablet-bars': {'back on a tablet': (10, 10, 44, 44), 'group on a tablet': (1014, 10, 100, 44), 'more on a tablet': (1126, 10, 44, 44)},
    'calendar': {'calendar': (36, 96, 348, 380)},
    'tabs': {'tab bar': (16, 824, 388, 60)}, 'tabs-side': {'tab bar on its side': (276, 352, 361, 52)},
    'tab-side-first': {'bar on its side, first tab held': (264, 346, 384, 64)}, 'tab-side-second': {'bar on its side, second tab held': (264, 346, 384, 64)},
    'tab-side-last': {'bar on its side, last tab held': (264, 346, 384, 64)},
    'bars': {'back': (8, 60, 64, 60), 'title': (150, 60, 90, 60), 'group': (240, 60, 180, 60)},
    'list': {'rows': (0, 60, 420, 800)}, 'swiped': {'swiped row': (0, 178, 420, 34)}, 'pulled': {'pulled wheel': (180, 74, 60, 48)},
    'joins': {
        'joined, 2 apart': (24, 90, 142, 70), 'joined, 10 apart': (230, 90, 150, 70), 'joined, 14 over': (24, 200, 126, 70),
        '16 apart': (230, 200, 156, 70), 'joined capsule': (24, 320, 260, 54), 'joined in a column': (310, 310, 90, 140),
    },
    'edges-soft': {'soft edge, top': (0, 0, 420, 108), 'soft edge, foot': (0, 800, 420, 112)},
    'edges-hard': {'hard edge, top': (0, 0, 420, 110), 'hard edge, foot': (0, 838, 420, 74)},
    'held-tab': {'bar held': (13, 827, 394, 66), 'tab lens': (102, 823, 124, 74)}, 'held-switch': {'switch held': (31, 294, 60, 50)},
    'held-slider': {'slider held': (150, 376, 60, 50)}, 'held-segment': {'segments held': (30, 453, 354, 46)}, 'held-disc': {'disc held': (32, 92, 73, 73)},
    'held-button': {'button held': (171, 95, 103, 61)}, 'held-panel': {'interactive glass held': (40, 560, 340, 160)},
    'held-w100': {'interactive 100 held': (40, 100, 100, 60)}, 'held-w160': {'interactive 160 held': (180, 100, 160, 100)},
    'held-w240': {'interactive 240 held': (40, 230, 240, 130)}, 'held-w340': {'interactive 340 held': (40, 390, 340, 160)},
    'held-w380': {'interactive 380 held': (20, 580, 380, 260)},
    'footgroups': {'three at the foot': (28, 836, 159, 48), 'two at the foot': (227, 836, 106, 48), 'one at the foot': (344, 836, 48, 48)},
    'badges': {'bar with badges': (16, 824, 388, 60)}, 'folding': {'bar accessory': (21, 773, 378, 48), 'bar under it': (16, 824, 388, 60)},
    'folded': {'folded tabs': (28, 836, 48, 48), 'accessory beside': (90, 836, 302, 48)},
    'menu': {'menu': (24, 90, 262, 142)}, 'options': {'options menu': (140, 90, 256, 352)}, 'timer': {'timer menu': (24, 308, 262, 188)},
    'rising': {'rising menu': (24, 710, 262, 142)}, 'grouped': {'menu of a toolbar group': (136, 60, 272, 202)}, 'nested': {'menu with a submenu': (141, 392, 256, 102)}, 'submenu-hanging-second': {'submenu hanging, second row': (24, 90, 262, 182)},
    'submenu-hanging-last': {'submenu hanging, last row': (141, 90, 256, 272)}, 'submenu-rising-second': {'submenu rising, second row': (24, 654, 262, 202)},
    'submenu-rising-last': {'submenu rising, last row': (141, 594, 256, 262)},
    'row-menu': {'menu, a row held': (24, 90, 262, 146)}, 'row-options': {'tall menu, a row held': (140, 90, 256, 352)},
    'row-submenu': {'submenu, a row held': (24, 90, 262, 212)}, 'press-stepper': {'stepper held': (24, 300, 93, 32)}, 'ask-short': {'confirmation beside its control': (104, 64, 262, 132)}, 'ask-long': {'confirmation of a title alone': (65, 150, 250, 172)}, 'ask-two': {'confirmation of two actions': (148, 150, 250, 210)}, 'press-sheet': {'sheet, a finger on it': (14, 434, 392, 452)},
    'press-alert': {'alert, a button held': (44, 394, 332, 162)}, 'press-confirm': {'confirmation, its button held': (74, 154, 272, 192)},
    'alert': {'alert': (44, 394, 332, 162)}, 'confirm': {'confirmation': (74, 154, 272, 192)}, 'popover': {'popover': (64, 314, 282, 162)},
    'context': {'context menu': (18, 184, 272, 412)}, 'context2': {'context menu above': (144, 374, 258, 452)}, 'sheet': {'sheet': (14, 434, 392, 452)},
    'sheet-full': {'sheet drawn up': (0, 68, 420, 844)}, 'sheet-tall': {'sheet of full height alone': (0, 68, 420, 844)},
}

# The same pieces at either end of the opacity a viewer sets.
SCENES |= {'translucent': SCENES['glass'], 'opaque': SCENES['glass']}

# The prominent buttons a finger holds, by their tint, short and long.
TINTS = ('blue', 'red', 'green', 'grey', 'yellow', 'violet')
SCENES |= {f'held-{length}{row}': {f'{length} {tint} held': (x, 90 + row * 110, width, 51)} for length, x, width in (('short', 20, 91), ('long', 180, 191)) for row, tint in enumerate(TINTS)}


def canvas_of(name):
    """Gives the canvas of a capture, by its scene."""
    scene = name.rsplit('-', 1)[0]
    return TABLET if scene in ON_TABLET else PHONE_ON_ITS_SIDE if scene in ON_ITS_SIDE else PHONE


def load(path, canvas=PHONE, above=0):
    """Opens the canvas of a capture under its first points, in sRGB whatever profile it carries, as shares of full light."""
    image = Image.open(path)
    profile = image.info.get('icc_profile')
    image = image.convert('RGB')
    if profile:
        image = ImageCms.profileToProfile(image, ImageCms.ImageCmsProfile(io.BytesIO(profile)), ImageCms.createProfile('sRGB'), outputMode='RGB')
    width, height, top = canvas.width * canvas.scale, canvas.height * canvas.scale, round(above * canvas.scale)
    return np.asarray(image.crop((0, top, width, top + height)), np.float32) / 255


def page(folder, scene, backdrop, box):
    """Gives the bare picture a scene stands over in a box, black for a scene with a page of its own."""
    if scene in OWN_PAGE:
        return np.zeros((*(side.stop - side.start for side in box), 3), np.float32)
    if scene in ON_TABLET:
        return load(folder / 'backdrops' / f'tablet-{backdrop}.png', TABLET)[box]
    return load(folder / 'backdrops' / f'{backdrop}.png', PHONE_ON_ITS_SIDE if scene in ON_ITS_SIDE else PHONE, above=SCROLLED.get(scene, 0))[box]


def nearest(one, two):
    """Gives, for each pixel of one, its least difference from the pixels of two within reach."""
    best = np.full(one.shape[:2], np.inf, np.float32)
    for dx in range(-REACH, REACH + 1):
        for dy in range(-REACH, REACH + 1):
            left = best > 0.5
            best[left] = np.minimum(best[left], deltaE_ciede2000(one[left], np.roll(two, (dy, dx), (0, 1))[left]))
    return best


def fidelity(ios, android, bare):
    """Gives the share of the widget's pixels that are near in colour, seen from both phones."""
    changed = (np.abs(ios - bare).max(-1) > 0.014) | (np.abs(android - bare).max(-1) > 0.014)
    widget = binary_dilation(changed, iterations=REACH)
    first, second = rgb2lab(ios), rgb2lab(android)
    return float((np.maximum(nearest(first, second), nearest(second, first))[widget] <= NEAR).mean() * 100)


def failed(ios, android, bare):
    """Counts the pixels a GPU left black where neither the iPhone nor the picture is: a share of the score hides them, and an eye does not."""
    return int(((android.max(-1) == 0) & (ios.max(-1) > FAILED_OVER) & (bare.max(-1) > 0)).sum())


def score(job):
    """Scores one widget of one capture, and counts the pixels that failed in it."""
    folder, name, widget, (x, y, width, height) = job
    scene, backdrop = name.rsplit('-', 1)
    canvas = canvas_of(name)
    box = np.s_[max(0, y - MARGIN) * canvas.scale:min(canvas.height, y + height + MARGIN) * canvas.scale, max(0, x - MARGIN) * canvas.scale:min(canvas.width, x + width + MARGIN) * canvas.scale]
    android = load(folder / 'android' / f'{name}.png', canvas)[box]
    bare = page(folder, scene, backdrop, box)
    moments = sorted((folder / 'ios').glob('wait-*.png')) if widget == 'wait' else [folder / 'ios' / f'{name}.png']
    seen = [load(moment, canvas)[box] for moment in moments]
    return name, widget, min(failed(each, android, bare) for each in seen), max(fidelity(each, android, bare) for each in seen)


def scores(captures, names):
    """Scores every widget of the named captures: its capture, its name, its failed pixels and its share."""
    jobs = [(captures, name, widget, box) for name in names for widget, box in SCENES[name.rsplit('-', 1)[0]].items()]
    with ProcessPoolExecutor() as pool:
        return list(pool.map(score, jobs))


def captured(captures):
    """Lists the captures of the Android phone by name."""
    return sorted(path.stem for path in (captures / 'android').glob('*.png'))


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument('captures', type=pathlib.Path)
    parser.add_argument('--below', type=float, default=AIM, help='mark the widgets under this percentage')
    options = parser.parse_args()
    names = captured(options.captures)
    unknown = [name for name in names if name.rsplit('-', 1)[0] not in SCENES]
    if unknown:
        parser.error(f'no scene is named {", ".join(unknown)}')
    scored = scores(options.captures, names)
    for name, widget, black, share in scored:
        print(f'{name:16} {widget:18} {share:5.1f}%{"  below" if share < options.below else ""}{f"  {black} pixels failed" if black > FAILED_AT_MOST else ""}')
    print(f'{len(scored)} widgets, {np.mean([share for *_, share in scored]):.1f}% on average, {sum(share < options.below for *_, share in scored)} below {options.below:g}%')


if __name__ == '__main__':
    main()
