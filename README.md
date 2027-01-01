<img src="docs/assets/header.svg" alt="Quven Glass over television colour bars" width="100%">

# Quven Glass

[![Version](https://img.shields.io/github/v/tag/quventv/quven-glass?label=version)](https://github.com/quventv/quven-glass/tags)
[![Licence](https://img.shields.io/github/license/quventv/quven-glass?label=licence)](LICENSE)
![Kotlin 2.4](https://img.shields.io/badge/Kotlin-2.4-7F52FF?logo=kotlin&logoColor=white)
![Compose BOM 2026.06](https://img.shields.io/badge/Compose%20BOM-2026.06-4285F4?logo=jetpackcompose&logoColor=white)
![minSdk 26](https://img.shields.io/badge/minSdk-26-3DDC84?logo=android&logoColor=white)
![Liquid Glass from API 33](https://img.shields.io/badge/Liquid%20Glass-API%2033%2B-3DDC84)
![Last commit](https://img.shields.io/github/last-commit/quventv/quven-glass)

Apple's Liquid Glass for Jetpack Compose: one AGSL program over `GraphicsLayer` and `RenderEffect`, with no other effect
library. Its material was [measured on an iPhone with iOS 27](docs/measured-model.md), at the three levels of Apple's
Liquid Glass opacity, and its motion and controls on an iPad and an iPhone.

## Side by side

At the left an iPhone Air with iOS 27, at the right this library on a Moto g73. Both draw the same controls at the same places over the
same picture. The figure is the share of a control's pixels that match the iPhone's: a pixel matches
when a colour within a CIEDE2000 difference of 5 lies at the same place or up to two pixels, two thirds of a point, away.
[`fidelity.py`](reference/bench/fidelity.py) takes it. Of 193 controls, open and held states 193 score at least 96%. The lowest is at 96.5% and the average at 99.0%.

**Glass from 28 to 170 dp**, 98.5% to 100.0%

<img src="docs/assets/gallery/glass.webp" alt="Pieces of glass of thirteen sizes over the same picture on both phones" width="100%">

**Buttons**, 98.0% to 99.9%

<img src="docs/assets/gallery/buttons.webp" alt="Plain and tinted glass buttons in every size on both phones" width="100%">

**Controls**, 96.5% to 100.0%

<img src="docs/assets/gallery/controls.webp" alt="Switches, sliders, segments, a stepper, bars and gauges on both phones" width="100%">

**Tab bar**, 99.5%

<img src="docs/assets/gallery/tab-bar.webp" alt="The tab bar over a checkerboard on both phones" width="100%">

**Tab bar under a finger**, 97.1% to 98.6%

<img src="docs/assets/gallery/tab-bar-held.webp" alt="The tab bar with a finger on an entry and its lens over it, on both phones" width="100%">

**Menu**, 99.3%

<img src="docs/assets/gallery/menu.webp" alt="An open menu with choices on both phones" width="100%">

**Submenu**, 98.7%

<img src="docs/assets/gallery/submenu.webp" alt="A submenu open over its menu on both phones" width="100%">

**Context menu**, 97.1%

<img src="docs/assets/gallery/context-menu.webp" alt="A card lifted over the dimmed screen with its menu on both phones" width="100%">

**Alert**, 98.4%

<img src="docs/assets/gallery/alert.webp" alt="An alert on both phones" width="100%">

**Popover**, 96.7%

<img src="docs/assets/gallery/popover.webp" alt="A popover pointing at its button on both phones" width="100%">

**Sheet**, 99.5%

<img src="docs/assets/gallery/sheet.webp" alt="A sheet at half height on both phones" width="100%">

### On a tablet

At the left an iPad with iPadOS 27, at the right this library on an Honor tablet with the same canvas, taken and compared in the same way.

**Confirmation beside its control**, 99.5%

<img src="docs/assets/gallery/tablet-confirmation.webp" alt="A confirmation that stands beside its button on both tablets" width="100%">

**Menu with its second menu beside it**, 98.7%

<img src="docs/assets/gallery/tablet-submenu.webp" alt="A menu and the second menu that opens beside it on both tablets" width="100%">

**Sheet at half height**, 99.8%

<img src="docs/assets/gallery/tablet-sheet.webp" alt="A sheet at half height in the middle of the window on both tablets" width="100%">

### In motion

Recorded on the Moto g73.

| Menu and submenu | Context menu |
|---|---|
| <img src="docs/assets/gallery/menu-motion.webp" alt="A menu grows out of its button and a submenu out of its row" width="100%"> | <img src="docs/assets/gallery/context-menu-motion.webp" alt="A held card lifts and its menu grows out of it" width="100%"> |

<img src="docs/assets/gallery/tab-bar-motion.webp" alt="A finger drags the lens of the tab bar from one entry to another" width="60%">

## Requirements

| | |
|---|---|
| Liquid Glass | Android 13 (API 33). Android 8 to 12, and any device that cannot build the shader, draw a static frosted material with the same API |
| Toolchain | Kotlin 2.4, Compose BOM 2026.09, Java 17 |
| `compileSdk` of your app | 37 or later |

## Install

The library is not on a public Maven repository yet. Build it once:

```bash
git clone https://github.com/quventv/quven-glass.git
cd quven-glass
./gradlew :glass:publishToMavenLocal   # needs ANDROID_HOME or local.properties
```

Add `mavenLocal()` to your repositories, then:

```kotlin
implementation("tv.quven.glass:glass:4.1.24")
```

To commit the artefact to your app instead, publish with
`./gradlew :glass:publishReleasePublicationToQuvenRepository -PquvenGlass.repository=/path/to/app/third_party/maven`
and add that folder as a Maven repository.

## Quick start

Mark the content as the backdrop's source and draw the glass after it, as a sibling. Glass placed inside its own source
falls back to the static material.

```kotlin
@Composable
fun Screen() {
    val backdrop = rememberQuvenGlassBackdrop()
    Box(Modifier.fillMaxSize()) {
        Catalogue(Modifier.fillMaxSize().quvenGlassSource(backdrop))

        CompositionLocalProvider(LocalQuvenGlassBackdrop provides backdrop) {
            val presses = remember { MutableInteractionSource() }
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .size(48.dp)
                    .quvenLiquidGlass(LocalQuvenGlassBackdrop.current, shape = CircleShape, interactionSource = presses)
                    .clickable(interactionSource = presses, indication = null) { },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Settings, contentDescription = "Settings", tint = Color.White)
            }
        }
    }
}
```

The icons in these examples come from `material-icons-core`, which the library itself does not need.

## Components

| Component | API | Behaviour |
|---|---|---|
| Surface | `Modifier.quvenLiquidGlass` | Any shape; swells under a press |
| Container | `QuvenGlassContainer` | Up to four surfaces inside it melt together when close |
| Tab track | `QuvenGlassSegmentedTrack` | Glass track with a sliding pill; drag with `onDraggedTo`. Its `feel` is `TabBar` at the foot of a phone, `TopTabBar` at the top of a tablet, `CompactTabBar` on a phone on its side; draw the chosen entry with `quvenGlassInk`, the others with `quvenGlassLabel` |
| Segmented control | `QuvenGlassSegmentedControl` | The flat control used inside a page |
| Search bar | `QuvenGlassSearchMorph` | The tab bar turns into a search field |
| Minimizing bar | `QuvenGlassMinimizingBar` | The tab bar folds into a circle on scroll, with an optional accessory above |
| Scroll edge | `Modifier.quvenGlassScrollEdge` | Soft or hard edge under bars. The soft blur needs Android 12 |
| Toolbar | `QuvenGlassToolbarGroup` | One circle or a shared capsule of buttons and menus, larger at the foot of a page |
| Split view | `QuvenGlassSplitView`, `QuvenGlassSidebar` | Glass sidebar, 320 dp wide, floating beside its detail or docked over it |
| Buttons | `QuvenGlassButton`, `QuvenGlassIconButton` | Plain or tinted, in four sizes |
| Switch, slider | `QuvenGlassSwitch`, `QuvenGlassSlider` | The thumb lifts into a lens. The slider moves only by its thumb or the arrow keys |
| Menus | `QuvenGlassMenuBox`, `QuvenGlassDropdown`, `QuvenGlassSubmenu` | Grow out of their button; keyboard and remote focus handled |
| Context menu | `QuvenGlassContextMenuBox` | A long press lifts the card over a dimmed screen |
| Popover | `QuvenGlassPopover` | Any panel, pointing at its control |
| Text menu | `ProvideQuvenGlassTextToolbar` | The text selection actions on glass, with a chevron that opens them all in one menu |
| Sheet | `QuvenGlassSheet` | Half and full height; a floating card on tablets |
| Alert | `QuvenGlassAlert` | Two actions side by side, more stacked |
| Morph | `QuvenGlassMorph` | Your own panel growing out of a control |
| Confirmation | `QuvenGlassConfirmationDialog` | A popover beside the control that asked, or an alert without a cancel action |
| Activity and progress | `QuvenGlassActivityIndicator`, `QuvenGlassProgressBar` | Apple's eight spokes and thin bar |
| Stepper, page control | `QuvenGlassStepper`, `QuvenGlassPageControl` | Steps a count; dots that a drag scrubs |
| Gauges | `QuvenGlassGauge`, `QuvenGlassCircularGauge` | Linear, open ring and whole ring |
| Fields | `QuvenGlassTextField`, `QuvenGlassDisclosureGroup`, `QuvenGlassBadgedBox` | Rounded-border field, a group that opens, a badge |
| Pickers | `QuvenGlassWheelPicker`, `QuvenGlassDatePicker` | A wheel on a cylinder; a month of days |
| Lists | `QuvenGlassSwipeActions`, `QuvenGlassPullToRefresh` | Actions under a swiped row; reading again on a pull |

Every parameter is documented in KDoc, and the [sample](sample) shows each component.

## Bars

```kotlin
QuvenGlassContainer(spacing = 8.dp) {
    QuvenGlassSegmentedTrack(
        options = tabs,
        held = tabs.indexOf(current),
        optionSize = DpSize(96.dp, 62.dp),
        inset = 4.dp,
        onDraggedTo = { current = it },
    ) { tab, held ->
        TabFace(tab, held, onClick = { current = tab })
    }
}
```

For the minimizing bar, hand `rememberQuvenGlassBarMinimizer().nestedScrollConnection` to the scrolling content, and its
`minimized` and `leaning` to the bar.

## Menus, sheets and alerts

Each needs one host, placed last at the root of the screen, with its state provided through the matching
`LocalQuvenGlass…Host`. Popovers and context menus use the menu host.

```kotlin
val menus = rememberQuvenGlassMenuHostState()
CompositionLocalProvider(LocalQuvenGlassBackdrop provides backdrop, LocalQuvenGlassMenuHost provides menus) {
    Box(Modifier.fillMaxSize()) {
        Screen()
        QuvenGlassMenuHost(menus)
    }
}

// Anywhere inside Screen()
QuvenGlassMenuBox(
    menu = {
        QuvenGlassMenuChoices(orders, selected = order, label = { it.title }, onSelect = { order = it })
        QuvenGlassMenuDivider()
        QuvenGlassMenuItem("Remove", onClick = ::remove, destructive = true)
    },
) {
    MoreButton(
        modifier = Modifier.menuAnchor().graphicsLayer { alpha = if (isMenuShown) 0f else 1f },
        onClick = { openMenu() },
    )
}
```

A sheet or an alert is on screen for as long as you compose it:

```kotlin
if (filtering) {
    QuvenGlassSheet(onDismissRequest = { filtering = false }) { Filters() }
}
if (removing) {
    QuvenGlassAlert(
        title = "Remove this collection?",
        message = "Its titles stay in the library.",
        actions = listOf(
            QuvenGlassAlertAction("Cancel", { removing = false }, QuvenGlassAlertRole.Cancel),
            QuvenGlassAlertAction("Remove", ::remove, QuvenGlassAlertRole.Destructive),
        ),
        onDismissRequest = { removing = false },
    )
}
```

## Styling

Start from `QuvenGlassStyle.Standard`, Apple's regular glass at its default opacity, or `Clear` for glass over bright media,
and adapt it with `withOpacity(0f..1f)` (Apple's slider, 0.5 by default), `tinted(color)`, `forButtons()`, `forMenus()`,
`interactive()` (light follows the finger) or `copy(...)`. Pass the system's reduce motion setting as `reduceMotion`.

Since iOS 27 Apple's glass keeps its dark appearance over a bright page, so no glass turns light unless its material asks
for it with a `QuvenGlassAdaptation`; colour its content from the glass then:

```kotlin
val appearance = rememberQuvenGlassAppearance()
val style = QuvenGlassStyle.Standard.copy(adaptation = QuvenGlassAdaptation())
Box(Modifier.quvenLiquidGlass(backdrop, style, shape = CircleShape, appearance = appearance)) {
    Text("A", color = appearance.contentColor(onDark = Color.White, onLight = Color.Black))
}
```

## Cost

Each surface copies the backdrop under it and in a margin around it. The copy is blurred at a quarter of its size or less for
the glow, and a second time at a small radius for the image on glass taller than 62 dp. One shader pass draws the result.
The work is repeated when the content below changes or when the surface moves. `QuvenGlassContainer` does it once for all its
surfaces. Glass that adapts to a light backdrop also samples it twice a second into 16×16 pixels, and stops while the window
is hidden.

## Licence

MIT, copyright [Quven Technologies S.R.L.](https://quven.tv) Keep the notice in `LICENSE` with every copy. The library adds it
to your app as `META-INF/tv.quven.glass/LICENSE`; leave that file in the package. The sample and the
[iOS reference](docs/sample-and-reference.md) use Inter, under its own licence in `fonts/OFL.txt`; the library ships no font.
