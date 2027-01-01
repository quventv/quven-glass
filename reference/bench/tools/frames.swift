import AVFoundation
import CoreImage

// Reads a recording of the bench frame by frame: `frames <video> <folder> <seconds before> <seconds after> <width> <height> <scale>
// [<touch> <x> <y> <width> <height>]...`, the bench being so many points wide and high, a phone 420 by 912. A film kept on its side is
// turned to the bench's way up.
//
// The strip at the top of the bench says when a finger is down and how far the picture is scrolled. Each part named, of the frames
// about a touch, gives a file `cut-<n>.rgb` of them, at so many pixels a point, and `cut-<n>.txt` of their times from the touch, whether
// the finger is down and the scroll; with none named each touch gives the whole window. All in sRGB. It tells when the film shows each touch.

let arguments = CommandLine.arguments
let asset = AVURLAsset(url: URL(fileURLWithPath: arguments[1]))
let folder = URL(fileURLWithPath: arguments[2])
let before = Double(arguments[3])!, after = Double(arguments[4])!
let width = Int(arguments[5])!, height = Int(arguments[6])!, scale = Int(arguments[7])!, cell = 8, left = 60
let named = arguments.dropFirst(8).compactMap(Int.init)
try FileManager.default.createDirectory(at: folder, withIntermediateDirectories: true)

/// A part of the window about one touch.
struct Part {
    let touch: Int
    let bounds: CGRect

    /// Places the part named by its box in points from the window's top left corner, as the renderer counts, from the foot.
    init(touch: Int, x: Int, y: Int, width: Int, height: Int, of window: Int, scale: Int) {
        self.touch = touch
        bounds = CGRect(x: x * scale, y: (window - y - height) * scale, width: width * scale, height: height * scale)
    }
}

let track = try await asset.loadTracks(withMediaType: .video)[0]
let context = CIContext(options: [.cacheIntermediates: false])
// Android's recorder names BT.709 for its colours and its curve, and writes sRGB by the matrix of BT.601; an Apple device's film is of full range.
let isAndroids = try await track.load(.formatDescriptions).contains { CMFormatDescriptionGetExtension($0, extensionKey: kCMFormatDescriptionExtension_FullRangeVideo) as? Bool != true }
let space = CGColorSpace(name: CGColorSpace.sRGB)!

func eachFrame(from start: Double, to end: Double, _ body: (Double, CIImage) -> Void) throws {
    let reader = try AVAssetReader(asset: asset)
    let output = AVAssetReaderTrackOutput(track: track, outputSettings: [kCVPixelBufferPixelFormatTypeKey as String: kCVPixelFormatType_420YpCbCr8BiPlanarFullRange])
    output.alwaysCopiesSampleData = false
    reader.add(output)
    reader.timeRange = CMTimeRange(start: CMTime(seconds: max(0, start), preferredTimescale: 6000), end: CMTime(seconds: end, preferredTimescale: 6000))
    reader.startReading()
    while let sample = output.copyNextSampleBuffer() {
        guard let buffer = CMSampleBufferGetImageBuffer(sample) else { continue }
        if isAndroids {
            CVBufferSetAttachment(buffer, kCVImageBufferYCbCrMatrixKey, kCVImageBufferYCbCrMatrix_ITU_R_601_4, .shouldPropagate)
        }
        let film = isAndroids ? CIImage(cvPixelBuffer: buffer, options: [.colorSpace: space]) : CIImage(cvPixelBuffer: buffer)
        let picture = (film.extent.width > film.extent.height) == (width > height) ? film : film.oriented(.left)
        let scaled = picture.transformed(by: CGAffineTransform(scaleX: CGFloat(width * scale) / picture.extent.width, y: CGFloat(height * scale) / picture.extent.height), highQualityDownsample: true)
        autoreleasepool { body(CMSampleBufferGetPresentationTimeStamp(sample).seconds, scaled) }
    }
}

func bytes(_ picture: CIImage, _ rect: CGRect) -> [UInt8] {
    let w = Int(rect.width), h = Int(rect.height)
    var out = [UInt8](repeating: 0, count: w * h * 4)
    context.render(picture, toBitmap: &out, rowBytes: w * 4, bounds: rect, format: .RGBA8, colorSpace: space)
    return out
}

func strip(_ picture: CIImage) -> (down: Bool, scroll: Int) {
    let row = bytes(picture, CGRect(x: 0, y: (height - 4) * scale, width: width * scale, height: 1))
    let lit = (0..<12).map { row[(left + $0 * cell + cell / 2) * scale * 4] > 127 }
    return (lit[0], (1..<12).reduce(0) { $0 + (lit[$1] ? 1 << ($1 - 1) : 0) })
}

var touches: [Double] = [], last = false, end = 0.0
try eachFrame(from: 0, to: 1e6) { time, picture in
    let down = strip(picture).down
    if down && !last { touches.append(time) }
    last = down
    end = time
}
print("touches " + touches.map { String(format: "%.4f", $0) }.joined(separator: " "))
guard named.enumerated().allSatisfy({ $0.offset % 5 != 0 || $0.element < touches.count }) else {
    print("the film has \(touches.count) touches: \(touches.map { String(format: "%.2f", $0) }.joined(separator: " "))")
    exit(1)
}
let parts = named.isEmpty
    ? touches.indices.map { Part(touch: $0, x: 0, y: 0, width: width, height: height, of: height, scale: scale) }
    : stride(from: 0, to: named.count, by: 5).map { Part(touch: named[$0], x: named[$0 + 1], y: named[$0 + 2], width: named[$0 + 3], height: named[$0 + 4], of: height, scale: scale) }
for (index, part) in parts.enumerated() {
    let touch = touches[part.touch], count = Int(part.bounds.width * part.bounds.height)
    var data = Data(), lines: [String] = []
    try eachFrame(from: touch - before, to: min(touch + after, end)) { time, picture in
        let state = strip(picture), frame = bytes(picture, part.bounds)
        frame.withUnsafeBufferPointer { pixels in
            var packed = [UInt8](repeating: 0, count: count * 3)
            for i in 0..<count { packed[i * 3] = pixels[i * 4]; packed[i * 3 + 1] = pixels[i * 4 + 1]; packed[i * 3 + 2] = pixels[i * 4 + 2] }
            data.append(contentsOf: packed)
        }
        lines.append(String(format: "%.4f %d %d", time - touch, state.down ? 1 : 0, state.scroll))
    }
    try data.write(to: folder.appendingPathComponent("cut-\(index).rgb"))
    try lines.joined(separator: "\n").write(to: folder.appendingPathComponent("cut-\(index).txt"), atomically: true, encoding: .utf8)
    print("touch \(part.touch) at \(String(format: "%.3f", touch)): \(lines.count) frames")
}
