// 核对成片：时长、分辨率、帧数、音轨，并可导出若干帧做目检。
// 用法：swift probe.swift <video.mp4> [outDir] [t1 t2 ...]
import Foundation
import AVFoundation
import CoreGraphics
import ImageIO

let a = CommandLine.arguments
guard a.count >= 2 else { fatalError("usage: probe.swift <video.mp4> [outDir] [t1 t2 ...]") }
let url = URL(fileURLWithPath: a[1])
let asset = AVURLAsset(url: url)

let duration = try await asset.load(.duration)
let videoTracks = try await asset.loadTracks(withMediaType: .video)
let audioTracks = try await asset.loadTracks(withMediaType: .audio)

print("duration: \(String(format: "%.3f", CMTimeGetSeconds(duration)))s")
if let v = videoTracks.first {
  let size = try await v.load(.naturalSize)
  let fps = try await v.load(.nominalFrameRate)
  let range = try await v.load(.timeRange)
  let rate = try await v.load(.estimatedDataRate)
  let seconds = CMTimeGetSeconds(range.duration)
  print("video: \(Int(size.width))x\(Int(size.height)) @\(fps)fps, \(fps * Float(seconds)) frames, bitrate≈\(Int(rate / 1000))kbps")
}
if let au = audioTracks.first {
  let range = try await au.load(.timeRange)
  let rate = try await au.load(.estimatedDataRate)
  print("audio: \(String(format: "%.3f", CMTimeGetSeconds(range.duration)))s, bitrate≈\(Int(rate / 1000))kbps")
}

if a.count > 3 {
  let dir = a[2]
  try? FileManager.default.createDirectory(atPath: dir, withIntermediateDirectories: true)
  let gen = AVAssetImageGenerator(asset: asset)
  gen.requestedTimeToleranceBefore = .zero
  gen.requestedTimeToleranceAfter = .zero
  for s in a.dropFirst(3) {
    guard let t = Double(s) else { continue }
    let time = CMTime(seconds: t, preferredTimescale: 600)
    do {
      let (img, _) = try await gen.image(at: time)
      let out = URL(fileURLWithPath: "\(dir)/v\(String(format: "%05.2f", t)).png")
      guard let dest = CGImageDestinationCreateWithURL(out as CFURL, "public.png" as CFString, 1, nil) else {
        print("frame \(t)s: cannot create \(out.path)")
        continue
      }
      CGImageDestinationAddImage(dest, img, nil)
      CGImageDestinationFinalize(dest)
      print("frame \(t)s → \(out.path)")
    } catch {
      print("frame \(t)s: FAILED \(error.localizedDescription)")
    }
  }
}
