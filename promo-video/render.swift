import Foundation
import AVFoundation
import AppKit
import CoreText

let root = URL(fileURLWithPath: FileManager.default.currentDirectoryPath)
let scenes: [(String,String,String)] = [
 ("docs/images/home-dark.jpg", "博客，不止是文章", "一个属于自己的数字空间"),
 ("docs/images/article.jpg", "写文章，也展示作品", "Journal  ·  Works  ·  Notes"),
 ("docs/images/chat.jpg", "让想法继续发生", "搜索、互动、实时交流"),
 ("docs/images/admin.jpg", "创作，也能好好管理", "内容与数据，一站整理"),
 ("docs/images/mobile.jpg", "NOFRAME", "个人数字实验室")
]
let width=1080, height=1920, fps:Int32=25, total=500
let out=root.appendingPathComponent("promo-video/NOFRAME_抖音宣传_20s.mp4")
try? FileManager.default.removeItem(at: out)
let cgImages = scenes.map { item -> CGImage in
 let image=NSImage(contentsOf:root.appendingPathComponent(item.0))!
 return image.cgImage(forProposedRect:nil,context:nil,hints:nil)!
}
let writer=try AVAssetWriter(outputURL:out,fileType:.mp4)
let input=AVAssetWriterInput(mediaType:.video,outputSettings:[AVVideoCodecKey:AVVideoCodecType.h264,AVVideoWidthKey:width,AVVideoHeightKey:height,AVVideoCompressionPropertiesKey:[AVVideoAverageBitRateKey:7_000_000,AVVideoProfileLevelKey:AVVideoProfileLevelH264HighAutoLevel]])
let adaptor=AVAssetWriterInputPixelBufferAdaptor(assetWriterInput:input,sourcePixelBufferAttributes:[kCVPixelBufferPixelFormatTypeKey as String:kCVPixelFormatType_32ARGB,kCVPixelBufferWidthKey as String:width,kCVPixelBufferHeightKey as String:height,kCVPixelBufferCGImageCompatibilityKey as String:true,kCVPixelBufferCGBitmapContextCompatibilityKey as String:true])
writer.add(input); writer.startWriting(); writer.startSession(atSourceTime:.zero)
func text(_ s:String,_ x:CGFloat,_ y:CGFloat,_ size:CGFloat,_ color:NSColor,_ c:CGContext){
 let f=CTFontCreateWithName("Songti SC" as CFString,size,nil)
 let line=CTLineCreateWithAttributedString(NSAttributedString(string:s,attributes:[.font:f,.foregroundColor:color]))
 c.textPosition=CGPoint(x:x,y:y); CTLineDraw(line,c)
}
func smooth(_ x:CGFloat)->CGFloat { let v=max(0,min(1,x)); return v*v*(3-2*v) }
for frame in 0..<total {
 while !input.isReadyForMoreMediaData { Thread.sleep(forTimeInterval:0.002) }
 let scene=frame/100, local=frame%100, p=CGFloat(local)/100
 var pb:CVPixelBuffer?; CVPixelBufferPoolCreatePixelBuffer(kCFAllocatorDefault,adaptor.pixelBufferPool!,&pb)
 let pixel=pb!; CVPixelBufferLockBaseAddress(pixel,[])
 let c=CGContext(data:CVPixelBufferGetBaseAddress(pixel),width:width,height:height,bitsPerComponent:8,bytesPerRow:CVPixelBufferGetBytesPerRow(pixel),space:CGColorSpaceCreateDeviceRGB(),bitmapInfo:CGImageAlphaInfo.noneSkipFirst.rawValue)!
 c.setFillColor(CGColor(red:0.025,green:0.035,blue:0.06,alpha:1)); c.fill(CGRect(x:0,y:0,width:width,height:height))
 // subtle ambient light pools
 let colors=[CGColor(red:0.02,green:0.36,blue:0.48,alpha:0.30),CGColor(red:0.16,green:0.12,blue:0.48,alpha:0.18),CGColor(red:0.025,green:0.035,blue:0.06,alpha:0)] as CFArray
 let gradient=CGGradient(colorsSpace:CGColorSpaceCreateDeviceRGB(),colors:colors,locations:[0,0.42,1])!
 c.drawRadialGradient(gradient,startCenter:CGPoint(x:880,y:1360),startRadius:0,endCenter:CGPoint(x:880,y:1360),endRadius:790,options:[])
 // progress marker and compact identity
 text("NOFRAME",72,1760,34,NSColor(calibratedRed:0.48,green:0.9,blue:1,alpha:1),c)
 text(String(format:"0%d  /  05",scene+1),850,1760,24,NSColor(white:0.62,alpha:1),c)
 // headline, staggered entrance
 let enter=smooth((p-0.04)/0.24)
 c.saveGState(); c.translateBy(x:0,y:-CGFloat(1-enter)*48)
 text(scenes[scene].1,72,1590,58,.white,c)
 text(scenes[scene].2,74,1518,28,NSColor(white:0.70,alpha:1),c)
 c.restoreGState()
 // screenshot card, animated push-in and slight drift
 let card=CGRect(x:58,y:500,width:964,height:880)
 c.setShadow(offset:CGSize(width:0,height:-16),blur:38,color:CGColor(gray:0,alpha:0.48))
 c.setFillColor(CGColor(red:0.10,green:0.13,blue:0.19,alpha:1)); c.fill(card)
 c.setShadow(offset:.zero,blur:0,color:nil)
 let inset=CGRect(x:76,y:518,width:928,height:844)
 let zoom=1.025 + 0.045*p
 let fit=min(inset.width/CGFloat(cgImages[scene].width),inset.height/CGFloat(cgImages[scene].height))*zoom
 let dw=CGFloat(cgImages[scene].width)*fit, dh=CGFloat(cgImages[scene].height)*fit
 let drift=CGFloat(sin(Double(p)*Double.pi))*12
 c.saveGState(); c.clip(to:inset)
 c.draw(cgImages[scene],in:CGRect(x:inset.midX-dw/2+drift,y:inset.midY-dh/2,width:dw,height:dh))
 // Horizontal push transition: the previous page slides out as the next page is revealed.
 if scene > 0 && local < 9 {
  let q=smooth(CGFloat(local)/9)
  let previous=cgImages[scene-1]
  let prevFit=min(inset.width/CGFloat(previous.width),inset.height/CGFloat(previous.height))*1.07
  let pw=CGFloat(previous.width)*prevFit, ph=CGFloat(previous.height)*prevFit
  c.draw(previous,in:CGRect(x:inset.midX-pw/2-CGFloat(1-q)*inset.width,y:inset.midY-ph/2,width:pw,height:ph))
 }
 c.restoreGState()
 // fine cyan edge and moving progress bar
 c.setStrokeColor(CGColor(red:0.30,green:0.88,blue:1,alpha:0.48)); c.setLineWidth(2); c.stroke(card.insetBy(dx:1,dy:1))
 c.setFillColor(CGColor(red:0.30,green:0.88,blue:1,alpha:0.9)); c.fill(CGRect(x:72,y:350,width:CGFloat(936)*p,height:4))
 // transition streaks give each cut a deliberate motion accent
 if local<9 {
  let a=CGFloat(1-local)/9
  c.setFillColor(CGColor(red:0.35,green:0.85,blue:1,alpha:a*0.48))
  c.fill(CGRect(x:0,y:CGFloat(700+local*95),width:1080,height:22+CGFloat(local*4)))
 }
 text("PERSONAL DIGITAL LAB",72,110,19,NSColor(white:0.38,alpha:1),c)
 let t=CMTime(value:Int64(frame),timescale:fps)
 if !adaptor.append(pixel,withPresentationTime:t){fatalError(writer.error?.localizedDescription ?? "frame encode failed")}
 CVPixelBufferUnlockBaseAddress(pixel,[])
}
input.markAsFinished(); let sem=DispatchSemaphore(value:0); writer.finishWriting{sem.signal()}; sem.wait()
guard writer.status == .completed else {fatalError(writer.error?.localizedDescription ?? "video encode failed")}
print(out.path)
