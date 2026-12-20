#!/usr/bin/env bash
# Creates the 1000x1000 px map used by the service (needs curl and ImageMagick).
# Usage: ./create_map.sh LAT LON [ZOOM]     e.g. ./create_map.sh 54.3500 18.6500 15
# Afterwards copy the printed values to MapSource.kt.
# Keep the number of downloads low: https://operations.osmfoundation.org/policies/tiles/
set -euo pipefail

lat=$1; lon=$2; zoom=${3:-15}; size=1000
output="$(cd "$(dirname "$0")" && pwd)/src/main/resources/map.png"
tmp=$(mktemp -d); trap 'rm -rf "$tmp"' EXIT

# Position of the top-left corner of the map in "world pixels" of the Web Mercator tile grid
read -r left top < <(LC_ALL=C awk -v lat="$lat" -v lon="$lon" -v z="$zoom" -v size="$size" 'BEGIN {
    pi = atan2(0, -1); world = 256 * 2 ^ z; phi = lat * pi / 180
    x = (lon + 180) / 360 * world
    y = (1 - log(sin(phi) / cos(phi) + 1 / cos(phi)) / pi) / 2 * world
    printf "%d %d\n", x - size / 2, y - size / 2
}')

tiles=()
first_x=$((left / 256)); last_x=$(((left + size - 1) / 256))
first_y=$((top / 256));  last_y=$(((top + size - 1) / 256))
for ((y = first_y; y <= last_y; y++)); do
    for ((x = first_x; x <= last_x; x++)); do
        curl -fsS -A "osm-static-map-script/1.0" -o "$tmp/$y-$x.png" \
            "https://tile.openstreetmap.org/$zoom/$x/$y.png"
        tiles+=("$tmp/$y-$x.png")
        sleep 0.2
    done
done

mkdir -p "$(dirname "$output")"
magick montage "${tiles[@]}" -tile "$((last_x - first_x + 1))x" -geometry +0+0 "$tmp/all.png"
magick "$tmp/all.png" -crop "${size}x${size}+$((left - first_x * 256))+$((top - first_y * 256))" \
    +repage -strip "$output"

echo "Saved $output"
echo "ZOOM = $zoom, LEFT = $left, TOP = $top"
