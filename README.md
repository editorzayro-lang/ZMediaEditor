# Z Media Editor

**Z Media Editor** is an offline-first, AI-powered automatic video editing studio built with **Kotlin**, **Jetpack Compose (Material 3)**, **Jetpack Media3 (ExoPlayer + Transformer + Effect)**, **Room**, **WorkManager**, and a companion **Python AI Engine** (`python_ai_engine/`).

## Core Workflow
`Raw Video (Photo Picker / SAF)` → `Chunked MediaCodec Audio VAD + Frame CV` → `Explainable AI Analysis Report` → `Reversible AI Director Plan` → `Multi-Track Studio & Subtitles/Graphics/Audio/Color` → `Media3 Transformer Hardware MP4 Export (720p / 1080p / 2K / 4K)`

## Architecture
- `com.example.domain.model`: Immutable project, scene, subtitle, motion graphic, audio mix, color grade, and export configurations.
- `com.example.engine.audio`:
  - `ChunkedAudioAnalyzer`: Bounded-buffer `MediaExtractor` + `MediaCodec` PCM streaming for long videos without loading raw media into RAM.
  - `SoundAssetGenerator`: Synthesizes local royalty-free WAV music beds & SFX (whoosh, impact, pop, click, riser) offline.
  - `VoicePriorityAudioProcessor`: Real Media3 `AudioProcessor` for vocal gain and soft-knee anti-clipping.
- `com.example.engine.video`:
  - `VideoAnalyzerEngine`: Metadata extraction, scaled frame CV (exposure, sharpness, motion, scene cuts), and disk-cached thumbnails.
  - `LocalSpeechSubtitleEngine`: Multilingual English / Hindi (Devanagari) / Hinglish timed caption generator.
  - `DeviceCapabilityInspector`: Hardware H.264/HEVC, 4K capability, RAM, storage, and thermal checks.
  - `SampleStudioVideoGenerator`: Local H.264/AAC MP4 generator for offline testing.
- `com.example.engine.director`: `AiDirectorEngine` creating confidence-scored, reversible editing decisions (`CUT`, `KEEP`, `ZOOM`, `GRAPHIC`, `SFX`, `MUSIC`, `COLOR`).
- `com.example.engine.export`: `VideoExportEngine` & `VideoExportWorker` running Media3 `Transformer` compositions with `BitmapOverlayRenderer`, `Presentation`, color shaders, and `MediaStore` Gallery export.
- `python_ai_engine/`: OpenCV (`analyzer.py`), Faster-Whisper (`subtitle_engine.py`), and FFmpeg director (`director.py`) studio companion scripts.
