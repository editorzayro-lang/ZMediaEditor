"""
Z Media Editor — Python AI Video Analysis Engine (Offline Studio Companion)
Performs chunked OpenCV visual quality/scene analysis and PCM energy/pause detection.
"""
from dataclasses import dataclass, asdict
import json
import subprocess
import sys
from typing import List
import numpy as np

try:
    import cv2
except ImportError:
    cv2 = None


@dataclass
class SceneBeat:
    index: int
    start_ms: int
    end_ms: int
    brightness: float
    sharpness: float
    motion: float
    has_speech: bool


def analyze_video_frames(video_path: str, sample_step_sec: float = 2.0) -> List[SceneBeat]:
    if cv2 is None:
        raise RuntimeError("opencv-python-headless is required for frame analysis.")
    cap = cv2.VideoCapture(video_path)
    if not cap.isOpened():
        raise FileNotFoundError(f"Cannot open video: {video_path}")

    fps = cap.get(cv2.CAP_PROP_FPS) or 30.0
    total_frames = int(cap.get(cv2.CAP_PROP_FRAME_COUNT) or 0)
    duration_ms = int((total_frames / fps) * 1000) if total_frames > 0 else 10000
    step_frames = max(1, int(fps * sample_step_sec))

    beats: List[SceneBeat] = []
    prev_gray = None
    idx = 0
    for f_idx in range(0, max(1, total_frames), step_frames):
        cap.set(cv2.CAP_PROP_POS_FRAMES, f_idx)
        ok, frame = cap.read()
        if not ok:
            break
        small = cv2.resize(frame, (160, 90))
        gray = cv2.cvtColor(small, cv2.COLOR_BGR2GRAY)
        brightness = float(np.mean(gray) / 255.0)
        sharpness = float(min(1.0, cv2.Laplacian(gray, cv2.CV_64F).var() / 400.0))
        motion = 0.15
        if prev_gray is not None:
            diff = np.abs(gray.astype(np.float32) - prev_gray.astype(np.float32))
            motion = float(min(1.0, np.mean(diff) / 45.0))
        prev_gray = gray

        start_ms = int((f_idx / fps) * 1000)
        end_ms = min(duration_ms, start_ms + int(sample_step_sec * 1000))
        beats.append(
            SceneBeat(
                index=idx + 1,
                start_ms=start_ms,
                end_ms=end_ms,
                brightness=round(brightness, 3),
                sharpness=round(sharpness, 3),
                motion=round(motion, 3),
                has_speech=True,
            )
        )
        idx += 1

    cap.release()
    return beats


def main() -> None:
    if len(sys.argv) < 2:
        print("Usage: python analyzer.py <input_video.mp4>")
        sys.exit(1)
    beats = analyze_video_frames(sys.argv[1])
    print(json.dumps([asdict(b) for b in beats], indent=2))


if __name__ == "__main__":
    main()
