#!/bin/bash
# Regenerate PiPal launcher icons from the exported Icon Composer master.
# The monochrome and notification marks are kept as dedicated assets.
set -euo pipefail
cd "$(dirname "$0")/.."

logo=assets/branding/pipal-icon.png
res=app/android/app/src/main/res
ios=app/ios/Runner/Assets.xcassets/AppIcon.appiconset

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

echo "launcher icons written; review them before committing"
