#!/bin/sh
# Redraws the illustrations and exports them to ../res/drawable-nodpi (card art + square list thumbnails).
set -eu
cd "$(dirname "$0")"
python3 draw.py
OUT=../res/drawable-nodpi; mkdir -p "$OUT"
for f in dis_*.svg; do
    n=${f#dis_}; n=${n%.svg}
    rsvg-convert -w 960 "$f" | magick - -quality 90 "$OUT/art_$n.webp"
    rsvg-convert -w 384 "$f" | magick - -gravity center -crop 240x240+0+0 +repage -quality 90 "$OUT/thumb_$n.webp"
done
