# Kokoro voice pack: licence check

Checked before any work on an optional, natural-sounding Read aloud voice.

| Part | Licence | Fine for the Play build? |
|---|---|---|
| Kokoro-82M model weights (hexgrad) | Apache 2.0 | Yes, with the licence and a credit in SOURCES.md |
| Voicepacks | Published with the weights under the model card's Apache 2.0 line; not stated separately | Probably; confirm on the model card before shipping |
| Training audio | Some sets are CC BY 3.0 / 4.0 (listed on the model card) | Credit them in SOURCES.md |
| sherpa-onnx (on-device runtime) | Apache 2.0 | Yes |
| espeak-ng (turns spelling into sounds) | **GPL-3.0** | **No, as things stand.** Bundling it makes the whole app GPL-3.0, so its source would have to be published under the GPL. Apps that ship Kokoro this way (SherpaTTS, Marmalade TTS, VoxSherpa) are all GPL-3.0 for this reason. |

## Ways forward

1. **No espeak-ng.** Use a pronunciation dictionary (for example CMUdict, BSD-style licence) and a small rule set for unknown words, feeding phonemes straight to Kokoro. English only, and rare words may be mispronounced. Keeps the app's licence as it is.
2. **A separate GPL app.** A free companion "voice" app that registers as an Android text-to-speech engine; Quotes on Lock uses whatever voice the phone has. The GPL stays in that app.
3. **Leave it.** The phone's built-in voices already work for Read aloud.

Size: the model is about 80 MB (about 40 MB quantised), so it would be a download inside the app, not part of the install.

Recommendation: option 1, if the dictionary voice sounds good enough in a test; otherwise option 3.
