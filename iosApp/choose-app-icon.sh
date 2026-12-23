#!/bin/sh
# Prepares the asset catalog for the "Resources" build phase: a copy of Assets.xcassets whose AppIcon shows the kind of build.
# "9" (the icon of the catalog itself) is the public release, "B" a beta and "D" a debug build.
# The icon set is always called AppIcon, so Info.plist and the build settings are the same for every build.
set -eu

version_file="$SRCROOT/../shared/src/commonMain/kotlin/io/github/opensudokuce/OpenSudokuVersion.kt"
output="$DERIVED_FILE_DIR/GeneratedAssets/Assets.xcassets"

if [ "$CONFIGURATION" = "Debug" ]; then
    icons="$SRCROOT/AppIcons/Debug"
elif grep -q 'const val IS_BETA = true' "$version_file"; then
    icons="$SRCROOT/AppIcons/Beta"
elif grep -q 'const val IS_BETA = false' "$version_file"; then
    icons=""
else
    echo "error: IS_BETA not found in $version_file"
    exit 1
fi

rm -rf "$output"
mkdir -p "$(dirname "$output")"
cp -R "$SRCROOT/iosApp/Assets.xcassets" "$output"
if [ -n "$icons" ]; then
    cp "$icons/"*.png "$output/AppIcon.appiconset/"
fi
echo "App icon: ${icons:-public release}"
