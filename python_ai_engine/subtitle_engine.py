"""
Z Media Editor — Offline Faster-Whisper Subtitle Engine
Supports English, Hindi (Devanagari), and Hinglish mixed speech with word timestamps.
"""
from dataclasses import dataclass, asdict
from typing import List, Optional


@dataclass
class WordSpan:
    word: str
    start_ms: int
    end_ms: int


@dataclass
class CaptionSegment:
    start_ms: int
    end_ms: int
    text: str
    language: str
    words: List[WordSpan]


def transcribe_offline(
    audio_or_video_path: str,
    model_size: str = "tiny",
    language: Optional[str] = None,
) -> List[CaptionSegment]:
    from faster_whisper import WhisperModel

    model = WhisperModel(model_size, device="cpu", compute_type="int8")
    segments, info = model.transcribe(
        audio_or_video_path,
        language=None if language in (None, "auto") else language,
        word_timestamps=True,
        vad_filter=True,
    )
    out: List[CaptionSegment] = []
    for seg in segments:
        words = [
            WordSpan(
                word=w.word.strip(),
                start_ms=int(w.start * 1000),
                end_ms=int(w.end * 1000),
            )
            for w in (seg.words or [])
        ]
        out.append(
            CaptionSegment(
                start_ms=int(seg.start * 1000),
                end_ms=int(seg.end * 1000),
                text=seg.text.strip(),
                language=info.language,
                words=words,
            )
        )
    return out
