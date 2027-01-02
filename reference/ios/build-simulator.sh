#!/bin/zsh
# Builds the reference app for the iOS simulator into build/GlassReference.app.
set -e
cd "$(dirname "$0")"
rm -rf build/GlassReference.app
mkdir -p build/GlassReference.app
plutil -replace CFBundleSupportedPlatforms -json '["iPhoneSimulator"]' -o build/GlassReference.app/Info.plist Info.plist
xcrun --sdk iphonesimulator swiftc -parse-as-library -O \
    -target "$(uname -m)-apple-ios26.0-simulator" \
    GlassReference.swift Bench.swift BenchPages.swift BenchSystem.swift BenchMeasure.swift BenchNavigation.swift BenchRows.swift BenchGauges.swift BenchDates.swift BenchNotices.swift BenchBoxes.swift BenchWriting.swift BenchPlaces.swift -o build/GlassReference.app/GlassReference
cp ../../fonts/res/font/inter_variable.ttf ../bench/assets/glyphs.txt build/GlassReference.app/
# The bench's pictures are drawn by ../bench/backdrops.py into ../bench/build; without them its scenes stand over black.
for picture in ../bench/build/*.png(N); do cp $picture build/GlassReference.app/; done
codesign --force --sign - build/GlassReference.app
