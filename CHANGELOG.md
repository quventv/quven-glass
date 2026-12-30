# Changelog

Versions follow Semantic Versioning.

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
