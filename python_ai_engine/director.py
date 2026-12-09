"""
Z Media Editor — Explainable AI Director & FFmpeg Render Plan Generator
"""
from dataclasses import dataclass, asdict
import json
from typing import List


@dataclass
class DirectorDecision:
    decision_type: str
    start_ms: int
    end_ms: int
    confidence: float
    reason: str
    reversible: bool = True
    enabled: bool = True


def build_director_plan(beats: List[dict], min_confidence: float = 0.72) -> List[DirectorDecision]:
    decisions: List[DirectorDecision] = []
    for b in beats:
        if b.get("brightness", 0.5) < 0.35:
            decisions.append(
                DirectorDecision(
                    decision_type="COLOR",
                    start_ms=b["start_ms"],
                    end_ms=b["end_ms"],
                    confidence=0.86,
                    reason="Underexposed scene detected; lift shadows and contrast gently.",
                )
            )
        if not b.get("has_speech", True) and (b["end_ms"] - b["start_ms"]) >= 1200:
            conf = 0.81
            decisions.append(
                DirectorDecision(
                    decision_type="CUT" if conf >= min_confidence else "KEEP",
                    start_ms=b["start_ms"],
                    end_ms=b["end_ms"],
                    confidence=conf,
                    reason="Empty dead-air interval without meaningful dramatic pause.",
                    enabled=conf >= min_confidence,
                )
            )
    return decisions


def build_ffmpeg_command(
    input_path: str,
    output_path: str,
    width: int = 1920,
    height: int = 1080,
    crf: int = 18,
    codec: str = "libx264",
) -> List[str]:
    vf = f"scale={width}:{height}:flags=lanczos,eq=contrast=1.06:saturation=1.08,unsharp=5:5:0.45:5:5:0.0"
    return [
        "ffmpeg",
        "-y",
        "-i",
        input_path,
        "-vf",
        vf,
        "-af",
        "loudnorm=I=-16:TP=-1.5:LRA=11",
        "-c:v",
        codec,
        "-crf",
        str(crf),
        "-preset",
        "medium",
        "-c:a",
        "aac",
        "-b:a",
        "192k",
        output_path,
    ]
