# VoxLite Keyboard

A lightweight Android input method for Hindi, English and Hinglish voice typing.

## Included in v0.1.1

- Selectable Android keyboard (IME), not a separate transcription screen.
- English QWERTY layout with a number row.
- Hindi Devanagari layout with vowels, consonants and common matras.
- Two symbol pages with common punctuation, currency signs, brackets, mathematical symbols and Devanagari punctuation.
- Clipboard toolbar: Copy, Paste, Cut and Select All.
- Round microphone key in the keyboard.
- Hindi, English and Auto speech-language selection.
- Basic transcript cleanup: repeated adjacent words/short phrases, spacing and end punctuation.
- Inserts recognised text directly at the active cursor.
- Android 10 minimum (API 29) and 32-bit ARM (armeabi-v7a) build target.

## Speech recognition and offline limitation

v0.1 uses Android's installed SpeechRecognizer service. VoxLite requests offline recognition using Android's EXTRA_PREFER_OFFLINE flag. Android documents this as a preference that a recognition provider may ignore. Therefore offline operation depends on the recognition service and downloaded language packs installed on the phone. This first build does not bundle Whisper or an on-device language model.

The text cleanup is deliberately conservative. It removes obvious adjacent repetitions and adds basic punctuation; it is not Claude-level semantic rewriting and does not invent missing words. Nearby text is used only to decide whether the inserted sentence should start with a capital letter. Advanced context-aware rewriting is not included in v0.1.

## Install

1. Install the APK from the latest GitHub Release.
2. Open VoxLite Keyboard and allow microphone permission.
3. Tap **Enable VoxLite keyboard** and switch it on in Android settings.
4. Tap **Select VoxLite keyboard** and choose VoxLite.
5. Open WhatsApp, Notes or another text field and select the round microphone key.

## Build

The GitHub Actions workflow builds a debug APK for armeabi-v7a and uploads it as a workflow artifact. It also updates the rolling **nightly** GitHub Release.

Run from the project root:

    gradle --no-daemon :app:assembleDebug

## Compatibility

- Minimum Android: 10 (API 29)
- Target Android: 12L (API 32)
- ABI: armeabi-v7a
- No native libraries or bundled speech model in this first version.

## Privacy

VoxLite itself does not contain network code or request the Internet permission. Speech recognition is delegated to the system recognition provider selected on Android; that provider may have its own network and privacy behaviour. Review the provider's settings before using sensitive dictation.

## License

MIT
