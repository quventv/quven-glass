import AVFoundation
import CoreImage

// Reads a recording of the bench frame by frame: `frames <video> <folder> <seconds before> <seconds after> [<width> <height>]`,
// the bench being 420 by 912 points, a phone, unless its size is given. A film kept on its side is turned to the bench's way up.
//
// The strip at the top of the bench says when a finger is down and how far the picture is scrolled. Each touch gives a file
// `touch-<n>.rgb` of the frames about it, a pixel to a point, and `touch-<n>.txt` of their times from the touch, whether the
// finger is down and the scroll; without a touch the whole recording is one such file. All in sRGB.

let arguments = CommandLine.arguments
let asset = AVURLAsset(url: URL(fileURLWithPath: arguments[1]))
let folder = URL(fileURLWithPath: arguments[2])
let before = Double(arguments[3])!, after = Double(arguments[4])!
let isSized = arguments.count > 6
let width = isSized ? Int(arguments[5])! : 420, height = isSized ? Int(arguments[6])! : 912, cell = 8, left = 60
try FileManager.default.createDirectory(at: folder, withIntermediateDirectories: true)

let track = try await asset.loadTracks(withMediaType: .video)[0]
let context = CIContext(options: [.cacheIntermediates: false])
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
        let film = CIImage(cvPixelBuffer: buffer)
        let picture = (film.extent.width > film.extent.height) == (width > height) ? film : film.oriented(.left)
        let scaled = picture.transformed(by: CGAffineTransform(scaleX: CGFloat(width) / picture.extent.width, y: CGFloat(height) / picture.extent.height), highQualityDownsample: true)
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
    let row = bytes(picture, CGRect(x: 0, y: height - 5, width: width, height: 2))
    let lit = (0..<12).map { row[(width + left + $0 * cell + cell / 2) * 4] > 127 }
    return (lit[0], (1..<12).reduce(0) { $0 + (lit[$1] ? 1 << ($1 - 1) : 0) })
}

var touches: [Double] = [], last = false, end = 0.0
try eachFrame(from: 0, to: 1e6) { time, picture in
    let down = strip(picture).down
    if down && !last { touches.append(time) }
    last = down
    end = time
}
for (index, touch) in (touches.isEmpty ? [0] : touches).enumerated() {
    var data = Data(), lines: [String] = []
    try eachFrame(from: touch - before, to: touches.isEmpty ? end : min(touch + after, end)) { time, picture in
        let state = strip(picture)
        let frame = bytes(picture, CGRect(x: 0, y: 0, width: width, height: height))
        frame.withUnsafeBufferPointer { pixels in
            var packed = [UInt8](repeating: 0, count: width * height * 3)
            for i in 0..<(width * height) { packed[i * 3] = pixels[i * 4]; packed[i * 3 + 1] = pixels[i * 4 + 1]; packed[i * 3 + 2] = pixels[i * 4 + 2] }
            data.append(contentsOf: packed)
        }
        lines.append(String(format: "%.4f %d %d", time - touch, state.down ? 1 : 0, state.scroll))
    }
    try data.write(to: folder.appendingPathComponent("touch-\(index).rgb"))
    try lines.joined(separator: "\n").write(to: folder.appendingPathComponent("touch-\(index).txt"), atomically: true, encoding: .utf8)
    print("touch \(index) at \(String(format: "%.3f", touch)): \(lines.count) frames")
}
