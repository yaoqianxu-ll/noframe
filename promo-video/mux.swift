import Foundation
import AVFoundation
let base = URL(fileURLWithPath: FileManager.default.currentDirectoryPath).appendingPathComponent("promo-video")
let videoURL = base.appendingPathComponent("NOFRAME_抖音宣传_20s.mp4")
let tempURL = base.appendingPathComponent("muxed.mp4")
try? FileManager.default.removeItem(at: tempURL)
let video = AVURLAsset(url: videoURL)
let audio = AVURLAsset(url: base.appendingPathComponent("点击与转场音效.wav"))
let composition = AVMutableComposition()
let vTrack = composition.addMutableTrack(withMediaType: .video, preferredTrackID: kCMPersistentTrackID_Invalid)!
let aTrack = composition.addMutableTrack(withMediaType: .audio, preferredTrackID: kCMPersistentTrackID_Invalid)!
let duration = CMTime(seconds: 20, preferredTimescale: 600)
try vTrack.insertTimeRange(CMTimeRange(start: .zero, duration: duration), of: video.tracks(withMediaType: .video)[0], at: .zero)
let audioDuration = min(audio.duration, duration)
try aTrack.insertTimeRange(CMTimeRange(start: .zero, duration: audioDuration), of: audio.tracks(withMediaType: .audio)[0], at: .zero)
let session = AVAssetExportSession(asset: composition, presetName: AVAssetExportPresetHighestQuality)!
session.outputURL = tempURL
session.outputFileType = .mp4
session.shouldOptimizeForNetworkUse = true
let sem = DispatchSemaphore(value: 0)
session.exportAsynchronously { sem.signal() }
sem.wait()
guard session.status == .completed else { fatalError(session.error?.localizedDescription ?? "mux failed") }
try FileManager.default.removeItem(at: videoURL)
try FileManager.default.moveItem(at: tempURL, to: videoURL)
print(videoURL.path)
