"""Verify alzheimer_model.tflite preprocessing against labeled sample MRI images."""
from __future__ import annotations

import os
from pathlib import Path

import numpy as np
from PIL import Image
from ai_edge_litert.interpreter import Interpreter

ROOT = Path(__file__).resolve().parents[1]
MODEL = ROOT / "app" / "src" / "main" / "assets" / "alzheimer_model.tflite"
TEST_DIR = ROOT / "tools" / "test_images"

LABELS = [
    "Mild Demented",
    "Moderate Demented",
    "Non Demented",
    "Very Mild Demented",
]

EXPECTED = {
    "mildDem716.jpg": "Mild Demented",
    "moderateDem47.jpg": "Moderate Demented",
    "nonDem2546.jpg": "Non Demented",
    "verymildDem1782.jpg": "Very Mild Demented",
}


def softmax(scores: np.ndarray) -> np.ndarray:
    shifted = scores - np.max(scores)
    exp = np.exp(shifted)
    return exp / np.sum(exp)


def preprocess(path: Path, mode: str) -> np.ndarray:
    image = Image.open(path).convert("RGB").resize((224, 224), Image.BILINEAR)
    arr = np.asarray(image, dtype=np.float32)

    if mode == "float_0_255":
        pass
    elif mode == "zero_one":
        arr /= 255.0
    elif mode == "minus_one_one":
        arr = (arr - 127.5) / 127.5
    else:
        raise ValueError(mode)

    return np.expand_dims(arr, axis=0)


def predict(interpreter: Interpreter, batch: np.ndarray) -> tuple[str, np.ndarray]:
    input_details = interpreter.get_input_details()[0]
    output_details = interpreter.get_output_details()[0]
    interpreter.set_tensor(input_details["index"], batch.astype(np.float32))
    interpreter.invoke()
    raw = interpreter.get_tensor(output_details["index"])[0]
    probs = softmax(raw)
    idx = int(np.argmax(probs))
    return LABELS[idx], probs


def evaluate(mode: str) -> tuple[int, int]:
    interpreter = Interpreter(model_path=str(MODEL))
    interpreter.allocate_tensors()

    correct = 0
    total = 0
    print(f"\n=== mode: {mode} ===")
    for filename, expected in EXPECTED.items():
        path = TEST_DIR / filename
        if not path.exists():
            print(f"SKIP missing {filename}")
            continue
        pred, probs = predict(interpreter, preprocess(path, mode))
        ok = pred == expected
        correct += int(ok)
        total += 1
        status = "OK" if ok else "MISS"
        print(f"{status} {filename}: expected={expected}, predicted={pred}")
        print("     " + ", ".join(f"{label}={prob:.3f}" for label, prob in zip(LABELS, probs)))
    return correct, total


def main() -> None:
    if not MODEL.exists():
        raise SystemExit(f"Model not found: {MODEL}")

    interpreter = Interpreter(model_path=str(MODEL))
    interpreter.allocate_tensors()
    inp = interpreter.get_input_details()[0]
    out = interpreter.get_output_details()[0]
    print("Model:", MODEL)
    print("Input:", inp["shape"], inp["dtype"])
    print("Output:", out["shape"], out["dtype"])

    results = {}
    for mode in ("float_0_255", "zero_one", "minus_one_one"):
        results[mode] = evaluate(mode)

    best_mode = max(results, key=lambda m: results[m][0])
    correct, total = results[best_mode]
    print(f"\nBest mode: {best_mode} ({correct}/{total} correct)")
    if correct < total:
        raise SystemExit(1)


if __name__ == "__main__":
    main()
