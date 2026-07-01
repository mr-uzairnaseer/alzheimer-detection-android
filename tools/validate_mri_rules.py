"""Verify strict MRI appearance rules against sample and synthetic images."""
from __future__ import annotations

from pathlib import Path

import numpy as np
from PIL import Image

SAMPLE = 96
TEST = Path(__file__).resolve().parents[1] / "tools" / "test_images"

MAX_AVG_CHROMA = 0.04
MIN_GRAYSCALE_PIXEL_RATIO = 0.95
MIN_DARK_PIXEL_RATIO = 0.35
MAX_BORDER_MEAN_INTENSITY = 30
MIN_CENTER_BORDER_CONTRAST = 45
MIN_CENTER_MEAN = 50
MAX_CENTER_MEAN = 210
MIN_MEAN_INTENSITY = 40
MAX_MEAN_INTENSITY = 125
MIN_INTENSITY_STD_DEV = 40
MAX_INTENSITY_STD_DEV = 100


def analyze(arr: np.ndarray) -> dict:
    img = np.asarray(Image.fromarray(arr).convert("RGB").resize((SAMPLE, SAMPLE)))
    r, g, b = img[..., 0], img[..., 1], img[..., 2]
    chroma = (img.max(axis=2) - img.min(axis=2)) / 255.0
    intensity = 0.299 * r + 0.587 * g + 0.114 * b

    border_mask = np.zeros((SAMPLE, SAMPLE), bool)
    t = 8
    border_mask[:t, :] = border_mask[-t:, :] = border_mask[:, :t] = border_mask[:, -t:] = True

    c0 = SAMPLE // 2 - 20
    c1 = SAMPLE // 2 + 20
    center_mask = np.zeros((SAMPLE, SAMPLE), bool)
    center_mask[c0:c1, c0:c1] = True

    border_mean = intensity[border_mask].mean()
    center_mean = intensity[center_mask].mean()

    return {
        "avg_chroma": float(chroma.mean()),
        "gray_ratio": float((chroma < (10 / 255)).mean()),
        "dark_ratio": float((intensity < 40).mean()),
        "border_mean": float(border_mean),
        "center_mean": float(center_mean),
        "contrast": float(center_mean - border_mean),
        "mean": float(intensity.mean()),
        "std": float(intensity.std()),
    }


def is_valid(stats: dict) -> bool:
    return (
        stats["avg_chroma"] <= MAX_AVG_CHROMA
        and stats["gray_ratio"] >= MIN_GRAYSCALE_PIXEL_RATIO
        and stats["dark_ratio"] >= MIN_DARK_PIXEL_RATIO
        and stats["border_mean"] <= MAX_BORDER_MEAN_INTENSITY
        and stats["contrast"] >= MIN_CENTER_BORDER_CONTRAST
        and MIN_CENTER_MEAN <= stats["center_mean"] <= MAX_CENTER_MEAN
        and MIN_MEAN_INTENSITY <= stats["mean"] <= MAX_MEAN_INTENSITY
        and MIN_INTENSITY_STD_DEV <= stats["std"] <= MAX_INTENSITY_STD_DEV
    )


def main() -> None:
  cases = {
      "mri_mild": np.asarray(Image.open(TEST / "mildDem716.jpg").convert("RGB")),
      "hand_color": np.random.randint([140, 90, 70], [200, 140, 110], (256, 256, 3), dtype=np.uint8),
      "hand_gray": np.full((256, 256, 3), 140, dtype=np.uint8),
      "selfie": np.random.randint(50, 220, (256, 256, 3), dtype=np.uint8),
      "white": np.full((256, 256, 3), 255, dtype=np.uint8),
  }

  for name, arr in cases.items():
      stats = analyze(arr)
      ok = is_valid(stats)
      print(name, "PASS" if ok else "REJECT", stats)

  if not is_valid(analyze(cases["mri_mild"])):
      raise SystemExit("MRI sample should pass")
  if any(is_valid(analyze(arr)) for key, arr in cases.items() if key != "mri_mild"):
      raise SystemExit("Non-MRI sample should be rejected")


if __name__ == "__main__":
    main()
