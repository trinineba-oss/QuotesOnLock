#!/usr/bin/env bash
# Downloads the test build's Kokoro voice (model, voices, word lists) and the sherpa-onnx library that runs it.
# Both are Apache 2.0. Run from the repository root before ./gradlew assemblePlayFullPreview.
# extra-us.txt and extra-gb.txt (more words, made by extra_lexicon.py) are kept in git.
set -euo pipefail
ver=2.0.3
dest=app/src/preview/assets/kokoro
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
mkdir -p app/libs "$dest"
aar=app/libs/sherpa-onnx-static-link-onnxruntime-$ver.aar
[ -f "$aar" ] || curl -fsSL --retry 4 -o "$aar" \
  "https://github.com/k2-fsa/sherpa-onnx/releases/download/v$ver/sherpa-onnx-static-link-onnxruntime-$ver.aar"
if [ ! -f "$dest/model.int8.onnx" ]; then
  curl -fsSL --retry 4 -o "$tmp/k.tar.bz2" \
    "https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/kokoro-int8-multi-lang-v1_0.tar.bz2"
  tar -xjf "$tmp/k.tar.bz2" -C "$tmp"
  m="$tmp/kokoro-int8-multi-lang-v1_0"
  cp "$m/model.int8.onnx" "$m/voices.bin" "$m/tokens.txt" "$m/lexicon-us-en.txt" "$m/lexicon-gb-en.txt" "$m/LICENSE" "$dest/"
fi
