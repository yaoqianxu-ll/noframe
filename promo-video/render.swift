import Foundation
import AVFoundation
import AppKit
import CoreText

let root = URL(fileURLWithPath: FileManager.default.currentDirectoryPath)
let scenes: [(String,String,String,String)] = [
 ("docs/images/home-dark.jpg", "你的博客", "可以不止是博客", "NOFRAME"),
 ("docs/images/article.jpg", "文章 · 作品 · 实验 · 笔记", "把想法，安放在自己的数字空间", "NOFRAME"),
 ("docs/images/chat.jpg", "写作、搜索、互动", "让创作和交流自然连接", "NOFRAME"),
 ("docs/images/admin.jpg", "从创作到管理", "内容与数据，一站整理", "NOFRAME"),
 ("docs/images/mobile.jpg", "NOFRAME", "个人数字实验室", "NOFRAME")
]
let width = 1080, height = 1920, fps: Int32 = 25
let output = root.appendingPathComponent("promo-video/NOFRAME_抖音宣传_20s.mp4")
try? FileManager.default.removeItem(at: output)
let writer = try AVAssetWriter(outputURL: output, fileType: .mp4)
let input = AVAssetWriterInput(mediaType: .video, outputSettings: [AVVideoCodecKey: AVVideoCodecType.h264, AVVideoWidthKey: width, AVVideoHeightKey: height, AVVideoCompressionPropertiesKey: [AVVideoAverageBitRateKey: 5_500_000, AVVideoProfileLevelKey: AVVideoProfileLevelH264HighAutoLevel]])
input.expectsMediaDataInRealTime = false
let adaptor = AVAssetWriterInputPixelBufferAdaptor(assetWriterInput: input, sourcePixelBufferAttributes: [kCVPixelBufferPixelFormatTypeKey as String: kCVPixelFormatType_32ARGB, kCVPixelBufferWidthKey as String: width, kCVPixelBufferHeightKey as String: height, kCVPixelBufferCGImageCompatibilityKey as String: true, kCVPixelBufferCGBitmapContextCompatibilityKey as String: true])
guard writer.canAdd(input) else { fatalError("Cannot add video input") }
writer.add(input)
writer.startWriting(); writer.startSession(atSourceTime: .zero)
let fontURL = URL(fileURLWithPath: "/System/Library/Fonts/Supplemental/Songti.ttc")
func drawText(_ text: String, x: CGFloat, y: CGFloat, size: CGFloat, color: NSColor, context: CGContext) {
 let font = CTFontCreateWithName("Songti SC" as CFString, size, nil)
 let attrs: [NSAttributedString.Key: Any] = [.font: font, .foregroundColor: color]
 let line = CTLineCreateWithAttributedString(NSAttributedString(string: text, attributes: attrs))
 context.textPosition = CGPoint(x: x, y: y)
 CTLineDraw(line, context)
}
for frame in 0..<500 {
 while !input.isReadyForMoreMediaData { Thread.sleep(forTimeInterval: 0.002) }
 let scene = scenes[min(frame / 100, 4)]
 var pb: CVPixelBuffer?
 CVPixelBufferPoolCreatePixelBuffer(kCFAllocatorDefault, adaptor.pixelBufferPool!, &pb)
 guard let pixel = pb else { fatalError("pixel buffer allocation failed") }
 CVPixelBufferLockBaseAddress(pixel, [])
 let ctx = CGContext(data: CVPixelBufferGetBaseAddress(pixel), width: width, height: height, bitsPerComponent: 8, bytesPerRow: CVPixelBufferGetBytesPerRow(pixel), space: CGColorSpaceCreateDeviceRGB(), bitmapInfo: CGImageAlphaInfo.noneSkipFirst.rawValue)!
 ctx.setFillColor(CGColor(red: 0.045, green: 0.06, blue: 0.09, alpha: 1)); ctx.fill(CGRect(x: 0, y: 0, width: width, height: height))
 let url = root.appendingPathComponent(scene.0)
 if let image = NSImage(contentsOf: url), let cg = image.cgImage(forProposedRect: nil, context: nil, hints: nil) {
  let rect = CGRect(x: 70, y: 570, width: 940, height: 760)
  let ratio = min(rect.width / CGFloat(cg.width), rect.height / CGFloat(cg.height))
  let w = CGFloat(cg.width) * ratio, h = CGFloat(cg.height) * ratio
  ctx.setFillColor(CGColor(red: 0.09, green: 0.11, blue: 0.16, alpha: 1)); ctx.fill(rect)
  ctx.draw(cg, in: CGRect(x: rect.midX - w/2, y: rect.midY - h/2, width: w, height: h))
 }
 drawText("NOFRAME", x: 72, y: 1640, size: 38, color: NSColor(calibratedRed: 0.5, green: 0.85, blue: 1, alpha: 1), context: ctx)
 drawText(scene.1, x: 72, y: 1500, size: 62, color: .white, context: ctx)
 drawText(scene.2, x: 72, y: 1380, size: 34, color: NSColor(white: 0.82, alpha: 1), context: ctx)
 let captions = ["如果你的博客，不止用来写文章？", "文章、作品、实验与笔记，放进自己的数字空间。", "写作、搜索、互动、实时聊天，让想法彼此连接。", "用管理后台与数据面板，持续整理与运营。", "NOFRAME，个人数字实验室。"]
 drawText(captions[min(frame / 100, 4)], x: 72, y: 330, size: 33, color: .white, context: ctx)
 drawText("个人数字实验室", x: 72, y: 100, size: 28, color: NSColor(white: 0.6, alpha: 1), context: ctx)
 let time = CMTime(value: Int64(frame), timescale: fps)
 if !adaptor.append(pixel, withPresentationTime: time) { fatalError("append failed: \(writer.error?.localizedDescription ?? "unknown")") }
 CVPixelBufferUnlockBaseAddress(pixel, [])
}
input.markAsFinished()
let sem = DispatchSemaphore(value: 0)
writer.finishWriting { sem.signal() }
sem.wait()
if writer.status != .completed { fatalError(writer.error?.localizedDescription ?? "write failed") }
print(output.path)
