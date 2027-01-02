import CoreText
import SwiftUI
import UIKit

/// The bench: the system's controls laid out on a phone's canvas at fixed places over a picture, as the Android sample's
/// `BenchActivity` lays out the library's over the same picture, so the two are compared pixel by pixel and frame by frame.
///
/// `GLASS_BENCH` names the scene, `GLASS_BACKDROP` the picture and `GLASS_OFFSET` how far it is scrolled, in points;
/// `GLASS_SWEEP` scrolls it by that many points a second.
enum Bench {
    private static let environment = ProcessInfo.processInfo.environment

    /// The scene shown, or `nil` when the app was not launched as the bench.
    static let scene = environment["GLASS_BENCH"]
    /// The name of the picture under the scene.
    static let backdrop = environment["GLASS_BACKDROP"] ?? "hard"
    /// How far the picture is scrolled, in points.
    static let offset = CGFloat(Double(environment["GLASS_OFFSET"] ?? "") ?? 0)
    /// The pictures shown one after the other, each as the Mac posts `tv.quven.bench.next`, separated by commas; the strip then
    /// holds the place of the one shown instead of the offset.
    static let series = (environment["GLASS_SERIES"] ?? "").split(separator: ",").map(String.init)
    /// Whether the next picture of the series comes by itself a little after each touch, so one recording presses over them all.
    static let advances = environment["GLASS_ADVANCE"] != nil

    /// Where a scene that asks how the system answers a place stands what it is asked with, in points.
    static let places: [CGFloat] = (environment["GLASS_PLACES"] ?? "").split(separator: ",").compactMap { Double($0) }.map { CGFloat($0) }
    /// How fast the picture scrolls, in points a second, or 0 for a still one.
    static let sweep = CGFloat(Double(environment["GLASS_SWEEP"] ?? "") ?? 0)
    /// The tints of the scene that shows some, each as six digits, separated by commas.
    static let tints = (environment["GLASS_TINTS"] ?? "0A64E8,C83228,28A046,808080,C8A000,301840").split(separator: ",").compactMap { UInt32($0, radix: 16) }.map { $0 | 0xFF00_0000 }
}

/// Inter in every weight, for the bench's words and, in place of the system's face, for the words of the system's own controls,
/// so that a comparison with Android measures the controls and not the typefaces.
enum BenchFont {
    private static let weightAxis = 0x7767_6874
    private static let weights: [(UIFont.Weight, Int)] = [
        (.ultraLight, 100), (.thin, 200), (.light, 300), (.regular, 400), (.medium, 500), (.semibold, 600), (.bold, 700), (.heavy, 800), (.black, 900),
    ]

    /// Registers the face from the app's bundle.
    static let registered: Bool = {
        guard let url = Bundle.main.url(forResource: "inter_variable", withExtension: "ttf") else { return false }
        return CTFontManagerRegisterFontsForURL(url as CFURL, .process, nil)
    }()

    /// Returns Inter at a size and a weight of its axis, with the features named, such as figures of one width.
    static func inter(_ size: CGFloat, _ weight: Int = 400, features: Any? = nil) -> UIFont {
        _ = registered
        var attributes: [UIFontDescriptor.AttributeName: Any] = [
            .family: "Inter",
            UIFontDescriptor.AttributeName(rawValue: kCTFontVariationAttribute as String): [weightAxis: weight],
            UIFontDescriptor.AttributeName(rawValue: kCTFontOpticalSizeAttribute as String): "none",
        ]
        attributes[.featureSettings] = features
        return UIFont(descriptor: UIFontDescriptor(fontAttributes: attributes), size: size)
    }

    /// Returns `font` in Inter where it is the system's face; otherwise, as it is.
    static func replacing(_ font: UIFont) -> UIFont {
        guard font.fontName.hasPrefix(".SF") || font.familyName.hasPrefix(".Apple") else { return font }
        let traits = font.fontDescriptor.object(forKey: .traits) as? [UIFontDescriptor.TraitKey: Any]
        let weight = (traits?[.weight] as? NSNumber).map { CGFloat($0.doubleValue) } ?? 0
        let nearest = weights.min { abs($0.0.rawValue - weight) < abs($1.0.rawValue - weight) }?.1 ?? 400
        return inter(font.pointSize, nearest, features: font.fontDescriptor.object(forKey: .featureSettings))
    }

    /// Hands UIKit's own controls Inter wherever they ask for the system's face.
    static func takeOverSystemFonts() {
        _ = registered
        takeOverWords()
        takeOverAttributedWords()
        exchange("systemFontOfSize:") { original in
            let call = unsafeBitCast(original, to: (@convention(c) (AnyObject, Selector, CGFloat) -> UIFont).self)
            let block: @convention(block) (AnyObject, CGFloat) -> UIFont = { replacing(call($0, NSSelectorFromString("systemFontOfSize:"), $1)) }
            return block
        }
        exchange("boldSystemFontOfSize:") { original in
            let call = unsafeBitCast(original, to: (@convention(c) (AnyObject, Selector, CGFloat) -> UIFont).self)
            let block: @convention(block) (AnyObject, CGFloat) -> UIFont = { replacing(call($0, NSSelectorFromString("boldSystemFontOfSize:"), $1)) }
            return block
        }
        for name in ["systemFontOfSize:weight:", "monospacedDigitSystemFontOfSize:weight:"] {
            exchange(name) { original in
                let call = unsafeBitCast(original, to: (@convention(c) (AnyObject, Selector, CGFloat, CGFloat) -> UIFont).self)
                let block: @convention(block) (AnyObject, CGFloat, CGFloat) -> UIFont = { replacing(call($0, NSSelectorFromString(name), $1, $2)) }
                return block
            }
        }
        exchange("fontWithDescriptor:size:") { original in
            let call = unsafeBitCast(original, to: (@convention(c) (AnyObject, Selector, UIFontDescriptor, CGFloat) -> UIFont).self)
            let block: @convention(block) (AnyObject, UIFontDescriptor, CGFloat) -> UIFont = { replacing(call($0, NSSelectorFromString("fontWithDescriptor:size:"), $1, $2)) }
            return block
        }
        exchange("preferredFontForTextStyle:") { original in
            let call = unsafeBitCast(original, to: (@convention(c) (AnyObject, Selector, NSString) -> UIFont).self)
            let block: @convention(block) (AnyObject, NSString) -> UIFont = { replacing(call($0, NSSelectorFromString("preferredFontForTextStyle:"), $1)) }
            return block
        }
        exchange("preferredFontForTextStyle:compatibleWithTraitCollection:") { original in
            let call = unsafeBitCast(original, to: (@convention(c) (AnyObject, Selector, NSString, UITraitCollection?) -> UIFont).self)
            let block: @convention(block) (AnyObject, NSString, UITraitCollection?) -> UIFont = {
                replacing(call($0, NSSelectorFromString("preferredFontForTextStyle:compatibleWithTraitCollection:"), $1, $2))
            }
            return block
        }
    }

    /// Hands Inter to a word as it is set, for the faces UIKit makes by ways of its own: a search's prompt, its tokens, a bar's press.
    private static func takeOverWords() {
        let name = NSSelectorFromString("setFont:")
        for type: AnyClass in [UILabel.self, UITextField.self] {
            guard let method = class_getInstanceMethod(type, name) else { continue }
            let call = unsafeBitCast(method_getImplementation(method), to: (@convention(c) (AnyObject, Selector, UIFont?) -> Void).self)
            let block: @convention(block) (AnyObject, UIFont?) -> Void = { call($0, name, $1.map(replacing)) }
            method_setImplementation(method, imp_implementationWithBlock(block))
        }
    }

    /// Hands Inter to the words a label takes with their face among their attributes.
    private static func takeOverAttributedWords() {
        let name = NSSelectorFromString("setAttributedText:")
        guard let method = class_getInstanceMethod(UILabel.self, name) else { return }
        let call = unsafeBitCast(method_getImplementation(method), to: (@convention(c) (UILabel, Selector, NSAttributedString?) -> Void).self)
        let block: @convention(block) (UILabel, NSAttributedString?) -> Void = { label, words in
            // A button has measured its words already: another face would cut them short.
            guard !(label.superview is UIButton) else { return call(label, name, words) }
            let replaced = words.map(NSMutableAttributedString.init(attributedString:))
            words?.enumerateAttribute(.font, in: NSRange(location: 0, length: words?.length ?? 0)) { font, range, _ in
                if let font = font as? UIFont { replaced?.addAttribute(.font, value: replacing(font), range: range) }
            }
            call(label, name, replaced)
        }
        method_setImplementation(method, imp_implementationWithBlock(block))
    }

    // `replacing` builds its font through the descriptor initialiser, which passes through here once more and comes out as it is.
    private static func exchange(_ name: String, _ make: (IMP) -> Any) {
        guard let method = class_getClassMethod(UIFont.self, NSSelectorFromString(name)) else { return }
        method_setImplementation(method, imp_implementationWithBlock(make(method_getImplementation(method))))
    }
}

/// The glyphs both benches draw, read from the file they share.
enum BenchGlyph {
    private static let parts: [String: [(CGFloat, UIBezierPath)]] = {
        guard let url = Bundle.main.url(forResource: "glyphs", withExtension: "txt"), let text = try? String(contentsOf: url, encoding: .utf8) else { return [:] }
        var parts: [String: [(CGFloat, UIBezierPath)]] = [:]
        for line in text.split(separator: "\n") where !line.hasPrefix("#") {
            let fields = line.split(separator: "|").map(String.init)
            parts[fields[0], default: []].append((CGFloat(Double(fields[1]) ?? 0), path(fields[2])))
        }
        return parts
    }()

    /// Returns a glyph as a template picture.
    /// - Parameters:
    ///   - name: The glyph's name in the shared file.
    ///   - size: The side of the square it is drawn in.
    static func image(_ name: String, _ size: CGFloat) -> UIImage {
        UIGraphicsImageRenderer(size: CGSize(width: size, height: size)).image { context in
            context.cgContext.scaleBy(x: size / 24, y: size / 24)
            UIColor.black.set()
            for (width, path) in parts[name] ?? [] {
                if width == 0 { path.fill() } else {
                    path.lineWidth = width
                    path.lineCapStyle = .round
                    path.lineJoinStyle = .round
                    path.stroke()
                }
            }
        }.withRenderingMode(.alwaysTemplate)
    }

    private static func path(_ text: String) -> UIBezierPath {
        let path = UIBezierPath()
        let scanner = Scanner(string: text)
        func number() -> CGFloat { CGFloat(scanner.scanDouble() ?? 0) }
        func point() -> CGPoint { let x = number(); return CGPoint(x: x, y: number()) }
        while let command = scanner.scanCharacter() {
            switch command {
            case "M": path.move(to: point())
            case "L": path.addLine(to: point())
            case "C": let a = point(), b = point(); path.addCurve(to: point(), controlPoint1: a, controlPoint2: b)
            case "Q": let a = point(); path.addQuadCurve(to: point(), controlPoint: a)
            default: path.close()
            }
        }
        return path
    }
}

/// Shows, in a window over everything, a strip of squares a video is read by: the first is white while a finger is down, the
/// eleven after it hold how far the picture is scrolled, in points, the lowest bit first.
@MainActor
final class BenchMarker {
    static let shared = BenchMarker()
    static let cells = 12
    static let side: CGFloat = 8

    private var window: UIWindow?
    private var squares: [CALayer] = []

    /// Raises the strip over the scene's window and starts following its fingers.
    func start() {
        guard window == nil, let scene = UIApplication.shared.connectedScenes.first as? UIWindowScene, let main = scene.windows.first else { return }
        let over = UIWindow(windowScene: scene)
        over.windowLevel = .alert + 100
        over.isUserInteractionEnabled = false
        over.backgroundColor = .clear
        let host = BenchMarkerHost()
        host.view.backgroundColor = .clear
        over.rootViewController = host
        for index in 0..<Self.cells {
            let square = CALayer()
            square.frame = CGRect(x: 60 + CGFloat(index) * Self.side, y: 0, width: Self.side, height: Self.side)
            square.backgroundColor = UIColor.black.cgColor
            host.view.layer.addSublayer(square)
            squares.append(square)
        }
        over.isHidden = false
        window = over
        let watch = BenchTouchWatch()
        watch.onChange = { [weak self] down in
            self?.set(0, down)
            if !down && Bench.advances { DispatchQueue.main.asyncAfter(deadline: .now() + 1.1) { BenchScroll.advance() } }
        }
        main.addGestureRecognizer(watch)
        show(offset: Bench.offset)
    }

    /// Writes how far the picture is scrolled.
    func show(offset: CGFloat) {
        let value = Int(offset.rounded())
        for bit in 1..<Self.cells where bit < squares.count { set(bit, value >> (bit - 1) & 1 == 1) }
    }

    private func set(_ index: Int, _ on: Bool) {
        guard index < squares.count else { return }
        CATransaction.begin()
        CATransaction.setDisableActions(true)
        squares[index].backgroundColor = (on ? UIColor.white : UIColor.black).cgColor
        CATransaction.commit()
    }
}

private final class BenchMarkerHost: UIViewController {
    override var prefersStatusBarHidden: Bool { true }
    override var prefersHomeIndicatorAutoHidden: Bool { true }
}

/// Reports a finger landing and lifting without taking part in any gesture, and keeps its whole path in `touches.txt` among the
/// app's documents, a line each of milliseconds, `down`, `move` or `up` and its place in points: the script Android's bench performs.
/// A finger the system takes for a gesture of its own, as a context menu does, is written as lifted then.
private final class BenchTouchWatch: UIGestureRecognizer {
    var onChange: (Bool) -> Void = { _ in }
    private let path = URL.documentsDirectory.appending(path: "touches.txt")
    private var began: TimeInterval?
    private var lines: [String] = []

    init() {
        super.init(target: nil, action: nil)
        cancelsTouchesInView = false
        delaysTouchesBegan = false
        delaysTouchesEnded = false
    }

    override func canPrevent(_ other: UIGestureRecognizer) -> Bool { false }
    override func canBePrevented(by other: UIGestureRecognizer) -> Bool { false }
    override func touchesBegan(_ touches: Set<UITouch>, with event: UIEvent) { note("down", touches, event); onChange(true) }
    override func touchesMoved(_ touches: Set<UITouch>, with event: UIEvent) { note("move", touches, event) }
    override func touchesEnded(_ touches: Set<UITouch>, with event: UIEvent) { lift(touches, event) }
    override func touchesCancelled(_ touches: Set<UITouch>, with event: UIEvent) { lift(touches, event) }

    private func lift(_ touches: Set<UITouch>, _ event: UIEvent) {
        note("up", touches, event)
        try? lines.joined(separator: "\n").write(to: path, atomically: true, encoding: .utf8)
        onChange(false)
        state = .failed
    }

    private func note(_ action: String, _ touches: Set<UITouch>, _ event: UIEvent) {
        guard let touch = touches.first else { return }
        let start = began ?? event.timestamp, place = touch.location(in: nil)
        began = start
        lines.append(String(format: "%.0f %@ %.2f %.2f", (event.timestamp - start) * 1000, action, place.x, place.y))
    }
}

/// How far the picture is scrolled, moved on every frame while the bench sweeps.
@Observable @MainActor
final class BenchScroll {
    var offset = Bench.offset
    /// The name of the picture shown.
    private(set) var picture = Bench.series.first ?? Bench.backdrop
    private static var current: BenchScroll?
    private var place = 0
    private var link: CADisplayLink?
    private var start: CFTimeInterval = 0

    func run() {
        BenchMarker.shared.start()
        if !Bench.series.isEmpty {
            Self.current = self
            BenchMarker.shared.show(offset: 0)
            CFNotificationCenterAddObserver(CFNotificationCenterGetDarwinNotifyCenter(), nil, { _, _, _, _, _ in
                DispatchQueue.main.async { MainActor.assumeIsolated { BenchScroll.advance() } }
            }, "tv.quven.bench.next" as CFString, nil, .deliverImmediately)
        }
        guard Bench.sweep > 0, link == nil else { return }
        let link = CADisplayLink(target: self, selector: #selector(step))
        link.preferredFrameRateRange = CAFrameRateRange(minimum: 60, maximum: 60, preferred: 60)
        link.add(to: .main, forMode: .common)
        self.link = link
    }

    static func advance() { current?.next() }

    private func next() {
        place = min(place + 1, Bench.series.count - 1)
        picture = Bench.series[place]
        BenchMarker.shared.show(offset: CGFloat(place))
    }

    @objc private func step(_ link: CADisplayLink) {
        if start == 0 { start = link.timestamp + 1.5 }
        let elapsed = max(0, link.targetTimestamp - start)
        offset = min(Bench.offset + (elapsed * Bench.sweep).rounded(), 1600 - 912)
        BenchMarker.shared.show(offset: offset)
    }
}

/// A picture the optics are read from: `flat_RRGGBB` for the tone, and `wave_x_24_90`, a grey sine across `x` or down `y` with a
/// period in points and a phase in degrees, for the blur and the fold, and `line_y_110_24`, a white line three points wide every period
/// from an offset on, for where each pixel takes its light, and `step_x_120`, white up to there and black past it, or
/// `step_x_120_C84040_405BC8`, one colour and then another, for how far light and colour reach. It covers the whole window, so a
/// tablet's bar stands over it as a phone's does.
struct BenchPattern {
    let picture: UIImage

    init?(_ name: String) {
        let fields = name.split(separator: "_").map(String.init)
        let window = UIApplication.shared.connectedScenes.compactMap { ($0 as? UIWindowScene)?.coordinateSpace.bounds.size }.first ?? .zero
        let width = 3 * Int(max(window.width, 420)), height = 3 * Int(max(window.height, 912))
        var pixels = [UInt32](repeating: 0, count: width * height)
        switch fields.first {
        case "flat":
            guard fields.count == 2, let packed = Self.packed(fields[1]) else { return nil }
            pixels = [UInt32](repeating: packed, count: width * height)
        case "wave":
            guard fields.count == 4, let period = Double(fields[2]), let phase = Double(fields[3]) else { return nil }
            let across = fields[1] == "x"
            let line = (0..<(across ? width : height)).map { index -> UInt32 in
                let at = (Double(index) + 0.5) / 3
                let grey = UInt32((127.5 + 89.25 * cos(2 * .pi * at / period + phase * .pi / 180)).rounded())
                return 0xFF00_0000 | grey << 16 | grey << 8 | grey
            }
            for y in 0..<height { for x in 0..<width { pixels[y * width + x] = line[across ? x : y] } }
        case "line":
            guard fields.count == 4, let period = Int(fields[2]), let from = Int(fields[3]) else { return nil }
            let across = fields[1] == "x"
            let line = (0..<(across ? width : height)).map { index -> UInt32 in (index / 3 - from + period) % period < 3 ? 0xFFFF_FFFF : 0xFF00_0000 }
            for y in 0..<height { for x in 0..<width { pixels[y * width + x] = line[across ? x : y] } }
        case "step":
            guard fields.count >= 3, let edge = Int(fields[2]) else { return nil }
            let across = fields[1] == "x"
            guard let before = Self.packed(fields.count > 4 ? fields[3] : "FFFFFF"), let after = Self.packed(fields.count > 4 ? fields[4] : "000000") else { return nil }
            for y in 0..<height { for x in 0..<width { pixels[y * width + x] = (across ? x : y) / 3 < edge ? before : after } }
        default: return nil
        }
        let data = pixels.withUnsafeBytes { Data($0) }
        guard let provider = CGDataProvider(data: data as CFData), let space = CGColorSpace(name: CGColorSpace.sRGB),
              let image = CGImage(width: width, height: height, bitsPerComponent: 8, bitsPerPixel: 32, bytesPerRow: width * 4, space: space,
                                  bitmapInfo: CGBitmapInfo(rawValue: CGImageAlphaInfo.noneSkipLast.rawValue), provider: provider,
                                  decode: nil, shouldInterpolate: false, intent: .defaultIntent) else { return nil }
        picture = UIImage(cgImage: image, scale: 3, orientation: .up)
    }

    /// Returns the pixel of a colour written `RRGGBB`.
    private static func packed(_ colour: String) -> UInt32? {
        UInt32(colour, radix: 16).map { 0xFF00_0000 | ($0 & 0xFF) << 16 | ($0 & 0xFF00) | $0 >> 16 }
    }
}

/// The picture under a scene.
struct BenchBackdrop: View {
    @Environment(BenchScroll.self) private var scroll

    private static var kept: (name: String, picture: UIImage?) = ("", nil)

    /// Returns the picture named, a pattern or a file of the bundle.
    static func picture(_ name: String) -> UIImage? {
        if kept.name != name {
            kept = (name, BenchPattern(name)?.picture ?? Bundle.main.url(forResource: "backdrop_\(name)", withExtension: "png")
                .flatMap { try? Data(contentsOf: $0) }.flatMap { UIImage(data: $0, scale: 3) })
        }
        return kept.picture
    }

    var body: some View {
        Color.black.overlay(alignment: .topLeading) {
            if let picture = Self.picture(scroll.picture) { Image(uiImage: picture).offset(y: -scroll.offset) }
        }
        .clipped()
        .ignoresSafeArea()
    }
}

extension View {
    /// Places the view's top left corner on the canvas.
    func at(_ x: CGFloat, _ y: CGFloat) -> some View {
        padding(.leading, x).padding(.top, y).frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
    }

    /// Sets Inter at a size and a weight of its axis.
    func inter(_ size: CGFloat, _ weight: Int = 400) -> some View { font(.inter(size, weight)) }
}

extension Font {
    /// Returns Inter at a size and a weight of its axis, for a word inside a control that sets a font of its own.
    static func inter(_ size: CGFloat, _ weight: Int = 400) -> Font { Font(BenchFont.inter(size, weight)) }
}

/// A glyph of the bench as a view.
struct BenchIcon: View {
    let name: String
    let size: CGFloat
    init(_ name: String, _ size: CGFloat) { self.name = name; self.size = size }
    var body: some View { Image(uiImage: BenchGlyph.image(name, size)) }
}

/// The bench's canvas, a phone's screen without its bars.
struct BenchScreen: View {
    let scene: String
    @State private var scroll = BenchScroll()

    var body: some View {
        BenchScene(scene: scene)
            .environment(scroll)
            // The keyboard covers a scene and never moves it: a tablet's would push a field out of the window.
            .ignoresSafeArea(.keyboard)
            .statusBarHidden()
            .persistentSystemOverlays(.hidden)
            .preferredColorScheme(.dark)
            .onAppear {
                scroll.run()
                BenchMeasure.run(scene)
            }
    }
}

/// Draws the scene named.
struct BenchScene: View {
    let scene: String

    var body: some View {
        switch scene {
        case "tabs": BenchTabs()
        case "search": BenchSearch(titled: false)
        case "search-page": BenchSearch(titled: true)
        case "bars": BenchBars()
        case "groups": BenchGroups()
        case "footgroups": BenchFootGroups()
        case "groupmenu": BenchGroupMenu()
        case "list": BenchList()
        case "edges-soft": BenchEdges(style: .soft)
        case "edges-hard": BenchEdges(style: .hard)
        case let bar where bar.hasPrefix("edge-bar-"): BenchBarEdge(style: bar.hasSuffix("hard") ? .hard : .soft, height: CGFloat(Int(bar.split(separator: "-")[2]) ?? 40))
        case "sidebar": BenchSidebar(lists: false)
        case "sidebar-list": BenchSidebar(lists: true)
        case "folding": BenchFolding(searches: false)
        case "folding-search": BenchFolding(searches: true)
        case "badges": BenchBadges()
        case let named where BenchSystem.scene(named) != nil: BenchSystem.scene(named)
        default:
            ZStack(alignment: .topLeading) {
                BenchBackdrop()
                Group {
                    switch scene {
                    case "bare": EmptyView()
                    case "glass": BenchGlass(glass: .regular)
                    case "reach": BenchReach()
                    case "clear": BenchGlass(glass: .clear)
                    case "tinted": BenchGlass(glass: .regular.tint(Color(argb: 0xFFE8_540E)))
                    case "buttons": BenchButtons()
                    case "values": BenchValues()
                    case "fields": BenchFields()
                    case "across": BenchAcross()
                    case "selections": BenchSelections()
                    case "readings": BenchReadings()
                    case "wheel": BenchWheel()
                    case "calendar": BenchCalendar()
                    case "menus": BenchMenus()
                    case "menuplaces": BenchMenuPlaces()
                    case "submenus": BenchSubmenus()
                    case "submenus-wide": BenchWideSubmenus()
                    case "context": BenchContext()
                    case "dialogs": BenchDialogs()
                    case "tall": BenchDialogs(detents: [.large])
                    case "grounds": BenchGrounds()
                    case "asks": BenchAsks()
                    case "askplaces": BenchAskPlaces()
                    case "presses": BenchPresses()
                    case "interactive": BenchInteractive()
                    case "wide": BenchWideButtons()
                    case "heights": BenchHeights()
                    case "tints": BenchTints()
                    case "widths": BenchButtonWidths()
                    case "joins": BenchJoins()
                    case "spacings": BenchSpacings()
                    default: Text("No scene is named \(scene).")
                    }
                }
                .inter(17)
            }
            // A scene taller than the window keeps its top; centred, its controls would leave their places.
            .frame(minWidth: 0, maxWidth: .infinity, minHeight: 0, maxHeight: .infinity, alignment: .topLeading)
            .ignoresSafeArea()
        }
    }
}

/// Panels of four heights across the page, for how far each gathers the light beside it.
struct BenchReach: View {
    var body: some View {
        panel(100).at(24, 60)
        panel(140).at(24, 180)
        panel(200).at(24, 340)
        panel(260).at(24, 560)
    }

    private func panel(_ height: CGFloat) -> some View {
        Color.clear.frame(width: 372, height: height).glassEffect(.regular, in: RoundedRectangle(cornerRadius: 28, style: .continuous))
    }
}

/// Still glass of the shapes and sizes the system draws, from a small disc to a panel.
struct BenchGlass: View {
    let glass: Glass

    var body: some View {
        disc(36).at(24, 90)
        disc(51).at(84, 82)
        disc(70).at(159, 73)
        disc(100).at(253, 58)
        Color.clear.frame(width: 240, height: 62).glassEffect(glass, in: Capsule()).at(24, 190)
        disc(62).at(290, 190)
        Color.clear.frame(width: 372, height: 170).glassEffect(glass, in: RoundedRectangle(cornerRadius: 28, style: .continuous)).at(24, 282)
        Color.clear.frame(width: 372, height: 48).glassEffect(glass, in: Capsule()).at(24, 482)
        disc(140).at(24, 560)
        Color.clear.frame(width: 190, height: 140).glassEffect(glass, in: RoundedRectangle(cornerRadius: 20, style: .continuous)).at(200, 560)
        Color.clear.frame(width: 150, height: 34).glassEffect(glass, in: Capsule()).at(24, 740)
        Color.clear.frame(width: 110, height: 28).glassEffect(glass, in: Capsule()).at(200, 743)
        disc(44).at(340, 735)
    }

    private func disc(_ side: CGFloat) -> some View {
        Color.clear.frame(width: side, height: side).glassEffect(glass, in: Circle())
    }
}

/// The system's glass buttons, plain and prominent, in every size.
struct BenchButtons: View {
    var body: some View {
        Group {
            Button {} label: { Text("Mini").inter(13) }.controlSize(.mini).at(24, 90)
            Button {} label: { Text("Small").inter(15) }.controlSize(.small).at(110, 90)
            Button {} label: { Text("Regular").inter(17) }.at(210, 86)
            Button {} label: { Text("Large").inter(17) }.controlSize(.large).at(24, 140)
            Button {} label: { Text("Extra large").inter(17) }.controlSize(.extraLarge).at(150, 140)
            Button {} label: { Label { Text("Play").inter(17) } icon: { BenchIcon("play", 18) } }.at(24, 220)
            Button {} label: { BenchIcon("heart", 18) }.at(140, 220)
            Button {} label: { BenchIcon("heart", 18) }.buttonBorderShape(.circle).at(210, 220)
            Button {} label: { Text("Disabled").inter(17) }.disabled(true).at(270, 220)
        }
        .buttonStyle(.glass)
        Group {
            Button {} label: { Text("Buy").inter(17) }.at(24, 290)
            Button {} label: { Label { Text("Play").inter(17) } icon: { BenchIcon("play", 18) } }.tint(Color(argb: 0xFFE8_540E)).at(100, 290)
            Button {} label: { Text("Delete").inter(17) }.tint(.red).at(220, 290)
            Button {} label: { Text("Large").inter(17) }.controlSize(.large).at(24, 344)
            Button {} label: { Text("Disabled").inter(17) }.controlSize(.large).disabled(true).at(140, 344)
        }
        .buttonStyle(.glassProminent)
        Button {} label: { BenchIcon("play", 20).foregroundStyle(.white).frame(width: 46, height: 46) }.glassEffect(.regular.interactive(), in: Circle()).at(24, 430)
        Button {} label: { BenchIcon("heart", 24).foregroundStyle(.white).frame(width: 56, height: 56) }.glassEffect(.regular.interactive(), in: Circle()).at(100, 425)
        Button {} label: { BenchIcon("share", 28).foregroundStyle(.white).frame(width: 69, height: 69) }.glassEffect(.regular.interactive(), in: Circle()).at(190, 418)
    }
}

/// The system's controls that hold a value.
struct BenchValues: View {
    @State private var on = true
    @State private var off = false
    @State private var level = 0.4
    @State private var stars = 3.0
    @State private var segment = 1
    @State private var count = 3
    @State private var page = 1

    var body: some View {
        Toggle("", isOn: $on).labelsHidden().accessibilityIdentifier("on").at(24, 80)
        Toggle("", isOn: $off).labelsHidden().accessibilityIdentifier("off").at(110, 80)
        Toggle("", isOn: .constant(true)).labelsHidden().disabled(true).at(196, 80)
        Slider(value: $level).frame(width: 372).accessibilityIdentifier("slider").at(24, 130)
        Slider(value: $stars, in: 0...5, step: 1).frame(width: 372).at(24, 180)
        Picker("", selection: $segment) {
            Text("Titles").tag(0)
            Text("Actors").tag(1)
            Text("Places").tag(2)
        }
        .pickerStyle(.segmented).labelsHidden().frame(width: 372).accessibilityIdentifier("segments").at(24, 240)
        Stepper("", value: $count, in: 0...9).labelsHidden().at(24, 300)
        PageDots(count: 5, current: $page).frame(width: 160, height: 30).at(150, 300)
        ProgressView(value: 0.4).frame(width: 372).at(24, 356)
        ProgressView(value: 0.7).tint(Color(argb: 0xFFE8_540E)).frame(width: 372).at(24, 376)
        Gauge(value: 0.4) { Text("Disk").inter(17) } currentValueLabel: { Text("40%").inter(17) }.frame(width: 372).at(24, 410)
        Gauge(value: 0.4) { Text("CPU").inter(11, 500) } currentValueLabel: { Text("40").inter(22, 500) }.gaugeStyle(.accessoryCircular).at(24, 500)
        Gauge(value: 0.7) { Text("RAM") } currentValueLabel: { Text("70").inter(22, 500) }.gaugeStyle(.accessoryCircularCapacity).at(110, 500)
    }
}

/// The system's text field, disclosure group and badge.
struct BenchFields: View {
    @State private var empty = ""
    @State private var full = "Living room"
    @State private var closed = false
    @State private var open = true

    var body: some View {
        Color.black
        TextField("Server name", text: $empty).textFieldStyle(.roundedBorder).inter(17).frame(width: 372).at(24, 90)
        TextField("Server name", text: $full).textFieldStyle(.roundedBorder).inter(17).frame(width: 372).at(24, 140)
        DisclosureGroup(isExpanded: $closed) { Text("Hidden") } label: { Text("Advanced").inter(17) }.frame(width: 372).at(24, 200)
        DisclosureGroup(isExpanded: $open) { Text("Shown").inter(17) } label: { Text("General").inter(17) }.frame(width: 372).at(24, 260)
        ProgressView().at(24, 360)
        ProgressView().controlSize(.large).at(80, 350)
        ProgressView().controlSize(.small).at(150, 362)
    }
}

/// The same words in fields at the heights of `Bench.places`, to see on which side of a selection its menu opens.
struct BenchSelections: View {
    @State private var words = Array(repeating: "Living room", count: Bench.places.count)

    var body: some View {
        Color.black
        ForEach(Bench.places.indices, id: \.self) { index in
            TextField("", text: $words[index]).textFieldStyle(.roundedBorder).inter(17).frame(width: 372).at(24, Bench.places[index])
        }
    }
}

/// A line of short words across a field, to see where along the window the menu of a selection stands.
struct BenchAcross: View {
    @State private var words = "one two six ten one two six ten one two"

    var body: some View {
        Color.black
        TextField("", text: $words).textFieldStyle(.roundedBorder).inter(17).frame(width: 372).at(24, 260)
    }
}

/// The system's wheel.
struct BenchWheel: View {
    @State private var hour = 7

    var body: some View {
        Color.black
        Picker("", selection: $hour) { ForEach(0..<24, id: \.self) { Text("\($0)").inter(23).tag($0) } }
            .pickerStyle(.wheel).labelsHidden().frame(width: 300).at(60, 100)
    }
}

/// The system's month of days.
struct BenchCalendar: View {
    @State private var date = Calendar.current.date(from: DateComponents(year: 2026, month: 12, day: 17, hour: 12))!

    var body: some View {
        Color.black
        DatePicker("", selection: $date, displayedComponents: .date).datePickerStyle(.graphical).labelsHidden().frame(width: 340).at(40, 100)
    }
}

/// The same menu out of discs that stand nearer and nearer the window's sides, a row for each distance: how far a menu keeps off a side.
struct BenchMenuPlaces: View {
    private static let insets: [CGFloat] = [4, 16, 24, 27, 40, 60, 90]

    var body: some View {
        ForEach(Self.insets.indices, id: \.self) { row in
            let inset = Self.insets[row]
            disc("start \(Int(inset))").at(inset, top(of: row))
            disc("end \(Int(inset))").padding(.trailing, inset).padding(.top, top(of: row)).frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topTrailing)
        }
    }

    private func top(of row: Int) -> CGFloat { 90 + 75 * CGFloat(row) }

    private func disc(_ name: String) -> some View {
        MenuDisc("list", name) { MenuRow("Collection", "list"); MenuRow("Favorites", "heart"); MenuRow("Saved", "bookmark") }
    }
}

/// Discs that open the system's menus: glyphed rows, choices among them, a plain menu, one that rises, and one of submenus.
struct BenchMenus: View {
    @State private var order = 1
    @State private var ascending = true

    var body: some View {
        MenuDisc("list", "library") {
            Section { MenuRow("Collection", "list"); MenuRow("Favorites", "heart"); MenuRow("Saved", "bookmark") }
        }.at(24, 90)
        MenuDisc("more", "options") {
            Section("Sort by") {
                Picker("", selection: $order) { Text("Title").tag(0); Text("Year").tag(1); Text("Added").tag(2) }.pickerStyle(.inline)
                Toggle("Ascending", isOn: $ascending)
            }
            Section {
                MenuRow("Share", "share")
                MenuRow("Unavailable", "info").disabled(true)
                Button(role: .destructive) {} label: { Label { Text("Remove") } icon: { BenchIcon("trash", 22) } }
            }
        }.at(340, 90)
        MenuDisc("moon", "timer") {
            Button("15 minutes") {}
            Button("30 minutes") {}
            Button("End of chapter") {}
            Button("Off", role: .destructive) {}
        }.at(24, 440)
        MenuDisc("plus", "new") { MenuRow("Collection", "list"); MenuRow("Message", "mail"); MenuRow("Order", "star") }.at(24, 800)
        MenuDisc("info", "nested") {
            MenuRow("Download", "bookmark")
            Menu { MenuRow("Message", "mail"); MenuRow("Mail", "mail") } label: { Label { Text("Share") } icon: { BenchIcon("share", 22) } }
        }.at(340, 440)
    }
}

/// Menus at the screen's four corners, two that hang and two that rise, each with a menu inside it at another row.
struct BenchSubmenus: View {
    var body: some View {
        MenuDisc("list", "hanging, second") { ShareMenu(place: 1, count: 2) }.at(24, 90)
        MenuDisc("more", "hanging, last") { ShareMenu(place: 3, count: 4) }.at(340, 90)
        MenuDisc("plus", "rising, second") { ShareMenu(place: 1, count: 2) }.at(24, 800)
        MenuDisc("info", "rising, last") { ShareMenu(place: 3, count: 4) }.at(340, 800)
    }
}

/// Menus with a menu inside where a tablet's window parts the rules that place it: clear of the window's foot, short beside a tall one, and against
/// the window's end.
struct BenchWideSubmenus: View {
    var body: some View {
        MenuDisc("plus", "rising, clear") { ShareMenu(place: 1, count: 4) }.at(24, 640)
        MenuDisc("info", "rising, short") { ShareMenu(place: 3, count: 2) }.at(440, 640)
        MenuDisc("more", "at the end") { ShareMenu(place: 1, count: 2) }.at(1090, 90)
    }
}

/// Three rows and, at one place among them, an entry that opens a second menu.
private struct ShareMenu: View {
    let place: Int
    let count: Int

    var body: some View {
        MenuRow("Collection", "list")
        if place == 1 { share }
        MenuRow("Order", "star")
        MenuRow("Saved", "bookmark")
        if place == 3 { share }
    }

    private var share: some View {
        Menu {
            MenuRow("Message", "mail")
            MenuRow("Mail", "mail")
            if count == 4 { MenuRow("Library", "list"); MenuRow("Star", "star") }
        } label: { Label { Text("Share") } icon: { BenchIcon("share", 22) } }
    }
}

/// A row of a bench menu: its glyph and its name.
private struct MenuRow: View {
    let name: String
    let icon: String

    init(_ name: String, _ icon: String) { self.name = name; self.icon = icon }

    var body: some View { Button {} label: { Label { Text(name) } icon: { BenchIcon(icon, 22) } } }
}

/// A disc of glass that opens a menu.
private struct MenuDisc<Entries: View>: View {
    let icon: String
    let name: String
    let entries: Entries

    init(_ icon: String, _ name: String, @ViewBuilder _ entries: () -> Entries) { self.icon = icon; self.name = name; self.entries = entries() }

    var body: some View {
        Menu { entries } label: {
            BenchIcon(icon, 24).foregroundStyle(.white).frame(width: 56, height: 56).contentShape(Circle()).glassEffect(.regular.interactive(), in: Circle())
        }
        .accessibilityIdentifier(name)
    }
}

/// Cards whose long press lifts them out of the page and opens their menu.
struct BenchContext: View {
    var body: some View {
        card(.orange, "upper").at(24, 200)
        card(.blue, "lower").at(246, 560)
    }

    private func card(_ colour: Color, _ name: String) -> some View {
        RoundedRectangle(cornerRadius: 14, style: .continuous).fill(colour).frame(width: 150, height: 200)
            .contentShape(.contextMenuPreview, RoundedRectangle(cornerRadius: 14, style: .continuous))
            .contextMenu {
                Button {} label: { Label { Text("Play") } icon: { BenchIcon("play", 22) } }
                Button {} label: { Label { Text("Save") } icon: { BenchIcon("bookmark", 22) } }
                Button(role: .destructive) {} label: { Label { Text("Remove") } icon: { BenchIcon("trash", 22) } }
            }
            .accessibilityIdentifier(name)
    }
}

/// The system's opaque grounds on this device, each with its colour in words, at the level of a page and at that of a sheet over it.
struct BenchGrounds: View {
    private static let grounds: [(String, UIColor)] = [
        ("systemBackground", .systemBackground), ("secondarySystemBackground", .secondarySystemBackground), ("tertiarySystemBackground", .tertiarySystemBackground),
        ("systemGroupedBackground", .systemGroupedBackground),
    ]

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            ForEach(Self.grounds, id: \.0) { name, colour in
                ForEach([UIUserInterfaceLevel.base, .elevated], id: \.rawValue) { level in
                    let shown = colour.resolvedColor(with: UITraitCollection { $0.userInterfaceStyle = .dark; $0.userInterfaceLevel = level })
                    Text("\(name) \(level == .base ? "page" : "sheet") \(words(shown))").inter(13).frame(maxWidth: .infinity, alignment: .leading).background(Color(uiColor: shown))
                }
            }
        }
        .at(16, 120)
    }

    private func words(_ colour: UIColor) -> String {
        var (red, green, blue, alpha) = (CGFloat.zero, CGFloat.zero, CGFloat.zero, CGFloat.zero)
        colour.getRed(&red, green: &green, blue: &blue, alpha: &alpha)
        return [red, green, blue].map { String(Int(($0 * 255).rounded())) }.joined(separator: "/")
    }
}

/// Buttons that raise the system's alert, confirmation, sheet and popover.
struct BenchDialogs: View {
    /// The heights the sheet rests at.
    var detents: Set<PresentationDetent> = [.medium, .large]
    @State private var alert = false
    @State private var confirmation = false
    @State private var sheet = false
    @State private var popover = false

    var body: some View {
        opener("Alert") { alert = true }
            .alert("Remove this collection?", isPresented: $alert) {
                Button("Remove", role: .destructive) {}
                Button("Cancel", role: .cancel) {}
            } message: { Text("Its titles stay in the library.") }
            .at(24, 90)
        opener("Confirm") { confirmation = true }
            .confirmationDialog("Remove this collection?", isPresented: $confirmation, titleVisibility: .visible) {
                Button("Remove", role: .destructive) {}
            } message: { Text("Its titles stay in the library.") }
            .at(150, 90)
        opener("Sheet") { sheet = true }
            .sheet(isPresented: $sheet) {
                VStack(alignment: .leading, spacing: 12) {
                    Text("Sheet").inter(22, 700)
                    Text("Drag it up to full height.").inter(17).foregroundStyle(.white.opacity(0.6))
                }
                .padding(24).frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
                .presentationDetents(detents)
            }
            .at(280, 90)
        opener("Popover") { popover = true }
            .popover(isPresented: $popover) {
                VStack(alignment: .leading, spacing: 10) {
                    Text("Popover").inter(17, 600)
                    Text("A panel that points at its control.").inter(17).foregroundStyle(.white.opacity(0.6))
                }
                .padding(20).frame(width: 280)
                .presentationCompactAdaptation(.popover)
            }
            .at(150, 440)
    }

    private func opener(_ name: String, _ action: @escaping () -> Void) -> some View { BenchOpener(name: name, action: action) }
}

/// A button that opens what a scene shows, found by its name.
private struct BenchOpener: View {
    let name: String
    let action: () -> Void

    var body: some View {
        Button(action: action) { Text(name).inter(17) }.buttonStyle(.glass).controlSize(.large).accessibilityIdentifier(name.lowercased())
    }
}

/// Confirmations of a short title, of a long one and of two actions: how wide the system draws them, whatever they say.
struct BenchAsks: View {
    var body: some View {
        BenchAsk(name: "Short", title: "Remove?", actions: ["Remove"]).at(24, 90)
        BenchAsk(name: "Long", title: "Remove this collection and every title it holds?", actions: ["Remove"]).at(150, 90)
        BenchAsk(name: "Two", title: "Remove this collection?", actions: ["Remove", "Remove with files"]).at(280, 90)
    }
}

/// Words that can be selected and not written, at the heights of `Bench.places`: a selection's menu with no keyboard in the way.
struct BenchReadings: View {
    var body: some View {
        Color.black
        ForEach(Bench.places.indices, id: \.self) { index in
            Text("Living room").inter(17).foregroundStyle(.white).textSelection(.enabled).at(32, Bench.places[index])
        }
    }
}

/// Buttons that start at `Bench.places` from the window's side, one under another, each asking for confirmation, to see how near the side the panel
/// comes and where it turns to stand beside its button.
struct BenchAskPlaces: View {
    var body: some View {
        ForEach(Bench.places.indices, id: \.self) { index in
            BenchAsk(name: "At \(Int(Bench.places[index]))", title: "Remove?", actions: ["Remove"]).at(Bench.places[index], 60 + 80 * CGFloat(index))
        }
    }
}

/// A button that asks for confirmation beside itself.
private struct BenchAsk: View {
    let name: String
    let title: String
    let actions: [String]
    @State private var asks = false

    var body: some View {
        BenchOpener(name: name) { asks = true }
            .confirmationDialog(title, isPresented: $asks, titleVisibility: .visible) {
                ForEach(actions, id: \.self) { Button($0, role: .destructive) {} }
            }
    }
}

/// Glass that answers a finger, one piece of each kind, apart enough for each to be pressed alone.
struct BenchPresses: View {
    @State private var on = false
    @State private var level = 0.4
    @State private var segment = 0

    var body: some View {
        Button {} label: { BenchIcon("heart", 24).foregroundStyle(.white).frame(width: 56, height: 56).contentShape(Circle()) }
            .buttonStyle(.plain).glassEffect(.regular.interactive(), in: Circle()).accessibilityIdentifier("disc").at(40, 100)
        Button {} label: { Text("Large").inter(17) }.buttonStyle(.glass).controlSize(.large).accessibilityIdentifier("glass").at(180, 100)
        Button {} label: { Text("Buy").inter(17) }.buttonStyle(.glassProminent).controlSize(.large).tint(Color(argb: 0xFFE8_540E)).at(180, 200)
        Toggle("", isOn: $on).labelsHidden().accessibilityIdentifier("switch").at(40, 300)
        Slider(value: $level).frame(width: 340).accessibilityIdentifier("slider").at(40, 380)
        Picker("", selection: $segment) { Text("Titles").tag(0); Text("Actors").tag(1); Text("Places").tag(2) }
            .pickerStyle(.segmented).labelsHidden().frame(width: 340).accessibilityIdentifier("segments").at(40, 460)
        BenchInteractivePiece(width: 340, height: 160) { on.toggle() }.at(40, 560)
    }
}

/// Interactive glass of growing size, each piece a button that counts its presses, so a capture tells a press that lit nothing from one that
/// never came.
struct BenchInteractive: View {
    @State private var presses = 0

    var body: some View {
        Text("\(presses)").inter(17).foregroundStyle(.white).at(20, 70)
        BenchInteractivePiece(width: 100, height: 60, action: count).at(40, 100)
        BenchInteractivePiece(width: 160, height: 100, action: count).at(180, 100)
        BenchInteractivePiece(width: 240, height: 130, action: count).at(40, 230)
        BenchInteractivePiece(width: 340, height: 160, action: count).at(40, 390)
        BenchInteractivePiece(width: 380, height: 260, action: count).at(20, 580)
    }

    private func count() { presses += 1 }
}

/// Interactive glass that takes a press anywhere. The system lights it only where the finger falls on something drawn, which clear colour is not,
/// so a veil too faint to see fills it.
struct BenchInteractivePiece: View {
    let width: CGFloat
    let height: CGFloat
    let action: () -> Void

    var body: some View {
        Button(action: action) { Color.white.opacity(0.002).frame(width: width, height: height) }
            .buttonStyle(.plain).glassEffect(.regular.interactive(), in: RoundedRectangle(cornerRadius: 28, style: .continuous))
    }
}

/// Prominent buttons of the bench's tints, short and long: what the ground and a finger make of each.
struct BenchTints: View {
    var body: some View {
        ForEach(Array(Bench.tints.enumerated()), id: \.offset) { row, tint in
            Button {} label: { Text("Go").inter(17).frame(width: 50) }.buttonStyle(.glassProminent).controlSize(.large).tint(Color(argb: tint))
                .at(20, 90 + CGFloat(row) * 110)
            Button {} label: { Text("Go").inter(17).frame(width: 150) }.buttonStyle(.glassProminent).controlSize(.large).tint(Color(argb: tint))
                .at(180, 90 + CGFloat(row) * 110)
        }
    }
}

/// Plain glass buttons whose names take from 60 to 150 points: where a button stops lighting as a control and lights as a bar.
struct BenchButtonWidths: View {
    var body: some View {
        ForEach(Array([60.0, 72, 84, 96, 108, 120, 132, 150].enumerated()), id: \.offset) { row, width in
            Button {} label: { Text("Go").inter(17).frame(width: width) }.buttonStyle(.glass).controlSize(.large).at(20, 80 + CGFloat(row) * 90)
        }
    }
}

/// Glass buttons of growing width, plain and prominent: how far each grows under a finger and how it lights.
struct BenchWideButtons: View {
    var body: some View {
        ForEach(Array([60.0, 140.0, 220.0, 320.0].enumerated()), id: \.offset) { row, width in
            Button {} label: { Text("Continue").inter(17).frame(width: width) }.buttonStyle(.glass).controlSize(.large).at(20, 90 + CGFloat(row) * 80)
            Button {} label: { Text("Continue").inter(17).frame(width: width) }.buttonStyle(.glassProminent).controlSize(.large)
                .tint(Color(argb: 0xFFE8_540E)).at(20, 430 + CGFloat(row) * 80)
        }
    }
}

/// Long pieces of glass of seven heights, five that take a press anywhere and two buttons: how far the light about a finger reaches on each.
struct BenchHeights: View {
    var body: some View {
        ForEach(Array([30.0, 40, 50, 62, 80].enumerated()), id: \.offset) { row, height in
            BenchInteractivePiece(width: 380, height: height, action: {}).at(20, 80 + CGFloat(row) * 90)
        }
        ForEach(Array([ControlSize.regular, .large].enumerated()), id: \.offset) { row, size in
            Button {} label: { Text("Go").inter(17).frame(width: 340, alignment: .trailing) }.buttonStyle(.glass).controlSize(size).at(20, 540 + CGFloat(row) * 80)
        }
    }
}

/// A tab over the picture, named and drawn as every bar of the bench draws its own.
func benchTab(_ name: String, _ icon: String, _ index: Int) -> some TabContent<Int> {
    Tab(value: index) { BenchBackdrop() } label: { Label { Text(name) } icon: { BenchIcon(icon, 25) } }
}

/// The system's tab bar over the picture.
struct BenchTabs: View {
    @State private var held = 0

    var body: some View {
        TabView(selection: $held) {
            benchTab("Home", "home", 0)
            benchTab("Films", "play", 1)
            benchTab("Saved", "heart", 2)
            benchTab("More", "more", 3)
        }
        .tabBarMinimizeBehavior(.never)
    }
}

/// The system's tab bar with Search among its tabs, over the bare picture or, with [titled], as a page with its title and its field.
struct BenchSearch: View {
    let titled: Bool
    @State private var held = 0
    @State private var words = ""

    var body: some View {
        TabView(selection: $held) {
            benchTab("Home", "home", 0)
            benchTab("Films", "play", 1)
            benchTab("Saved", "heart", 2)
            Tab(value: 3, role: .search) {
                NavigationStack { BenchBackdrop().navigationTitle("Search").toolbar(titled ? .visible : .hidden, for: .navigationBar) }
                    .searchable(text: $words, prompt: "Films, series, actors")
            }
        }
        .tabBarMinimizeBehavior(.never)
    }
}

/// The system's navigation bar and its toolbars over the picture.
struct BenchBars: View {
    var body: some View {
        NavigationStack {
            BenchBackdrop()
                .navigationTitle("Library")
                .navigationBarTitleDisplayMode(.inline)
                .toolbar {
                    ToolbarItem(placement: .topBarLeading) { Button {} label: { BenchIcon("back", 24) } }
                    ToolbarItemGroup(placement: .topBarTrailing) {
                        Button {} label: { BenchIcon("share", 24) }
                        Button {} label: { BenchIcon("heart", 24) }
                    }
                    ToolbarSpacer(.fixed, placement: .topBarTrailing)
                    ToolbarItem(placement: .topBarTrailing) { Button {} label: { BenchIcon("more", 24) } }
                }
        }
    }
}

/// Toolbar groups of three buttons and of one, for how a capsule lays out what it shares.
struct BenchGroups: View {
    var body: some View {
        NavigationStack {
            BenchBackdrop()
                .navigationBarTitleDisplayMode(.inline)
                .toolbar {
                    ToolbarItemGroup(placement: .topBarTrailing) {
                        Button {} label: { BenchIcon("share", 24) }
                        Button {} label: { BenchIcon("heart", 24) }
                        Button {} label: { BenchIcon("more", 24) }
                    }
                }
        }
    }
}

/// A toolbar's group of two whose first button opens a menu, as a day is chosen beside another press.
struct BenchGroupMenu: View {
    @State private var chosen = 0

    var body: some View {
        NavigationStack {
            BenchBackdrop()
                .navigationBarTitleDisplayMode(.inline)
                .toolbar {
                    ToolbarItemGroup(placement: .topBarTrailing) {
                        Menu {
                            Picker("Day", selection: $chosen) {
                                ForEach(0..<4, id: \.self) { Text("Day \($0 + 1)").tag($0) }
                            }
                        } label: { BenchIcon("share", 24) }
                        Button {} label: { BenchIcon("heart", 24) }
                    }
                }
        }
    }
}

/// The system's list, whose rows swipe aside and whose page is pulled to be read again.
struct BenchList: View {
    var body: some View {
        List(0..<20, id: \.self) { row in
            Text("Row \(row + 1)").inter(17)
                .swipeActions {
                    Button("Delete", role: .destructive) {}
                    Button("Share") {}.tint(.gray)
                }
        }
        .listStyle(.plain)
        .refreshable { try? await Task.sleep(for: .seconds(2)) }
    }
}
