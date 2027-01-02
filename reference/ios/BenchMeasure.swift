import UIKit

/// Writes what the system laid out: every view's place, letters, colours and corners, each time the window has changed and come to rest.
///
/// It runs only where `GLASS_MEASURE` is set, never under a film, whose frames it would hold up. The files are `measured-<scene>-<n>.txt`
/// among the app's documents, one view a line, indented by its depth, and `measured-defaults.txt`, the metrics the system states by itself.
@MainActor
enum BenchMeasure {
    private static var last = ""
    private static var written = ""
    private static var count = 0
    private static var clock: Timer?
    // The `wght` axis, beside the optical size a face may state too.
    private static let weightAxis = 0x7767_6874

    /// Starts to measure the scene named, if the launch asks for it.
    static func run(_ scene: String) {
        guard ProcessInfo.processInfo.environment["GLASS_MEASURE"] != nil, clock == nil else { return }
        keep(defaults, as: "defaults")
        clock = Timer.scheduledTimer(withTimeInterval: 0.4, repeats: true) { _ in MainActor.assumeIsolated { look(at: scene) } }
    }

    // A tree read twice the same is one at rest.
    private static func look(at scene: String) {
        let windows = UIApplication.shared.connectedScenes.compactMap { $0 as? UIWindowScene }.flatMap(\.windows)
        let tree = windows.map { lines(of: $0, in: $0, depth: 0) }.joined()
        defer { last = tree }
        guard tree == last, tree != written else { return }
        written = tree
        count += 1
        keep(tree, as: "\(scene)-\(count)")
    }

    private static func keep(_ text: String, as name: String) {
        try? text.write(to: URL.documentsDirectory.appending(path: "measured-\(name).txt"), atomically: true, encoding: .utf8)
    }

    private static func lines(of view: UIView, in window: UIView, depth: Int) -> String {
        guard !view.isHidden, view.alpha > 0.01 else { return "" }
        let place = view.convert(view.bounds, to: window)
        var told = [String(repeating: " ", count: depth) + "\(type(of: view))", String(format: "%.2f %.2f %.2f %.2f", place.minX, place.minY, place.width, place.height)]
        if view.alpha < 0.99 { told.append(String(format: "alpha %.2f", view.alpha)) }
        if let ground = view.backgroundColor, ground.cgColor.alpha > 0 { told.append("ground \(colour(ground, view))") }
        let corners = [UIRectCorner.topLeft, .topRight, .bottomLeft, .bottomRight].map { view.effectiveRadius(corner: $0) }
        if corners.contains(where: { $0 > 0 }) { told.append("corners " + corners.map { String(format: "%.2f", $0) }.joined(separator: " ")) }
        if let label = view as? UILabel { told.append("\(face(label.font)) \(colour(label.textColor ?? .clear, view)) \"\(label.text ?? "")\"") }
        if let field = view as? UITextField { told.append("\(face(field.font)) \(colour(field.textColor ?? .label, view)) \"\(field.text ?? "")\" asks \"\(field.placeholder ?? "")\"") }
        if let image = view as? UIImageView, let size = image.image?.size { told.append(String(format: "image %.1fx%.1f ", size.width, size.height) + colour(image.tintColor, view)) }
        return told.joined(separator: " | ") + "\n" + view.subviews.map { lines(of: $0, in: window, depth: depth + 1) }.joined()
    }

    private static func face(_ font: UIFont?) -> String {
        guard let font else { return "no font" }
        let traits = font.fontDescriptor.object(forKey: .traits) as? [UIFontDescriptor.TraitKey: Any]
        let axes = font.fontDescriptor.object(forKey: UIFontDescriptor.AttributeName(rawValue: kCTFontVariationAttribute as String)) as? [Int: Any]
        return String(format: "%.1f pt", font.pointSize) + " weight \((axes?[weightAxis]).map { "\($0)" } ?? "\((traits?[.weight]).map { "\($0)" } ?? "?")")"
    }

    private static func colour(_ colour: UIColor, _ view: UIView) -> String {
        var (red, green, blue, alpha) = (CGFloat(0), CGFloat(0), CGFloat(0), CGFloat(0))
        guard colour.resolvedColor(with: view.traitCollection).getRed(&red, green: &green, blue: &blue, alpha: &alpha) else { return "?" }
        return String(format: "%02X%02X%02X@%.2f", Int((red * 255).rounded()), Int((green * 255).rounded()), Int((blue * 255).rounded()), alpha)
    }

    // MARK: - What the system states by itself

    private static var defaults: String {
        let cells: [(String, UIListContentConfiguration)] = [
            ("cell", .cell()), ("subtitleCell", .subtitleCell()), ("valueCell", .valueCell()), ("header", .header()), ("footer", .footer()),
        ]
        let buttons: [(String, UIButton.Configuration)] = [
            ("plain", .plain()), ("gray", .gray()), ("tinted", .tinted()), ("filled", .filled()), ("bordered", .bordered()),
            ("borderedTinted", .borderedTinted()), ("borderedProminent", .borderedProminent()), ("borderless", .borderless()),
        ]
        return cells.map { words($0, $1) }.joined() + buttons.map { press($0, $1) }.joined()
    }

    private static func words(_ name: String, _ one: UIListContentConfiguration) -> String {
        let screen = UIView()
        screen.overrideUserInterfaceStyle = .dark
        return "\(name): margins \(one.directionalLayoutMargins), words \(face(one.textProperties.font)) \(colour(one.textProperties.resolvedColor(), screen)), "
            + "second \(face(one.secondaryTextProperties.font)) \(colour(one.secondaryTextProperties.resolvedColor(), screen)), "
            + "glyph to words \(one.imageToTextPadding), words to second \(one.textToSecondaryTextVerticalPadding) down, \(one.textToSecondaryTextHorizontalPadding) across\n"
    }

    private static func press(_ name: String, _ style: UIButton.Configuration) -> String {
        [UIButton.Configuration.Size.mini, .small, .medium, .large].map { size in
            var style = style
            style.title = "Press"
            style.buttonSize = size
            let button = UIButton(configuration: style)
            button.overrideUserInterfaceStyle = .dark
            button.sizeToFit()
            button.layoutIfNeeded()
            return "\(name) \(size): \(button.bounds.size), insets \(style.contentInsets), words \(face(button.titleLabel?.font)) \(colour(button.titleLabel?.textColor ?? .clear, button))\n"
        }.joined()
    }
}
