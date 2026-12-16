// 把 PNG 序列 + WAV 编码成 H.264/AAC MP4（走系统 AVFoundation，不依赖 ffmpeg）。
// 用法：swift encode.swift <framesDir> <fps> <audio.wav> <out.mp4>
import Foundation
import AVFoundation
import CoreGraphics
import ImageIO

let a = CommandLine.arguments
guard a.count >= 5 else { fatalError("usage: encode.swift <framesDir> <fps> <audio.wav> <out.mp4>") }
let framesDir = a[1]
let fps = Int32(a[2]) ?? 30
let audioURL = URL(fileURLWithPath: a[3])
let outURL = URL(fileURLWithPath: a[4])
let W = 1920, H = 1080

let files = try FileManager.default.contentsOfDirectory(atPath: framesDir).filter { $0.hasSuffix(".png") }.sorted()
guard let first = files.first else { fatalError("no frames in \(framesDir)") }
guard let src0 = CGImageSourceCreateWithURL(URL(fileURLWithPath: framesDir + "/" + first) as CFURL, nil),
      let img0 = CGImageSourceCreateImageAtIndex(src0, 0, nil) else { fatalError("cannot decode \(first)") }
guard img0.width == W, img0.height == H else { fatalError("frame is \(img0.width)x\(img0.height), expected \(W)x\(H)") }

try? FileManager.default.removeItem(at: outURL)
let writer = try AVAssetWriter(outputURL: outURL, fileType: .mp4)
writer.shouldOptimizeForNetworkUse = true

let videoInput = AVAssetWriterInput(mediaType: .video, outputSettings: [
  AVVideoCodecKey: AVVideoCodecType.h264,
  AVVideoWidthKey: W,
  AVVideoHeightKey: H,
  AVVideoCompressionPropertiesKey: [
    AVVideoAverageBitRateKey: 14_000_000,
    AVVideoProfileLevelKey: AVVideoProfileLevelH264HighAutoLevel,
    AVVideoMaxKeyFrameIntervalKey: 60,
    AVVideoAllowFrameReorderingKey: true
  ],
  AVVideoColorPropertiesKey: [
    AVVideoColorPrimariesKey: AVVideoColorPrimaries_ITU_R_709_2,
    AVVideoTransferFunctionKey: AVVideoTransferFunction_ITU_R_709_2,
    AVVideoYCbCrMatrixKey: AVVideoYCbCrMatrix_ITU_R_709_2
  ]
])
let adaptor = AVAssetWriterInputPixelBufferAdaptor(assetWriterInput: videoInput, sourcePixelBufferAttributes: [
  kCVPixelBufferPixelFormatTypeKey as String: kCVPixelFormatType_32BGRA,
  kCVPixelBufferWidthKey as String: W,
  kCVPixelBufferHeightKey as String: H,
  kCVPixelBufferCGImageCompatibilityKey as String: true,
  kCVPixelBufferCGBitmapContextCompatibilityKey as String: true
])

let audioAsset = AVURLAsset(url: audioURL)
let trackSem = DispatchSemaphore(value: 0)
var audioTrack: AVAssetTrack?
audioAsset.loadTracks(withMediaType: .audio) { tracks, _ in audioTrack = tracks?.first; trackSem.signal() }
trackSem.wait()
guard let audioTrack else { fatalError("no audio track in \(audioURL.path)") }
let audioInput = AVAssetWriterInput(mediaType: .audio, outputSettings: [
  AVFormatIDKey: kAudioFormatMPEG4AAC,
  AVSampleRateKey: 48000,
  AVNumberOfChannelsKey: 2,
  AVEncoderBitRateKey: 192_000
])
let reader = try AVAssetReader(asset: audioAsset)
let readerOutput = AVAssetReaderTrackOutput(track: audioTrack, outputSettings: [
  AVFormatIDKey: kAudioFormatLinearPCM,
  AVLinearPCMBitDepthKey: 16,
  AVLinearPCMIsFloatKey: false,
  AVLinearPCMIsBigEndianKey: false,
  AVLinearPCMIsNonInterleaved: false
])
reader.add(readerOutput)

writer.add(videoInput)
writer.add(audioInput)
writer.startWriting()
writer.startSession(atSourceTime: .zero)
reader.startReading()

// 音频在后台队列持续泵入
let audioQueue = DispatchQueue(label: "audio")
let sem = DispatchSemaphore(value: 0)
audioInput.requestMediaDataWhenReady(on: audioQueue) {
  while audioInput.isReadyForMoreMediaData {
    guard let sb = readerOutput.copyNextSampleBuffer() else {
      audioInput.markAsFinished()
      sem.signal()
      return
    }
    if !audioInput.append(sb) { fatalError("audio append failed: \(writer.error?.localizedDescription ?? "")") }
  }
}

let space = CGColorSpaceCreateDeviceRGB()
let info = CGImageAlphaInfo.noneSkipFirst.rawValue | CGBitmapInfo.byteOrder32Little.rawValue
for (i, f) in files.enumerated() {
  while !videoInput.isReadyForMoreMediaData { Thread.sleep(forTimeInterval: 0.002) }
  let url = URL(fileURLWithPath: framesDir + "/" + f)
  guard let src = CGImageSourceCreateWithURL(url as CFURL, nil), let img = CGImageSourceCreateImageAtIndex(src, 0, nil) else {
    fatalError("cannot decode \(f)")
  }
  var pb: CVPixelBuffer?
  CVPixelBufferPoolCreatePixelBuffer(kCFAllocatorDefault, adaptor.pixelBufferPool!, &pb)
  guard let pixel = pb else { fatalError("pixel buffer failed") }
  CVPixelBufferLockBaseAddress(pixel, [])
  let ctx = CGContext(data: CVPixelBufferGetBaseAddress(pixel), width: W, height: H, bitsPerComponent: 8,
                      bytesPerRow: CVPixelBufferGetBytesPerRow(pixel), space: space, bitmapInfo: info)!
  ctx.draw(img, in: CGRect(x: 0, y: 0, width: W, height: H))
  CVPixelBufferUnlockBaseAddress(pixel, [])
  let t = CMTime(value: Int64(i), timescale: fps)
  if !adaptor.append(pixel, withPresentationTime: t) { fatalError("frame \(f): \(writer.error?.localizedDescription ?? "")") }
}
videoInput.markAsFinished()
sem.wait()
writer.finishWriting {}
while writer.status == .writing { Thread.sleep(forTimeInterval: 0.01) }
guard writer.status == .completed else { fatalError("encode failed: \(writer.error?.localizedDescription ?? "")") }
print("encoded \(files.count) frames → \(outURL.path)")
