# VoiceForge APK (standalone, downloadable)
Own ElevenLabs-style voice studio on your phone. Big buttons, long-press/hover any button for plain-English meaning.

## Install
1. Download `VoiceForge.apk` (release `latest-apk`, or `~/workspace/your_files/VoiceForge.apk`).
2. Tap it on the phone -> Allow install from this source if asked -> Install -> Open.
3. Works immediately offline with labeled device-voice fallback (play + WAV save to Downloads).

## Full voices (server mode)
Full VoiceForge voices (Gemini 3.8 TTS inside VoiceForge, free key pool rotating server-side, $0) need the VoiceForge server running (VM `127.0.0.1:8765`, or same-Wi-Fi address). In app section 4 paste e.g. `http://192.168.1.50:8765`, Save, Test. Keys stay on server, NEVER in APK. Server mode: MP3 download + real clone profiles.
Offline/no server: 8 presets via device TTS (pitch/rate/locale matched), labeled fallback; clone = local pitch-matched approx profile, consent-gated.
Clone is approximation, not exact. Consent required, no impersonation.

## Build
No Java/SDK on build box -> GitHub Actions (phone-agent route): push -> build-apk -> artifact + release `latest-apk`. Debug-signed, installs directly.
Team (1 job each): Guillermo Rauch APK/UI, Demis Hassabis core, Gene Dodaro QC/tests.
