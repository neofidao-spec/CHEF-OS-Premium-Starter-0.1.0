#!/usr/bin/env bash
# Prints small contact sheets into the job log so they can be reviewed without downloading artifacts.
set -uo pipefail
directory=app/build/screenshots/chefos_shots
shopt -s nullglob
files=("$directory"/*.png)
[ ${#files[@]} -eq 0 ] && exit 0
command -v montage >/dev/null || { sudo apt-get update -qq; sudo apt-get install -y -qq imagemagick >/dev/null; }
for ((start = 0, sheet = 1; start < ${#files[@]}; start += 5, sheet++)); do
  montage "${files[@]:start:5}" -tile 5x1 -geometry 360x800+6+6 -background '#ff00ff' -quality 70 "/tmp/sheet$sheet.jpg"
  echo "SHEET_BEGIN $sheet"
  base64 -w 200 "/tmp/sheet$sheet.jpg" | sed 's/^/SHEET_DATA /'
  echo "SHEET_END $sheet"
done
