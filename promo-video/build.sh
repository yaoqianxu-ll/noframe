#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")/.."
OUT="promo-video"
FONT="/System/Library/Fonts/Supplemental/Songti.ttc"
make_scene() {
  local img="$1" dur="$2" title="$3" sub="$4" out="$5"
  ffmpeg -y -loglevel error -loop 1 -framerate 25 -i "$img" \
    -f lavfi -i "color=c=#101521:s=1080x1920:r=25:d=${dur}" \
    -filter_complex "[0:v]scale=940:760:force_original_aspect_ratio=decrease,pad=940:760:(ow-iw)/2:(oh-ih)/2:color=#171d2b,format=yuv420p[shot];[1:v][shot]overlay=70:570,drawbox=x=0:y=0:w=1080:h=1920:color=#090d14@0.20:t=fill,drawtext=fontfile=${FONT}:text='NOFRAME':fontcolor=#80d8ff:fontsize=38:x=72:y=130,drawtext=fontfile=${FONT}:text='${title}':fontcolor=white:fontsize=62:x=72:y=260:line_spacing=18,drawtext=fontfile=${FONT}:text='${sub}':fontcolor=#c5ccda:fontsize=34:x=72:y=430:line_spacing=14,drawtext=fontfile=${FONT}:text='个人数字实验室':fontcolor=#929bad:fontsize=28:x=72:y=1770[v]" \
    -map '[v]' -t "$dur" -an -c:v libx264 -preset ultrafast -crf 19 -pix_fmt yuv420p "$OUT/$out"
}
make_scene docs/images/home-dark.jpg 4 "你的博客" "可以不止是博客" 01.mp4
make_scene docs/images/article.jpg 4 "文章 · 作品 · 实验 · 笔记" "把想法，安放在自己的数字空间" 02.mp4
make_scene docs/images/chat.jpg 4 "写作、搜索、互动" "让创作和交流自然连接" 03.mp4
make_scene docs/images/admin.jpg 4 "从创作到管理" "内容与数据，一站整理" 04.mp4
make_scene docs/images/mobile.jpg 4 "NOFRAME" "个人数字实验室" 05.mp4
cat > "$OUT/segments.txt" <<'EOF'
file '01.mp4'
file '02.mp4'
file '03.mp4'
file '04.mp4'
file '05.mp4'
EOF
(cd "$OUT" && ffmpeg -y -loglevel error -f concat -safe 0 -i segments.txt -i 旁白.aiff \
  -vf "subtitles=字幕.srt:force_style='FontName=Songti SC,FontSize=22,PrimaryColour=&H00FFFFFF,OutlineColour=&H99090D14,BorderStyle=3,Outline=1,Shadow=0,Alignment=2,MarginV=150'" \
  -map 0:v -map 1:a -t 20 -c:v libx264 -preset medium -crf 20 -pix_fmt yuv420p -r 25 \
  -c:a aac -b:a 160k -shortest -movflags +faststart NOFRAME_抖音宣传_20s.mp4)
rm -f "$OUT"/0[1-5].mp4 "$OUT/segments.txt"
