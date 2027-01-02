# Changelog

Versions follow Semantic Versioning.

## [4.1.25] - 2027-01-02

The movements of the controls were read again, frame by frame, beside an iPhone with iOS 27.

### Changed
- Menus: the button and its menu are one drop of glass as the menu opens and closes. The button stays in the menu's corner as a soft square of light until the menu is most of the way out, and comes back from 9 dp past its place.
- Menus: the glass takes its blur, its tone and its bend together as it grows. The page stood sharp under it until it was nearly open. Words and icons bend at its edge as the page does, and show sooner.
- Menus: the light about the finger dies away over a closing menu instead of going out. A submenu that closes with its menu shrinks ahead of it.
- Toolbar groups: a menu leaves the button that was pressed and goes back into it, while the group draws in and out around it. It left the group as a whole.
- Context menus: a card held for its menu casts a soft shadow as it grows, lets the page through for a moment as the menu opens and again on its way back, and takes half as long again to close. It was darkened under the menu.
- Tab bars: a bar that folds keeps the platter under its chosen tab until the faces have gone, and one that opens lets the platter grow out of the pressed circle. `tabsFace` therefore draws no platter of its own: remove any background you gave the chosen tab there.
- Tab bars: a finger drawn along the bar lights more of it, less brightly under the finger. The tab under the moving lens is enlarged about its own middle; it was pushed aside by up to 4 dp.
- Segmented controls: the lens grows thinner as it moves and takes time to come back to its shape. It grows two thirds as far when it crosses to an option by itself.
- Switches: the lens passes its full size once by a tenth and gathers the track as it settles. The thumb slides over fast at first and slowly at the end.
- Sliders: the thumb stands 35 ms ahead of a finger that moves, comes to rest under one that stops, and runs on when it lifts. It trailed the finger by some 20 dp.

### Fixed
- The lens drawn along a tab bar shows the page where it lies. The page stood up to 2 dp aside while the bar stretched after the finger.
- The faces of a tab bar that folds keep the colour of their words as they fade.
- The thumb of a switch and the pill of a segmented control cast no shadow. They had that of a slider's thumb.

## [4.1.24] - 2027-01-01

### Changed
- The light under a finger is there 60 ms after it lands, and spreads as it dies away, up to five times as far, on one spring. It took 96 ms and faded where it stood.
- A tab bar follows the finger that draws its lens by about a hundredth of the way, and lengthens a little with it. It stood in its place.
- The page shows sharp through a menu from the moment it starts to close. It blurred more for 40 ms before it cleared.
- A button that opens a popover or a confirmation keeps its size as the panel sets off. It went on growing for 160 ms after the tap.
- A submenu that closes with its menu shrinks into the middle of the button at the menu's own pace, its glass gone before the menu's. It ran ahead, towards a point beside the button, and its edge stayed to the end.
- White letters under a menu that opens or closes keep their light until its glow is well in, and have it back before the glow is gone. They stood some 20 levels of 255 too dark.
- The rows of a menu that closes leave about 20 ms later, with its tone. They were gone before the glass had begun to clear.
- The lens of a segmented control rises sooner and keeps its height as it moves. It grew taller as it stopped.
- The thumb of a switch or a slider turns white again 55 ms later, once its lens has begun to settle. It faded in over the lens.

### Fixed
- A menu turned back half way goes on from the very shape it had. The lean of its body and the button's own glass jumped.
- A button that left the screen with its panel open no longer comes back without its press.
- A switch, a slider or a segment touched and let go within one frame stayed up in its lens for good.

## [4.1.23] - 2027-01-01

### Added
- `QuvenGlassBarMinimizer.leaning`, for the new `leaning` of `QuvenGlassMinimizingBar`: the bar draws in by up to 4% with the content that scrolls, before it folds.

### Changed
- The lens of a slider, a switch, a segmented control or a tab bar gives as it moves: longer and thinner when it sets off, shorter and taller when it stops. That of a tab bar does so under the finger and as it crosses to a tapped tab alike, its platter for half a second after. They kept one size.
- The platter under the lens of a tab bar, and the pill under that of segments, fade evenly as the lens rises and come back as it settles, and the edge of the lens comes in with its lift. In a tab bar each was there or gone at once.
- The lens of a tab bar stands before it grows taller than the bar, and is taller all along its way. It was no taller until it neared its tab.
- The lens of a tab bar settles as soon as the finger that drew it lifts. It stayed up until its tab had come to rest.
- The lens of a switch that is tapped rises from the moment the finger lifts, and its thumb is white again 50 ms sooner. It rose from the first frame drawn after it.
- A popover, a menu and a tab bar are drawn by a lighter program, for the two surfaces they join. The first of them after an installation kept the screen still while the program for four was prepared.
- A menu opens on one spring, of 0.36 s, whatever its height, and closes on one of 0.55 s. Each side of it had a pace of its own.
- The glass of a menu that closes clears before it goes: its tone and the bend of its edge first, then its blur, so the page shows sharp through it. A menu that opens does the reverse, and an open submenu clears with its menu. The glass faded as a whole.
- The button of a menu that opens leaves its own lit glass on the corner of the panel, where it blurs away. The panel took its place at once.
- The button of a menu that closes comes back before the panel is gone, and passes its place a little away from the menu as it lands. It came back at the end.
- The rows of a menu start a quarter larger than they are as it opens, and have faded 77 ms after it starts to close. They started a tenth larger and took 130.
- The glass of a menu that closes and that of its button are joined by a neck until the one has gone into the other. The two were drawn over each other.
- The pill of a segmented control follows the finger that drags it on a spring, and turns into its lens after it has set off. It kept under the finger, and was a lens at once.
- The lens of a tab bar keeps the distance it had from the finger that draws it, falls behind as it sets off and runs ahead as it stops, under a finger and by itself alike. Its middle jumped under the finger and stayed there.
- A lens that grows taller keeps the roundness of its corners. Its ends were half circles at any height.
- A popover and a confirmation set off sooner, and their words arrive sharp, a destructive one in the colour it has at rest. They were blurred on the way.
- A glass button grows a moment after it lights, and passes its size by less.
- A tab bar folds after 64 dp of scrolling, as that of iOS 27 does. It folded after 20.
- The circle a tab bar folds into lights under the finger as a glass button does. It turned grey, and kept the whole bar grey as it opened.
- The accessory of a folded bar rises over the tabs as the bar opens. They covered it.
- The tabs of a folding bar blur and fade where they stand, and the bar's accessory comes down under the glass of its tabs. The tabs shrank, and the accessory came down over them.

### Fixed
- A sheet that opens, or is drawn below the lowest height it rests at, slides whole on a phone held upright. It grew out of the foot of the screen, its foot in sight from the start.
- Glass in a layer that is scaled, such as by `graphicsLayer`, shows what lies under it where it lies. It was drawn as if the layer kept its size.

## [4.1.22] - 2027-01-01

### Changed
- Every movement is counted from the time the finger lands or lifts. The count started with the first frame drawn after it, up to four frames later.
- Buttons, switches, segmented controls, menus, popovers and confirmations start when those of iOS 27 do. A menu takes as long as the system's to close.
- A menu that opens grows round out of its button, whatever its height. A tall one shot down to most of its height first.
- The thumb of a `QuvenGlassSlider` sets off once the finger has gone 20 dp and then moves 0.93 dp for each of its own. Thrown, it slides on and slows to a stop, and only then is `onValueChangeFinished` called. It stood under the finger and stopped with it.
- The lens of a tab bar grows taller than the bar as it nears its tab. It rose to its full height at once.
- The package has a baseline profile: Android compiles the code of the first movements when the app is installed.
- Compiled with Kotlin 2.4.21 and Compose BOM 2026.09.00, up from 2.4.0 and 2026.06.01.

### Fixed
- A press outside a menu closes it while its submenu is open. Since 2.28.0 the press did nothing, and only Back or a choice closed the two.
- The controls under a `quvenGlassSource` receive their presses where the source itself draws nothing that takes them. The source kept them.
- Coloured words in an alert or confirmation keep their colour while it opens. They were white until it was open.

## [4.1.21] - 2027-01-01

### Added
- The library adds its licence notice to your app, as `META-INF/tv.quven.glass/LICENSE`, and its version, as `META-INF/tv.quven.glass_glass.version`. You had to add the notice yourself.

## [4.1.20] - 2027-01-01

### Changed
- `QuvenGlassSheet` fades to its opaque colour after 48% of the way to full height, as on iOS 27. The opacity followed the finger from 45% to 85% of the way.
- The screen behind a `QuvenGlassSheet` is dimmed by 0.48 at half height and at full height. It reached 0.85 at full height.
- A `QuvenGlassSheet` with `Large` as its only detent is opaque and as wide as the window while it rises. It started as glass, 8 dp inside the edges.
- On a tablet, a `QuvenGlassSheet` with `Large` as its only detent is a centred card of 580 by 660 dp, as on iPadOS 27. It filled the height of the window.
- The opaque colour of a `QuvenGlassSheet` is `#1C1C1E` on a phone and `#141912` on a tablet. It was `#1B1A1D` on both.
- Toolbar groups are 10.6 dp apart. They were 13 dp apart.

### Fixed
- The lower corners of a `QuvenGlassSheet` are square at full height. On phones with small screen corners the screen behind it showed there.
- A `QuvenGlassSheet` stays at its detent when the window changes size or its insets arrive late. It stayed at the old position.
- The lens of tab bars and segmented controls draws the coloured arcs iOS 27 has at both ends.

## [4.1.19] - 2026-12-31

### Added
- `Modifier.quvenGlassLabel`, the white of the entries of a tab bar that are not chosen: with a third of the light of the glass under it, as on iOS 27.

### Changed
- `QuvenGlassSheet` on a phone has the measures of iOS 27: it rests a little lower and nearer the sides, the corners at its foot run along the screen's, and all it holds is drawn 4% smaller until it is drawn up to full height.
- The content of a `QuvenGlassSheet` on a phone starts 24 dp below its top, as on a tablet. It started 16 dp below.

### Fixed
- A sheet over artwork of several colours no longer turns pale: it takes no light from what lies far about it.

## [4.1.18] - 2026-12-31

### Added
- `QuvenGlassTrackFeel.CompactTabBar`, the feel of the tab bar iOS 27 draws on a phone on its side: 44 dp tall, each glyph beside its name.

### Changed
- On a phone on its side a `QuvenGlassSheet` covers the window at every height, black and without a grabber, and is drawn down in the corners of the screen.
- On a phone on its side the menu of a `QuvenGlassContextMenuBox` stands at the side of its card, their tops level, and the card keeps its size. It stood under the card, which shrank to leave it room.
- Menus, popovers and lifted cards keep off the camera at the side of a phone on its side. They kept a fixed distance from the edge of the window and could open under it.

## [4.1.17] - 2026-12-31

### Changed
- Ink drawn with `quvenGlassInk`, as a chosen tab's or a destructive action's, takes from the glass under it as much of each colour as the ink itself has. It took the glass's luminance, so a blue tab came out too light over red, green or yellow.
- A tab bar held under a finger, and any long piece of plain glass, turns deeper in the colours of the page all along as it lights. It paled.
- The light about a finger on a long piece of glass reaches as far as the piece is thick, and a thicker one lights less elsewhere and grows less, as on iOS 27. It reached 53 dp on every bar and every long button, too far on those of 34 and 44.
- The chevron of an open `QuvenGlassDisclosureGroup` stands a pixel lower on a phone, as on iOS.

## [4.1.16] - 2026-12-31

### Changed
- The bright line at the rim of regular glass is a mirror of the page outside it, as on iOS 27: it shows what lies a fifth of the glass's height away, its colours enriched, and covers the glass as far as it is bright. It was light added to the glass, which took its colour from 5 to 17 dp away at every size.
- On a tablet the rim is as bright as an iPad's, 0.78 of a phone's.
- The rim of menus, popovers, sheets and alerts is 0.86 as bright as that of small glass, and an alert's is hardly lit at its sides. On a tablet a menu's rim is dimmer still, as on an iPad: `QuvenGlassRim.onTablet`.

## [4.1.15] - 2026-12-31

### Changed
- A held lens, on a switch, a slider, segments or a tab bar, has a dark line all round it, as on iOS and iPadOS 27: 0.6 dp wide on a phone and 1 dp on a tablet, in the colours of the page under it. The line was all but missing on a switch and on segments.
- A held lens narrows what it shows along its length as well as across it, down to its middle line, and ends at the rectangle it stands in. Words under held segments stood up to 0.45 dp too far out.
- The lens of a tab bar is 16 dp wider than its tab. It was 16.9 dp wider.
- The colours of a held lens part along its edges by one law, read on iPhones and iPads upright and on their side: on a screen that lies on its side red and blue change places. `partingSides` of a `QuvenGlassLens` sets how far they part along the short edges, and `partingAgainst` is 0.3 by default.
- The words of a held tab bar are enlarged with it as one picture, so they grow without jumping between pixels.
- The rim of held segments catches as much light as that of any lens.
- `QuvenGlassDatePicker` cuts its columns to whole pixels, so its days stand where an iPad has them on a tablet, and the names of the days stand in the middle of exact sevenths.
- What is written in a `QuvenGlassTextField` is drawn as heavy as its placeholder and the library's other words; it was 6% heavier.
- The actions of a text menu stand 15.5 dp from the lines between them, as on an iPhone and an iPad. They stood 17 dp from them. The names at the head of the expanded menu are in medium, and on a tablet of 11 sp, `QuvenGlassMenuMetrics.paletteLabelSize`.
- The glyph of a button stands 8 dp from its label. At 7.7 dp a tablet drew the button a pixel narrower than an iPad.

### Fixed
- The text menu stays inside the window for words near its end. It was held off the start alone, so for those it ran out of the screen. It now stands across the window where iOS and iPadOS stand theirs.
- On a tablet held upright a `QuvenGlassSheet` at half height is 0.56 of its full height, as on an iPad. It had the height of one on its side, about 200 dp less.
- The thinnest glass softens what lies under it on every screen. Below 450 dpi, which is most phones and tablets, its blur was too fine for Android to draw and the page came through with hard edges.

## [4.1.14] - 2026-12-31

### Added
- `optionWidth` of `QuvenGlassSegmentedTrack` gives each option a width of its own, as the tabs at the top of an iPad's window have. The pill takes the width of the option it moves to.
- `QuvenGlassTrackFeel.TopTabBar` is the feel of the tab bar at the top of an iPad's window: it grows 16 dp under a finger, its lens leaves the words at their size and crosses sooner than a phone's, and a tab takes the colour of the chosen one as soon as it is touched.

### Changed
- A popover or a confirmation stands above its control, below it, after it or before it, whichever moves it least to stay in the window, as on iOS and iPadOS 27. It stood above or below, on the side with more room, before.
- The colours of a held lens part along the axes of the panel, as Apple's do. On a screen that lies on its side, red and blue change places.
- The menu of a text selection stands on the side with more room between the bars and the keyboard. It stood above wherever it fitted before.
- On a tablet a popover and a confirmation have the corners of iPadOS, 34 dp, and menus come within 8 dp of the window's sides. The menu of a text selection is the capsule of an iPhone, with a menu 236 dp wide behind its chevron.
- On a tablet a menu and the second menu beside it stand 1.1% smaller while both are open, as on iPadOS 27.
- `QuvenGlassScrollEdgeStyle.Hard` stays sharper near its line: its wide blur fades within 58 dp of it. `Soft` reaches less far under a bar shorter than 80 dp.
- A confirmation that says no more than its title sets it in the middle, its actions 2.5 dp nearer.
- On a tablet the rims of glass are lit by 0.72 of a phone's, as on an iPad.
- A `QuvenGlassButton` with a glyph and a label is 1 dp wider after the label, as on iOS 27, and regular and large ones are 0.07 dp taller.

## [4.1.13] - 2026-12-31

### Added
- `QuvenGlassSubmenuForm` says how the menu an entry opens stands to its own: over the row, as on an iPhone, or beside the menu, as on an iPad. The layout of the menus picks it, so a tablet's now open beside.
- `QuvenGlassRim.below` sets how strong the light from below is on the rim, as a share of the one from above.
- `dividerHeight` and `dividerBelowHead` of a menu's metrics set the line between two sections and the room under the head of a submenu.
- `yields` of a frost sets how far the picture under glass gives way to its glow where the glow is the darker, and `together` how far the two are mixed before the glass tones them.
- `touchBySize` of a style sets how far the light of a press depends on the size of the glass.

### Changed
- A menu held under a finger lights about it over 90 dp and draws a capsule of added light on the row, which waits 150 ms, appears over 220 and glides from row to row. It washed the row in white before.
- An alert and a sheet light about the finger, less than a menu does. The held half of a stepper turns dark instead of light.
- The line between two sections of a menu is 1 dp tall at 8% white, in place of one pixel at 18%.
- Glass from 140 dp tall gains the light and the deep colour of what lies up to 0.4 of its shorter side away, where that outshines the page under it, and glass up to 70 dp none. It took a glow of 56 dp at every size before.
- The menus of a tablet are 224 dp wide, wider only where an entry opens a second menu.
- On a tablet a sheet stands 25.5 dp off the foot of the window and 426.5 dp tall at half height, 32 dp off the top at full height, with a grabber of 60 by 4 dp, and a confirmation is 288.5 dp wide, as on iPadOS 27. A card is lifted by 0.133 on both.
- `QuvenGlassMenuHost` makes the menus' glass out of the style it is given, which no longer has to be a menu's.
- A menu keeps 27 dp off the sides of a phone, as iOS 27.3.1 does, and 16 off those of a tablet; `windowInset` of its metrics sets it. It kept 16 on both.

### Fixed
- White letters under glass up to 100 dp tall keep the light and the colour the iPhone gives them. They were up to 28 levels of 255 too dark, and up to 59 off at an opacity of 0.
- The rim of menus, sheets and alerts shows its two lights, as any glass of iOS 27 does. A bright line of what lay outside covered them.
- A confirmation that says no more than its title sets it in plain weight, as iOS does.
- The glow under glass is blurred in steps the system never rescales. Versions 14 and 17 of Android put a wide blur back up to ten levels of 255 apart.
- In an open submenu the entries stand closer to the head, and the menu behind loses most of the light along its foot.
- A menu held off the foot of the window still counts as rising from its control. Its entries were listed the other way up.

## [4.1.12] - 2026-12-31

### Added
- `QuvenGlassSidebarForm.Docked` stands a sidebar flush with the window's edges, as iPadOS 27 does: `form` of `QuvenGlassSidebar` and of `QuvenGlassSplitView`. The detail fills the window and `sidebarCover` tells it how much of its start is covered. The floating form stays the default.
- `far` of a style, a `QuvenGlassFar`, takes the light of the whole screen about the glass, its colour where the glass is dark.

## [4.1.11] - 2026-12-31

### Added
- `around` of a frost sets how far about the glass the page has a part in its glow.

### Changed
- Glass takes its glow from the page under it and a margin about it, 16 dp up to 62 dp tall, 36 at 100 and 90 from 170. What lies further off throws no colour on it.
- Glass taller than a bar takes in the light of the whole screen the more the taller it is, all of it from 200 dp. It took none up to 100 dp and all of it from 170 before.
- The edge of regular glass bends over a quarter of its shorter side, 0.24 of it before, and shows what lies up to half of it further in, 0.54 before.
- Each colour goes through a held lens of its own, the red's smaller and the blue's larger, as in an iPhone's, in place of a bend stronger for one than for the other.
- Coloured ink on glass is drawn once and laid down as a picture, in place of three times. A held lens magnifies the letters of a tab as softly as the system does.

### Fixed
- Near the edge of a held lens a pixel is the mean of what falls under it. Read at one place, a rim that shrinks the page was all sharp grains.
- The options of a track, such as the tabs of a bar, each stand at their exact place too. Two of four tabs were half a pixel off.
- A held lens stands at its exact place, between two pixels where that is where it falls. Rounded to the nearest one, it showed other colours along its whole rim.

## [4.1.10] - 2026-12-31

### Added
- `tintFollows` of a style sets how far a tint follows the light about it, from 0, a flat fill, `touchSpares` how much less of a press's light a light colour takes, and `touchDeepens` how much deeper a long piece turns in its own colour.
- `outset` of a lens starts its bend a little outside the edge that shows, and `shines` of a rim sets its bright line apart from its dark one.
- `paletteHeight`, `paletteIconCentre` and `paletteLabelCentre` of a menu's metrics place a row of actions side by side.

### Changed
- The menu of a text selection is the one of iOS 27 on a phone: one capsule, and a chevron that opens every action in a menu, in place of pages.
- Interactive glass grows under a finger, the less the thicker it is, and its light follows its thickness.
- A prominent button lights about the finger in its own colour.
- A pull asks for its reading once, as the page passes 181.5 dp with the finger still down, no longer when it is let go past 140. All the spokes are alike there, and the wheel takes half a turn as it begins.

### Fixed
- A tint follows the blurred light about it and gains a part of its own luminance: a dark tint stays dark over a bright page, and no text shows through. An exact grey lets the page through, as the system's does.
- The rim of a held lens is as bright as that of any glass, no longer brighter by two thirds.
- A held lens parts the colours of its whole bend, so lines along its edge are soft as on an iPhone, and a larger lens gathers a little more.
- The line at the edge of regular glass mirrors a wider strip of the page, 3.5 to 19 dp outside it, so it is no longer lost over white beside black.
- The options of a segmented track each stand on the pixel nearest their place. A gap of a fraction of a pixel added up along the row, up to half a dp away from the pill.
- A button up to 118 dp long lights as a control, no longer up to 108.

## [4.1.9] - 2026-12-31

### Added
- `spread`, `spreadWidth`, `parting` and `partingWidth` of `QuvenGlassLens` draw a lens that gathers what lies about it and shows a spectrum along its edge.
- `rimShade` of a style draws the shade of a lens's outline, `rings` of a rim its dark line all round, `evens` how far its light keeps one strength over dark and bright, and `pressLight` the light a press adds everywhere.
- A press from a keyboard or a remote lights the glass where it falls.

### Changed
- A pressed button, a toolbar's group, a tab bar and interactive glass light about the finger by one rule: a piece longer than 108 dp lights less than a control, and a panel less still.

### Fixed
- The lenses of a held switch, slider, segment and tab bend the page and their track together, sharply and by the iPhone's own law. The names of the tabs and of the segments stand over the lens, unbent.
- A pressed tab bar grows whole, its entries and its lens with it, and lights where it stands in a container.
- Pressed glass keeps the bend and the blur it has at rest.
- The ink of a chosen tab and of a destructive action keeps three fifths of the light under it, no longer half.
- `quvenGlassInk` no longer leaves black pixels about the ink over a coloured ground on a Mali GPU.
- The page shows through the gap about the knob of an open circular gauge, which was painted black.

## [4.1.8] - 2026-12-31

### Added
- A toolbar group takes its `place`: at the foot of a page its buttons are 48 dp, as on an iPhone.

### Fixed
- Under a soft scroll edge the content darkens and blurs as on an iPhone with iOS 27, without a dark lip. A hard edge is a band of dark glass that ends on a sharp line; give `quvenGlassScrollEdge` a colour to hide the content as before.
- Two surfaces of a container join through a thinner neck, whose rim is as wide as elsewhere and which shows no crease.
- The minimized bar and its accessory are 48 dp tall, the accessory 8 dp above the resting bar and 14 dp from the minimized circle.
- The actions of a swiped row share one width and a regular weight, and the row's end is a half circle.
- `quvenGlassInk` adds half the light of what lies under a glyph and none of its hue.
- A badge is 18.3 dp tall and starts at the same place over its symbol whatever it says.

## [4.1.7] - 2026-12-30

### Added
- `quvenGlassSource(backdrop, over)` records a node together with the page it stands on, so a second piece of glass can stand over the first.
- `QuvenGlassToolbarMenu` stands in a `QuvenGlassToolbarGroup` beside its buttons and opens a menu out of the whole group.
- `clouded` gives a style one blur and one tone at every size, for glass that has to be read over text.

## [4.1.6] - 2026-12-30

### Added
- `QuvenGlassRim`, the `rim` of a style: what the light at the edge of glass shows. `Frosted` mirrors the page outside the glass, `Clear` heightens what the glass bends, `White` is plain light.
- `quvenEvenInk` draws a text style's letters as heavy as an iPhone does, where Android thickens light ones. The library's own words use it.

### Fixed
- A submenu of a menu that rises from its control rises with it, its entries from the foot up, and shows through its glass the menu under it, which stands back a little towards its control. The chevrons of menus are smaller and nearer the edge.
- The bright line at the edge of regular glass reflects what lies 4 to 17 dp outside it, as on an iPhone with iOS 27, and takes its colours; clear glass has a stronger one, coloured by what it bends.
- Light bends round a corner towards the corner's centre, and the ends of capsules turn into their sides as iOS draws them.
- The dark line outside glass darkens the page under it and no longer takes the glass's tint.
- The activity indicator fades over four spokes, steps by half a spoke and turns in 0.8 s. Under a pull its spokes light one after another.
- Clear glass blurs less the larger it is, and the sharpest regular glass softens an edge by one pixel.
- Toolbar buttons are 44 dp wide and 54 dp apart; a group of three or more is 3 dp narrower for each button past the second.
- A calendar's numbers stand at the exact middle of their cells, each of which takes the press whole; today's disc is fainter, and the chevrons have the shape of the system's.

## [4.1.5] - 2026-12-30

### Added
- `glyph` of `QuvenGlassMenuColors` colours the glyphs of a menu's rows, as an application's accent does on an iPhone.

### Fixed
- A phone's menu keeps its 250 dp whatever its names, and a long one runs on to a second line.

### Changed
- The largest widgets are split into smaller ones, and the minimizing bar and the bar with Search share the code that places the accessory. The public API is unchanged but for the new colour.

### Performance
- A bar composes as it leaves its rest and as it comes back to it, and never on the way.

## [4.1.4] - 2026-12-30

### Fixed
- The corners of glass run into its sides without a break, as Apple's continuous corners do; capsules stay round.
- Swiped rows lift off the page, their ground lighter and their end round, and each action grows out of its own middle once the row has cleared it, as on an iPhone with iOS 27. Actions are as wide as their names.
- Pull to refresh follows the finger as far as on an iPhone and asks for the reading at 140 dp; its wheel is 29 dp across.
- A button lets go of its light as soon as its popover leaves it.
- Words stand where the system puts them in alerts, confirmations and the choices of a phone's menu.
- Large glass takes a little more of its light from far around.

## [4.1.3] - 2026-12-30

### Fixed
- The lens of a tab bar stands over the page, the bar and its entries together, as on an iPhone with iOS 27: it bends the bar's own edge, keeps its dark platter until it has lifted, and colours the entries inside it alone. The white ring around it is gone.
- The thumb of a switch or a slider lifts the moment a finger touches it, even for the shortest tap, into a lens that spreads and casts a shadow.
- The pill of a segmented control stays until the finger lifts; the option under the finger fades meanwhile.
- The page control blurs the whole of what lies under it, mirrored at its edges.
- A disabled menu entry is as faint as the system's, and the sections of a phone's menu stand as far apart.
- The symbols of a toolbar are drawn at their own 24 dp, and the days' names of a calendar stand over their days.

### Performance
- A tab bar's lens draws its first frames without a pause and composes nothing as it moves.

## [4.1.2] - 2026-12-30

### Added
- `QuvenGlassConfirmationDialog` can stand beside the control that asked, as a popover over a screen that is not dimmed, as on an iPhone with iOS 27.
- `quvenGlassInk` draws words or a glyph as ink that takes on the light of the glass under it.
- `haze` of `QuvenGlassFrost` sets how much of the wide blur comes from much farther around.

### Fixed
- Popovers, context menus and submenus move as on an iPhone with iOS 27: one body of glass grows from the control's edge, from the middle of the card or from the row, its words growing with it.
- The glass of a context menu shows the card it passes over.
- A held card grows by 8% and opens its menu after 800 ms, or after the system's long press if longer; once lifted it stays 20 dp inside the screen's sides.
- Alerts and sheets open and close on the system's springs.
- Large glass takes on the light of the whole screen around it.
- The lines and the insets of an alert follow iOS 27, and the last word of its message never stands alone.

### Deprecated
- `keepsSource` of `QuvenGlassMorph`: a panel that points at its control is a `QuvenGlassPopover`.

## [4.1.1] - 2026-12-30

### Fixed
- Popovers and context menus stood lower than they should by the height of the status bar, and a popover could cover its control.
- A menu or popover whose control stands below the middle of the window opens upwards, and a popover's panel and point always take the same side.
- An alert is centred between the system bars and above the keyboard.
- A menu opens out of its button and closes back into it as one body of glass, frame by frame as on an iPhone with iOS 27; one turned back on its way goes on from where it is. It closes as the finger lifts.
- Pressed glass lights as brightly over colours and greys as over black.
- Rows, checks, dividers and corners of a phone's menu follow iOS 27.

### Deprecated
- `stretches` of `quvenGlassAnchor`: a control no longer stretches as its glass lands.

## [4.1.0] - 2026-12-30

### Added
- `QuvenGlassIconButton` can be a circle, with `circular`.
- `tabTone` and `tabMist` of `QuvenGlassStyle` set what the pill of a tab bar's chosen entry makes of the glass under it.

### Changed
- The chosen entry of a tab bar blurs the glass under it, darkens it and deepens its colours, as on an iPhone, in place of a black veil. `tabPlatter` is transparent by default and still lies over it.
- The stepper, progress bar, gauge, page control and text field wear the see-through fills of the system, so they take on what they stand over. The page control blurs what lies under it.
- A button that answers nothing keeps its glass whole and dims its ink, and a prominent one trades its tint for grey.
- Sizes follow an iPhone with iOS 27: switch and slider thumb, mini button, large activity indicator, segmented control, toolbar group, calendar and disclosure group, whose content is centred.
- `optionWidth` of `QuvenGlassSegmentedControl` is the width of its pill; an option takes 4 dp more.

## [4.0.0] - 2026-12-30

### Changed
- The edge bends the backdrop as Apple's glass does since iOS 27: a quarter of a circle, up to 20 dp wide, whose rim shows what lies up to 60 dp further in. `lens` of `QuvenGlassStyle`, a `QuvenGlassLens`, replaces `refraction`, `edgeWidth`, `cornerRefraction`, `cornerWidth` and `lensCurve`.
- The lens bends the near-sharp picture of the backdrop alone; the wide blur around it stays in place, so content scrolling under the glass moves as it does on an iPhone.
- `QuvenGlassTone` is `lift`, `depth`, `gain` and `saturation`; `power` is gone. `QuvenGlassFrost` also says how the wide blur shares in colour, shade and contrast.
- The rim catches a light from above and one from below, over a tint too, and a dark line stands outside it at the sides. Larger glass casts a deeper shadow; clear glass casts none.
- Clear glass shows the backdrop at its own size. Neither clear nor regular glass parts red from blue along its edge.

### Performance
- The wide blur is drawn once for a backdrop and shared by every surface over it, and what is the same for all the pixels of a surface is worked out once. A tab bar over scrolling content takes 14 ms a frame on a Moto g73.

## [3.1.2] - 2026-12-30

### Fixed
- A `QuvenGlassContainer` with more than four surfaces no longer leaves the fifth and later ones undrawn: each of them draws on its own.

## [3.1.1] - 2026-12-30

### Fixed
- The chosen tab of `QuvenGlassMinimizingBar` stands on `tabPlatter`, as it does in the bar with Search beside it.

## [3.1.0] - 2026-12-30

### Added
- The activity indicator, progress bar, stepper, page control, linear and circular gauges, rounded-border text field, disclosure group, badge, wheel picker, date picker, swipe actions, pull to refresh and confirmation dialog, each measured on an iPhone with iOS 27 and reachable with a screen reader.

## [3.0.0] - 2026-12-30

### Changed
- The material is Apple's Liquid Glass of iOS 27, measured on an iPhone: a tone that lifts dark content and holds bright content down while keeping its colour, and a near-sharp blur under a wide one. `QuvenGlassStyle.Standard` is Apple's default opacity, and `withOpacity` takes any level of the system's slider.
- `QuvenGlassTone` is now `lift`, `depth`, `power` and `saturation`, and `blur` and `thickBlur` of `QuvenGlassStyle` became the frosts of thin, thick and large glass. Code that copied a tone or a blur needs the new properties.
- Glass no longer turns light over a bright page unless its material carries a `QuvenGlassAdaptation`, as iOS 27 keeps its dark appearance.
- A tab bar's chosen entry stands on a black platter, as iOS 27 draws it, also in a bar with Search beside it. `tabPlatter` of `QuvenGlassStyle` sets its colour.

## [2.36.0] - 2026-12-28

### Changed
- A segmented control with a pill colour of its own now draws the pill under its labels, which remain readable. The pill still fades into the lens as the system grey does.

## [2.35.0] - 2026-12-28

### Added
- `QuvenGlassSegmentedControl` takes a `pillColour`, so that an application can mark the chosen segment with its accent. The default remains the system grey.

## [2.34.0] - 2026-12-27

### Added
- `QuvenGlassMenuChoice` takes a `detail`, a second and smaller line under the name of a choice, such as the direction of the order in force.

## [2.33.2] - 2026-12-27

### Fixed
- A menu row whose name is wider than the widest menu now continues on a second line, where it used to end in an ellipsis.
