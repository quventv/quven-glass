import XCTest

/// Drives an installed app through the steps of `DRIVER_STEPS` and keeps a screenshot at each `shot`.
///
/// Steps are separated by `;` and their fields by `|`, with coordinates in points from the top-left corner:
/// `launch|bundle|KEY=VALUE...`, `activate|bundle`, `tap|label`, `heldby|label|seconds|name`, `tapat|x|y`, `press|x|y|seconds`,
/// `drag|x1|y1|x2|y2|hold`, `pulled|x1|y1|x2|y2|hold|name|points a second`, the speed the system's own where it is left out,
/// `turn|way` with a way of `portrait`, `left`, `right` or `down`, `wait|seconds`, `shot|name`, `dump|name`.
final class Driver: XCTestCase {
    private var app: XCUIApplication!

    @MainActor
    func testDrive() throws {
        continueAfterFailure = true
        let steps = try XCTUnwrap(ProcessInfo.processInfo.environment["DRIVER_STEPS"], "DRIVER_STEPS names no step.")
        for step in steps.split(separator: ";") {
            let fields = step.trimmingCharacters(in: .whitespacesAndNewlines).split(separator: "|").map(String.init)
            if let verb = fields.first { run(verb, Array(fields.dropFirst())) }
        }
    }

    private static let ways: [String: UIDeviceOrientation] = ["portrait": .portrait, "left": .landscapeLeft, "right": .landscapeRight, "down": .portraitUpsideDown]

    @MainActor
    private func run(_ verb: String, _ fields: [String]) {
        let numbers = fields.compactMap(Double.init)
        switch verb {
        case "launch":
            app = XCUIApplication(bundleIdentifier: fields[0])
            app.launchEnvironment = Dictionary(uniqueKeysWithValues: fields.dropFirst().map { field in
                let pair = field.split(separator: "=", maxSplits: 1).map(String.init)
                return (pair[0], pair.count > 1 ? pair[1] : "1")
            })
            app.launch()
        case "turn":
            // A tablet reads some of its glass along the axes of its panel, so a scene is worth seeing both ways up.
            guard let way = Self.ways[fields[0]] else { return XCTFail("\(fields[0]) is no way up.") }
            XCUIDevice.shared.orientation = way
        case "activate":
            app = XCUIApplication(bundleIdentifier: fields[0])
            app.activate()
        case "tap":
            named(fields[0])?.tap()
        case "heldby":
            if let element = named(fields[0]) { photograph(fields[2], after: numbers[0] * 0.75) { element.press(forDuration: numbers[0]) } }
        case "tapat":
            at(numbers[0], numbers[1]).tap()
        case "held":
            photograph(fields[3], after: numbers[2] * 0.75) { at(numbers[0], numbers[1]).press(forDuration: numbers[2]) }
        case "pulled":
            let velocity = fields.count > 6 ? XCUIGestureVelocity(rawValue: CGFloat(Double(fields[6])!)) : .default
            let drag = fields.count > 6 ? hypot(numbers[2] - numbers[0], numbers[3] - numbers[1]) / velocity.rawValue : 0
            photograph(fields[5], after: 0.6 + drag + numbers[4] * 0.75) {
                at(numbers[0], numbers[1]).press(forDuration: 0.05, thenDragTo: at(numbers[2], numbers[3]), withVelocity: velocity, thenHoldForDuration: numbers[4])
            }
        case "twice":
            at(numbers[0], numbers[1]).doubleTap()
        case "press":
            at(numbers[0], numbers[1]).press(forDuration: numbers[2])
        case "drag":
            at(numbers[0], numbers[1]).press(
                forDuration: 0.05, thenDragTo: at(numbers[2], numbers[3]), withVelocity: .default, thenHoldForDuration: numbers[4])
        case "wait":
            Thread.sleep(forTimeInterval: numbers[0])
        case "shot":
            keep(XCTAttachment(screenshot: XCUIScreen.main.screenshot()), as: fields[0])
        case "dump":
            keep(XCTAttachment(string: app.debugDescription), as: fields[0])
        default:
            XCTFail("\(verb) is no step.")
        }
    }

    /// Returns the button or the element that reads or is called [name], or fails the test.
    @MainActor
    private func named(_ name: String) -> XCUIElement? {
        let match = NSPredicate(format: "label == %@ OR identifier == %@", name, name)
        let button = app.buttons.matching(match).firstMatch
        let element = button.exists ? button : app.descendants(matching: .any).matching(match).firstMatch
        if element.waitForExistence(timeout: 5) { return element }
        XCTFail("No element reads \(name).")
        return nil
    }

    @MainActor
    private func at(_ x: Double, _ y: Double) -> XCUICoordinate {
        app.coordinate(withNormalizedOffset: .zero).withOffset(CGVector(dx: x, dy: y))
    }

    /// Takes a picture while a gesture holds this thread, from another one.
    @MainActor
    private func photograph(_ name: String, after delay: TimeInterval, during gesture: () -> Void) {
        let taken = HeldShot()
        DispatchQueue.global().asyncAfter(deadline: .now() + delay) { taken.shot = XCUIScreen.main.screenshot() }
        gesture()
        if let shot = taken.shot { keep(XCTAttachment(screenshot: shot), as: name) } else { XCTFail("No picture of \(name).") }
    }

    private func keep(_ attachment: XCTAttachment, as name: String) {
        attachment.name = name
        attachment.lifetime = .keepAlways
        add(attachment)
    }
}

/// A picture taken while the main thread holds a finger down.
private final class HeldShot: @unchecked Sendable {
    var shot: XCUIScreenshot?
}
