#!/usr/bin/env bash
# Downloads the test build's Piper voices (Cori and LJ, trained on public-domain recordings; Piper is MIT) and the
# sherpa-onnx library that runs them (Apache 2.0). Run from the repository root before
# ./gradlew assemblePlayFullPreview. lexicon-en.txt (made by make_lexicon.py) is kept in git.
set -euo pipefail
ver=2.0.3
dest=app/src/preview/assets/piper
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
mkdir -p app/libs "$dest"
aar=app/libs/sherpa-onnx-static-link-onnxruntime-$ver.aar
[ -f "$aar" ] || curl -fsSL --retry 4 -o "$aar" \
  "https://github.com/k2-fsa/sherpa-onnx/releases/download/v$ver/sherpa-onnx-static-link-onnxruntime-$ver.aar"
for v in en_GB-cori-medium en_US-ljspeech-medium; do
  [ -f "$dest/$v.onnx" ] && continue
  curl -fsSL --retry 4 -o "$tmp/v.tar.bz2" \
    "https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/vits-piper-$v.tar.bz2"
  tar -xjf "$tmp/v.tar.bz2" -C "$tmp" "vits-piper-$v/$v.onnx" "vits-piper-$v/tokens.txt"
  cp "$tmp/vits-piper-$v/$v.onnx" "$dest/"
  cp "$tmp/vits-piper-$v/tokens.txt" "$dest/tokens.txt"
done
