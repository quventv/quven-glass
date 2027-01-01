# Sample and reference apps

The Android sample and the iOS reference list the same exhibits in the same order, ours against the system's own, so the
two can be held side by side.

## Android sample

```bash
./gradlew :sample:installRelease
```

Judge motion on this release build: a debuggable one runs Compose interpreted and drops frames.

The launcher opens the gallery. `SampleActivity` is the bench used for measuring:

```bash
adb shell am start -n tv.quven.glass.sample/.SampleActivity --ef scroll 224 --ef shift 21 --ez panel false --ei tab 2 --ef gap 8 --ez liquid true --ef reach 60
```

Every `Knob.key` of the tuning panel is also an extra.

| Extra | Effect |
|---|---|
| `shift` | Moves the content left to match the iPad's wider screen (21 dp on the tablet used for tuning) |
| `--ez menu true` | The gear opens the reference's system menu instead of the tuning panel |
| `--ef window 3.5` | Records the top-left corner for that many seconds, from a second after launch, into `files/window/` as raw RGBA frames with their times |

The gallery takes these, and a later intent reaches the one already running:

| Extra | Effect |
|---|---|
| `--es exhibit Switch` | Opens that exhibit |
| `--ef window 3 --es region 270,400,110,140` | Records that region, in dp, at two pixels per dp |
| `--ef scale 1` | Lower resolution, so a large region fits in memory |
| `--es backdropOffset dx,dy` | Moves each stage's content, to match the iPad's larger stage |

## The bench

Both apps also open on a bench: the same controls at the same places of a phone's canvas, 420 by 912 points, over the same
picture and in the same typeface, so a capture of one is compared with the other pixel by pixel.

```bash
python reference/bench/backdrops.py reference/bench/build
adb shell mkdir -p /data/local/tmp/quven-bench
adb push reference/bench/build/. /data/local/tmp/quven-bench/
adb shell wm size 1260x2736 && adb shell wm density 480
adb shell am start -S -W -n tv.quven.glass.sample/.BenchActivity --es scene glass --es backdrop hard --ef offset 0
```

The script needs `numpy`, `pillow` and `scipy`; run it before building the iOS reference, which takes the pictures along. There,
`GLASS_BENCH`, `GLASS_BACKDROP` and `GLASS_OFFSET` name the same three; `GLASS_SWEEP` (the sample's `sweep` extra) scrolls the picture by so many points a second,
`GLASS_SERIES` lists pictures to show in turn, each at the Darwin notification `tv.quven.bench.next` or, with `GLASS_ADVANCE`, after each
touch, and `GLASS_TINTS` lists the colours of the `tints` scene. `flat_RRGGBB` and `wave_x_32_90` are pictures drawn on the
spot over the whole window, for reading a colour and a displacement: a wave taken at 0, 90, 180 and 270 degrees, across and down, tells
where each pixel of a lens has its light from. `adb shell wm size reset` and `wm density reset` give the phone its own screen back.

On a tablet the canvas is an iPad's on its side, 1180 by 820 points: `wm size 2360x1640` and `wm density 320`, or `1640x2360` for one
held upright. The scenes that lay controls where an iPad does are `tabs-top`, `bars-top`, `edges-soft-top` and `edges-hard-top`; the iPad
shows them in `tabs`, `bars`, `edges-soft` and `edges-hard`.

`dialogs` raises a sheet with two heights and `tall` one with full height only. A sheet is also read on its way up: the finger draws it and
stays down while the picture is taken, since it is at the finger's height, not at rest, that it changes from glass to its opaque colour.

A phone on its side has a low window, in which an iPhone stands a scene higher: `--ef rise 228` does the same for `menus`, 180 for
`context` and 45.3 for `dialogs`.

A law of colours cannot be seen over grey, so every control is compared over a page of one colour and over the picture of many as well:
`flat_C84040` as the backdrop is a red page, `photo` the picture. `heights` lays long pieces of glass from 30 to 80 points tall, for how far
the light about a finger reaches on each.

Two scenes of the reference ask the system for a choice instead of showing a control, at the places `GLASS_PLACES` lists:
`askplaces` stands buttons that far from the window's side, each opening a confirmation, and `selections` fields at those heights,
whose selected words open a menu. `readings` does the same with words that cannot be written.

`reference/ios/driver` presses, drags, turns and photographs either device from a list of steps, and `fidelity.py` scores the captures
of both. `reference/bench/tools/frames.swift` cuts a recording into the frames about each touch.

`motion.py` scores movement by the same measure, on films of both benches under one finger. The iOS bench writes the path of every
touch to `touches.txt` in its documents, as the script `--es script` takes, so the Android bench performs the same gesture. The same path,
kept beside each film, tells when a motion begins: a busy application draws the mark of a touch up to 60 ms late. Every frame the
Apple device shows while a control moves is compared with the frames the other shows within a sixtieth of a second of it. Two films of one
Apple device scored against each other give the most a comparison can reach.

## iOS reference

Needs Xcode with the iOS 26 SDK or a later one; the readings of iOS 27 come from builds of Xcode 27. `reference/ios/build-simulator.sh` builds for the simulator. For a device, run
`reference/ios/build-device.sh <profile> <identity>`, then `xcrun devicectl device install app` and
`device process launch --environment-variables '{...}'`. ReplayKit asks once per install, and frames land in the app's
Documents. From the Home Screen the app shows the gallery; any `GLASS_` variable starts a measurement.

| Variable | Effect |
|---|---|
| `GLASS_SCROLL`, `GLASS_SCROLLS` | The scroll offset, or a comma list of offsets captured one after the other. |
| `GLASS_TAB`, `GLASS_GAP` | The bar's held entry and the space before its Search circle. |
| `GLASS_CAPTURE` | The name the frames are saved under. |
| `GLASS_RECORD`, `GLASS_TAPS`, `GLASS_REGION` | Keep a clip per press, from a second before it to this many seconds after, for this many presses, of this region (`x,y,w,h` in points). |
| `GLASS_WINDOW` | Keep every frame of the region for this many seconds, a second after launch, whatever is pressed: the way to record the gear's menu opening. |
| `GLASS_PROBE`, `GLASS_PROBE_SIZES` | Glass circles of these sizes over flat colours instead of the screen. |
| `GLASS_PROBE_GLASS` | The probe's glass: `regular` (default), `clear`, `tint:RRGGBB` or `clear-tint:RRGGBB`. |
| `GLASS_PROBE_EDGE` | The probe's circles stand astride an edge of white and black, so the blur under each is read. |
| `GLASS_SURFACE` | A system `sheet` or `alert` over stripes of colour, presented as soon as the app opens. |
| `GLASS_WIDGETS` | The system's controls on black: `1` the value controls, `2` the pickers. |
| `GLASS_PROBE_INK` | Each probe circle carries a glyph in the primary style, one in explicit white and one telling its colour scheme. |
| `GLASS_BLUR_PROBE` | Glass of thirteen sizes and shapes over a checkerboard of 40 pt cells instead of the screen; with `GLASS_PROBE_BARE` the checkerboard alone, with `GLASS_PROBE_PALETTE` cells of five greys and three colours centred on the pieces, scaled by `GLASS_PROBE_SCALE`, with `GLASS_PROBE_SET=thin` eighteen capsules of thin glass along the cells, with `GLASS_PROBE_SET=menu` a system menu's control whose open menu stands over the cells, and with `GLASS_PROBE_SET=sheet` a control presenting an empty sheet at its medium height. The sample's gallery draws the same probe for the `probe` extra (`blur`, `bare`, `palette`, `palette-thin`, and `menu` with a menu's panel where the reference's menu opens, each with `-bare`) and `probeScale`. |
| `GLASS_CONTROLS` | The system's tab bar and segmented control instead of the screen. |
| `GLASS_CONTROLS_WHITE` | Those controls over a white page. |
| `GLASS_MENUS` | A pull-down with every kind of entry, a plain menu and a card's context menu over the screen. |
| `GLASS_FRAMES` | Prints each element's frame as `FRAME <name> x y width height`, in points. |
| `GLASS_OPEN` | An exhibit that presents a dialog, such as the alert, presents it as soon as it opens. |
| `GLASS_REMOTE` | The gallery opens on `GLASS_EXHIBIT` (or the first exhibit), records itself from the first command that asks for a frame, so ReplayKit asks once a launch and never while the Mac records over the cable, and follows the Darwin notifications `tv.quven.glass.remote.show.<exhibit>`, `.save` and `.record.<seconds>` (`devicectl device notification post`); `remote-last.txt` in Documents names the latest frames, and `remote-region.txt` the region a recording keeps. A Mac can also take the screen over the cable as a capture device, with no prompt at all. |
