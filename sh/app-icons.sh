#!/bin/bash
# Regenerate PiPal launcher icons from the exported Icon Composer master.
# Monochrome and notification marks come from the MIT-licensed source SVG.
# Needs ImageMagick (magick) and rsvg-convert.
set -euo pipefail
cd "$(dirname "$0")/.."

logo=assets/branding/pipal-icon.png
mark_source=assets/branding/pi-logo.svg
res=app/android/app/src/main/res
ios=app/ios/Runner/Assets.xcassets/AppIcon.appiconset
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
rsvg-convert -w 1024 -h 1024 "$mark_source" -o "$tmp/mark.png"

# iOS: every size the set names, with no alpha.
for f in "$ios"/Icon-App-*.png; do
  name=$(basename "$f" .png)
  size=${name#Icon-App-}
  points=${size%%x*}
  scale=${size##*@}
  px=$(python3 -c "print(round($points * ${scale%x}))")
  magick "$logo" -resize "${px}x${px}" -background white -alpha remove -alpha off "$f"
done

# Android: the legacy icon is the exported icon unchanged.
for d in mdpi:48 hdpi:72 xhdpi:96 xxhdpi:144 xxxhdpi:192; do
  magick "$logo" -resize "${d#*:}x${d#*:}" "$res/mipmap-${d%%:*}/ic_launcher.png"
done

# Adaptive foreground: 75% leaves a small safety margin inside system masks.
for d in mdpi:108 hdpi:162 xhdpi:216 xxhdpi:324 xxxhdpi:432; do
  px=${d#*:}
  inner=$((px * 75 / 100))
  magick -size "${px}x${px}" xc:none \( "$logo" -resize "${inner}x${inner}" \) \
    -gravity center -compose over -composite "$res/mipmap-${d%%:*}/ic_launcher_foreground.png"
done

# Themed icons: the source mark in one system-chosen colour.
for d in mdpi:108 hdpi:162 xhdpi:216 xxhdpi:324 xxxhdpi:432; do
  px=${d#*:}
  inner=$((px * 37 / 100))
  magick "$tmp/mark.png" -alpha extract -background white -alpha shape \
    -resize "${inner}x${inner}" -background none -gravity center -extent "${px}x${px}" \
    "$res/mipmap-${d%%:*}/ic_launcher_monochrome.png"
done

# Notification icon: the source mark in white.
for d in mdpi:24 hdpi:36 xhdpi:48 xxhdpi:72 xxxhdpi:96; do
  px=${d#*:}
  inner=$((px * 80 / 100))
  magick "$tmp/mark.png" -alpha extract -background white -alpha shape \
    -resize "${inner}x${inner}" -background none -gravity center -extent "${px}x${px}" \
    "$res/drawable-${d%%:*}/ic_notification.png"
done

echo "icons written; review them before committing"
