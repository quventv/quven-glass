#!/usr/bin/env python3
"""Scores how each control moves on an Android device against an Apple one, frame by frame, as fidelity.py scores it at rest.

Usage: motion.py <films of the Apple device> <films of the other> <frames tool> phone|tablet [<motion>...]. A folder of films holds
<gesture>/film.mp4, recorded while both benches were under the same finger, and beside it touches.txt, the path of that finger, which the iOS
bench keeps and the Android bench performs. The frames tool is tools/frames.swift, built.

A motion is timed from that path. The bench shows each touch in its film, but draws it up to 60 ms late where the application is busy, so the
film is laid on the path by the middle one of its touches' delays; a film without a path is timed from what it shows.

Some devices write a film by the colour matrix of BT.709 and do not say so, and its colours are read a shade off: an empty file named bt709
beside such a film has them put right.

A frame's share is that of fidelity.py: the control's own pixels near in colour on both devices, half a point of reach. Every frame
Apple's device shows from the finger's touch until both controls stand still is compared with those the other shows within a sixtieth of a
second of it. Two films of one Apple device, scored against each other, tell how near the same motion comes to itself.

Two films of one Apple device begin the same motion up to two frames apart, as the finger's mark and the control reach the screen by
different ways: a whole motion may be set that much earlier or later, once, and the score says by how much. A recorder that falls behind
repeats a frame in the middle of a motion; such a frame shows nothing of the control and is not scored.
"""
import pathlib
import signal
import subprocess
import sys
import tempfile
from concurrent.futures import ProcessPoolExecutor
from typing import NamedTuple

import numpy as np
from PIL import Image
from scipy.ndimage import binary_dilation, maximum_filter, minimum_filter
from skimage.color import deltaE_ciede2000, rgb2lab

from fidelity import AIM, MARGIN, NEAR, PHONE, TABLET

# A film holds two pixels a point, and its compression moves a colour further than a picture's does.
SCALE = 2
REACH = 1
NOISE = 0.03
# A film keeps one colour for four pixels, so an edge bleeds: by this share of the step between its two sides, in any channel.
BLEED = 0.3
FRAME = 1 / 60
STILL = 0.004
REPEATED = 0.0004
LONGEST_REPEAT = 4
ALIKE = 0.007
CANDIDATES = 2
# The most a motion may begin before or after the other, in frames.
LEEWAY = 2
LONGEST = 1.4
LONGEST_HOLD = 1.3
WORKERS = 8
# What turns a colour read by the matrix of BT.601 into the one written by that of BT.709.
PUT_RIGHT = np.array([[1.0864, -0.07235, -0.01405], [0.09655, 0.84505, 0.0584], [-0.01411, -0.02769, 1.0418]], np.float32)
# What a system draws over the window, by the canvas, and two points about it: the island of an iPhone Air, and the handle an Honor puts on a
# window it may float. Left, top, width and height.
OVERLAYS = {PHONE: (146, 0, 128, 58), TABLET: (570, 12, 50, 12)}
PICTURE = pathlib.Path(__file__).parent / 'build' / 'backdrop_hard.png'


class Motion(NamedTuple):
    """One movement of one control: its gesture's film, which touch of it, whether it starts as the finger lands or lifts, and its box."""

    film: str
    touch: int
    starts: str
    box: tuple


PHONE_MOTIONS = {
    'menu opens': Motion('menus', 0, 'up', (24, 90, 262, 142)), 'menu closes on a choice': Motion('menus', 1, 'up', (24, 90, 262, 142)),
    'tall menu opens': Motion('menus', 2, 'up', (140, 90, 256, 352)), 'tall menu closes': Motion('menus', 3, 'up', (140, 90, 256, 352)),
    'rising menu opens': Motion('menus', 4, 'up', (24, 710, 262, 142)), 'rising menu closes': Motion('menus', 5, 'up', (24, 710, 262, 142)),
    'submenu opens': Motion('submenus', 1, 'up', (24, 90, 262, 182)), 'submenu closes': Motion('submenus', 2, 'up', (24, 90, 262, 182)),
    'last row\'s submenu opens': Motion('submenus', 4, 'up', (141, 90, 256, 272)),
    'card lifts into its menu': Motion('context', 0, 'down', (18, 184, 272, 412)), 'context menu closes': Motion('context', 1, 'up', (18, 184, 272, 412)),
    'lower card lifts': Motion('context', 2, 'down', (144, 374, 258, 452)),
    'alert opens': Motion('alert', 0, 'up', (44, 394, 332, 162)), 'alert closes': Motion('alert', 1, 'up', (44, 394, 332, 162)),
    'confirmation opens': Motion('alert', 2, 'up', (74, 90, 272, 256)), 'confirmation closes': Motion('alert', 3, 'up', (74, 90, 272, 256)),
    'popover opens': Motion('sheet', 0, 'up', (64, 314, 282, 200)), 'popover closes': Motion('sheet', 1, 'up', (64, 314, 282, 200)),
    'sheet opens': Motion('sheet', 2, 'up', (0, 434, 420, 478)), 'sheet drawn up': Motion('sheet', 3, 'down', (0, 54, 420, 858)),
    'sheet thrown down': Motion('sheet', 4, 'down', (0, 54, 420, 858)),
    'tab pressed': Motion('tabs', 0, 'down', (13, 820, 394, 76)), 'far tab pressed': Motion('tabs', 1, 'down', (13, 820, 394, 76)),
    'tab held': Motion('tabs', 2, 'down', (13, 820, 394, 76)), 'tab held, let go': Motion('tabs', 2, 'up', (13, 820, 394, 76)),
    'lens drawn along the bar': Motion('tabs', 3, 'down', (13, 820, 394, 76)),
    'disc pressed': Motion('presses', 0, 'down', (30, 90, 76, 76)), 'disc let go': Motion('presses', 0, 'up', (30, 90, 76, 76)),
    'button pressed': Motion('presses', 1, 'down', (171, 95, 103, 61)), 'button let go': Motion('presses', 1, 'up', (171, 95, 103, 61)),
    'prominent button pressed': Motion('presses', 2, 'down', (171, 195, 103, 61)), 'prominent button let go': Motion('presses', 2, 'up', (171, 195, 103, 61)),
    'panel pressed': Motion('presses', 3, 'down', (30, 550, 360, 180)), 'panel let go': Motion('presses', 3, 'up', (30, 550, 360, 180)),
    'switch turned': Motion('controls', 0, 'down', (31, 290, 76, 54)), 'segment pressed': Motion('controls', 1, 'down', (30, 450, 360, 52)),
    'next segment pressed': Motion('controls', 2, 'down', (30, 450, 360, 52)), 'segment drawn along': Motion('controls', 3, 'down', (30, 450, 360, 52)),
    'slider drawn along': Motion('controls', 4, 'down', (30, 370, 360, 54)),
    'slider thrown': Motion('glide', 0, 'down', (30, 370, 360, 54)), 'slider thrown back': Motion('glide', 1, 'down', (30, 370, 360, 54)),
    'glass 100 wide pressed': Motion('interactive', 0, 'down', (30, 90, 120, 80)), 'glass 100 wide let go': Motion('interactive', 0, 'up', (30, 90, 120, 80)),
    'glass 240 wide pressed': Motion('interactive', 2, 'down', (30, 220, 260, 150)), 'glass 240 wide let go': Motion('interactive', 2, 'up', (30, 220, 260, 150)),
    'bar folds': Motion('foldheld', 0, 'down', (13, 766, 394, 124)), 'folded bar pressed': Motion('foldheld', 1, 'down', (13, 766, 394, 124)),
    'toolbar menu opens': Motion('group', 0, 'up', (136, 60, 272, 202)), 'toolbar menu closes': Motion('group', 1, 'up', (136, 60, 272, 202)),
    'row drawn aside': Motion('list', 0, 'down', (0, 178, 420, 64)), 'row goes back': Motion('list', 1, 'up', (0, 178, 420, 64)),
    'wheel thrown': Motion('wheel', 0, 'down', (56, 96, 308, 224)), 'month turned': Motion('calendar', 0, 'up', (36, 96, 348, 380)),
    'stepper pressed': Motion('stepper', 0, 'down', (20, 296, 102, 42)), 'stepper let go': Motion('stepper', 0, 'up', (20, 296, 102, 42)),
}

TABLET_MOTIONS = {
    'menu opens': Motion('menus', 0, 'up', (24, 90, 262, 142)), 'menu closes on a choice': Motion('menus', 1, 'up', (24, 90, 262, 142)),
    'tall menu opens': Motion('menus', 2, 'up', (316, 90, 272, 352)), 'tall menu closes': Motion('menus', 3, 'up', (316, 90, 272, 352)),
    'menu beside a sidebar opens': Motion('submenus', 0, 'up', (316, 90, 272, 300)), 'submenu opens beside': Motion('submenus', 1, 'up', (316, 90, 540, 300)),
    'both menus close': Motion('submenus', 2, 'up', (316, 90, 540, 300)),
    'card lifts into its menu': Motion('context', 0, 'down', (18, 184, 560, 412)), 'context menu closes': Motion('context', 1, 'up', (18, 184, 560, 412)),
    'alert opens': Motion('alert', 0, 'up', (414, 320, 352, 180)), 'alert closes': Motion('alert', 1, 'up', (414, 320, 352, 180)),
    'confirmation opens': Motion('alert', 2, 'up', (60, 90, 300, 256)), 'confirmation closes': Motion('alert', 3, 'up', (60, 90, 300, 256)),
    'popover opens': Motion('sheet', 0, 'up', (60, 270, 420, 240)), 'popover closes': Motion('sheet', 1, 'up', (60, 270, 420, 240)),
    'sheet opens': Motion('sheet', 2, 'up', (290, 360, 600, 460)), 'sheet drawn up': Motion('sheet', 3, 'down', (290, 20, 600, 800)),
    'sheet thrown down': Motion('sheet', 4, 'down', (290, 20, 600, 800)),
    'top tab pressed': Motion('tabs', 0, 'down', (420, 4, 340, 60)), 'next top tab pressed': Motion('tabs', 1, 'down', (420, 4, 340, 60)),
    'top tab held': Motion('tabs', 2, 'down', (420, 4, 340, 60)), 'top tab held, let go': Motion('tabs', 2, 'up', (420, 4, 340, 60)),
} | {name: motion for name, motion in PHONE_MOTIONS.items() if motion.film in ('presses', 'controls', 'glide')}

KINDS = {'phone': (PHONE, PHONE_MOTIONS), 'tablet': (TABLET, TABLET_MOTIONS)}


def part_of(motion, canvas):
    """Gives the part of the bench a motion is judged on, its box and a margin, inside the window."""
    x, y, width, height = motion.box
    left, top = max(0, x - MARGIN), max(0, y - MARGIN)
    return left, top, min(canvas.width, x + width + MARGIN) - left, min(canvas.height, y + height + MARGIN) - top


class Unread(Exception):
    """A film a motion cannot be read from."""


def cut(tool, film, folder, canvas, motions):
    """Cuts a gesture's film to the parts its motions are judged on."""
    parts = [str(number) for motion in motions for number in (motion.touch, *part_of(motion, canvas))]
    done = subprocess.run([tool, film, folder, '0.1', str(LONGEST_HOLD + LONGEST), *map(str, (canvas.width, canvas.height, SCALE)), *parts], capture_output=True, text=True)
    if done.returncode:
        raise Unread((done.stdout.strip() or done.stderr.strip()).splitlines()[-1][:120])
    shown = [float(time) for time in done.stdout.splitlines()[0].split()[1:]]
    if (film.parent / 'bt709').exists():
        (folder / 'bt709').touch()
    path = film.parent / 'touches.txt'
    if path.exists():
        for index, motion in enumerate(motions):
            np.savetxt(folder / f'starts-{index}.txt', starts_of(path, shown, motion.touch))


def starts_of(path, shown, touch):
    """Gives when a touch landed and lifted by the finger's path, in seconds from the moment its film shows it."""
    steps = [line.split() for line in path.read_text().split('\n') if line.strip()]
    landed, lifted = ([float(step[0]) / 1000 for step in steps if step[1] == action] for action in ('down', 'up'))
    if len(landed) != len(shown):
        raise Unread(f'{path.parent.name} shows {len(shown)} touches of {len(landed)}')
    lag = np.median(np.subtract(shown, landed))
    return [landed[touch] + lag - shown[touch], lifted[touch] + lag - shown[touch]]


def frames_of(folder, index, motion, canvas):
    """Gives the frames of a motion cut from its film, and their times from the finger's landing or its lifting."""
    _, _, width, height = part_of(motion, canvas)
    lines = np.loadtxt(folder / f'cut-{index}.txt', ndmin=2)
    frames = np.memmap(folder / f'cut-{index}.rgb', np.uint8, 'r').reshape(-1, height * SCALE, width * SCALE, 3)
    down = lines[:, 1] == 1
    lifted = np.flatnonzero(~down[1:] & down[:-1])
    if motion.starts == 'up' and not len(lifted):
        raise Unread(f'{folder.name} shows no finger lifted')
    starts = folder / f'starts-{index}.txt'
    if starts.exists():
        zero = np.loadtxt(starts)[('down', 'up').index(motion.starts)]
    else:
        zero = lines[lifted[0] + 1, 0] if motion.starts == 'up' else 0.0
    # The next touch of the film is another motion's.
    again = np.flatnonzero(down[1:] & ~down[:-1])
    again = again[again > (lifted[0] if len(lifted) else 0)]
    until = again[0] if len(again) else len(lines)
    times = lines[:until, 0] - zero
    until = np.searchsorted(times, LONGEST + 2 * FRAME, 'right')
    times, frames = times[:until], frames[:until]
    if (folder / 'bt709').exists():
        frames = np.stack([np.clip(np.asarray(frame, np.float32) @ PUT_RIGHT.T + 0.5, 0, 255).astype(np.uint8) for frame in frames])
    return times, frames


def light(frame):
    """Gives a frame's colours from 0 to 1."""
    return np.asarray(frame, np.float32) / 255


def moving_until(times, frames):
    """Gives the moment from which a film's frames no longer differ from its last."""
    last = light(frames[-1])
    apart = np.array([np.abs(light(frame) - last).mean() for frame in frames])
    late = np.flatnonzero((apart > max(STILL, 0.02 * apart.max())) & (times <= LONGEST))
    return times[late[-1]] if len(late) else 0.0


def covered_on(motion, canvas):
    """Gives the pixels of a motion's part that a system itself draws over on one of the two devices."""
    left, top, width, height = part_of(motion, canvas)
    covered = np.zeros((height * SCALE, width * SCALE), bool)
    x, y, wide, tall = OVERLAYS[canvas]
    covered[max(0, y - top) * SCALE:max(0, y + tall - top) * SCALE, max(0, x - left) * SCALE:max(0, x + wide - left) * SCALE] = True
    return covered


class Page:
    """The bare page under a control: a pixel belongs to the control where it leaves what the page has within reach of it, so the edge of a
    letter, which every film draws a little otherwise, stays the page's."""

    def __init__(self, picture, covered=None):
        around = (2 * REACH + 1, 2 * REACH + 1, 1)
        least, most = minimum_filter(picture, around), maximum_filter(picture, around)
        spare = NOISE + BLEED * (most - least).max(-1, keepdims=True)
        self.least, self.most = least - spare, most + spare
        # What the system itself puts over the page, which no control can be judged on.
        self.covered = np.zeros(picture.shape[:2], bool) if covered is None else covered

    def control(self, frame):
        """Gives the pixels of a frame that are the control's."""
        return ((frame < self.least) | (frame > self.most)).any(-1) & ~self.covered


def unmatched(one, two, places):
    """Gives those of some places of one frame whose colour no pixel of the other has within reach."""
    rows, columns = places
    for across in sorted(range(-REACH, REACH + 1), key=abs):
        for down in sorted(range(-REACH, REACH + 1), key=abs):
            if not len(rows):
                break
            beside = two[np.clip(rows + down, 0, two.shape[0] - 1), np.clip(columns + across, 0, two.shape[1] - 1)]
            far = deltaE_ciede2000(one[rows, columns], beside) > NEAR
            rows, columns = rows[far], columns[far]
    return rows, columns


def unlike(one, two, page):
    """Gives a control's own pixels on two frames, and those of them that are far in colour from either, as fidelity.py tells them."""
    widget = binary_dilation(page.control(one) | page.control(two), iterations=REACH) & ~page.covered
    missed = np.zeros(widget.shape, bool)
    # Colours this alike are near whatever they are, and most of a frame is.
    first, second, own = rgb2lab(one), rgb2lab(two), np.nonzero(widget & (np.abs(one - two).max(-1) > ALIKE))
    missed[unmatched(first, second, own)] = True
    missed[unmatched(second, first, own)] = True
    return widget, missed


def share(one, two, page):
    """Gives the share of a control's own pixels that are near in colour on both frames, seen from either."""
    widget, missed = unlike(one, two, page)
    return float(100 - 100 * missed.sum() / widget.sum()) if widget.any() else 100.0


def stale(frames):
    """Tells which frames a recorder repeated while the control moved: like the one before, between two that differ."""
    lights = [light(frame) for frame in frames]
    steps = np.array([0.0] + [np.abs(now - before).mean() for before, now in zip(lights, lights[1:])])
    moving = np.flatnonzero(steps > STILL)
    repeated = steps < REPEATED
    return np.array([again and (moving < i).any() and (moving > i).any() and moving[moving > i][0] - moving[moving < i][-1] <= LONGEST_REPEAT
                     for i, again in enumerate(repeated)])


def shown_at(later, moment, since=np.inf):
    """Gives the frames of a film that stand at a moment, or within a sixtieth of a second of it, or between another moment and that one."""
    # A film keeps no frame that is like the one before: the last one shown stands until the next.
    near = (np.abs(later - moment) <= FRAME + 0.002) | ((later >= since) & (later <= moment))
    return {*np.flatnonzero(near), max(0, np.searchsorted(later, moment, 'right') - 1)}


def drawn_since(times):
    """Gives the moment from which each frame of a film may have been drawn: a device that stalls shows late what it drew within the gap."""
    return np.concatenate([times[:1], times[:-1]])


def leeway(times, since, frames, later, seen):
    """Gives how much later than Apple's the other film begins its motion, in seconds: the shift under which the two are most alike."""
    def apart(shift):
        return np.mean([min(np.abs(now - seen[i]).mean() for i in shown_at(later, moment + shift, drawn + shift))
                        for moment, drawn, now in zip(times, since, frames)])
    shifts = [step * FRAME for step in range(-LEEWAY, LEEWAY + 1)]
    # The nearest to none wins where several are as good.
    return min(sorted(shifts, key=abs), key=apart)


def score(motion, canvas, index, apple, other):
    """Gives the moment and the share of every frame of one motion, and how much later than Apple's it begins."""
    left, top, width, height = part_of(motion, canvas)
    times, frames = frames_of(apple, index, motion, canvas)
    later, seen = frames_of(other, index, motion, canvas)
    picture = Image.open(PICTURE).convert('RGB')
    # A tablet's bench lays the phone's picture at the start of its window, over black.
    zoom = picture.width / PHONE.width
    under = picture.crop(tuple(round(v * zoom) for v in (left, top, left + width, top + height)))
    page = Page(np.asarray(under.resize((width * SCALE, height * SCALE), Image.LANCZOS), np.float32) / 255, covered_on(motion, canvas))
    end = max(moving_until(times, frames), moving_until(later, seen))
    kept = (times >= 0) & (times <= end) & ~stale(frames)
    since = drawn_since(times)[kept]
    if not kept.any():
        return [], 0.0
    times, frames, seen = times[kept], [light(frame) for frame in frames[kept]], [light(frame) for frame in seen]
    late = leeway(times, since, frames, later, seen)
    shares = []
    for moment, drawn, now in zip(times, since, frames):
        likely = sorted((seen[i] for i in shown_at(later, moment + late, drawn + late)), key=lambda other: np.abs(other - now).mean())[:CANDIDATES]
        shares.append((moment, max(share(now, other, page) for other in likely)))
    return shares, late


def scored(job):
    """Scores one motion, and keeps nothing of its films: cut, they take a gigabyte."""
    tool, apple, other, canvas, motion = job
    with tempfile.TemporaryDirectory() as scratch:
        sides = [pathlib.Path(scratch) / side for side in ('apple', 'other')]
        try:
            for film, folder in zip((apple, other), sides):
                cut(tool, film, folder, canvas, [motion])
            return score(motion, canvas, 0, *sides)
        except Unread as reason:
            return str(reason)


def leave_when_asked():
    """Ends the process in order when it is asked to stop, so that it still removes what it has cut."""
    signal.signal(signal.SIGTERM, lambda *_: sys.exit(1))


def main():
    leave_when_asked()
    apple, other, tool, kind = pathlib.Path(sys.argv[1]), pathlib.Path(sys.argv[2]), pathlib.Path(sys.argv[3]).resolve(), sys.argv[4]
    canvas, motions = KINDS[kind]
    wanted = sys.argv[5:] or [name for name, motion in motions.items() if all((films / motion.film / 'film.mp4').exists() for films in (apple, other))]
    jobs = [(tool, *(films / motions[name].film / 'film.mp4' for films in (apple, other)), canvas, motions[name]) for name in wanted]
    with ProcessPoolExecutor(WORKERS, initializer=leave_when_asked) as pool:
        results = list(zip(wanted, pool.map(scored, jobs)))
    means = []
    for name, found in results:
        if isinstance(found, str) or not found[0]:
            print(f'{name:28} not read: {found if isinstance(found, str) else "nothing moved"}')
            continue
        shares, late = found
        values = np.array([value for _, value in shares])
        means.append(values.mean())
        worst = int(values.argmin())
        print(f'{name:28} {values.mean():5.1f}%  lowest {values.min():5.1f}% at {1000 * shares[worst][0]:4.0f} ms  {len(values):3d} frames, {(values >= AIM).sum():3d} at {AIM} or more, {1000 * late:+4.0f} ms late')
    if means:
        print(f'{len(means)} motions, {np.mean(means):.1f}% on average, {sum(mean < AIM for mean in means)} below {AIM}%')


if __name__ == '__main__':
    main()
