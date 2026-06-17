"""Download a small Alzheimer MRI training set from public GitHub repos."""
from __future__ import annotations

import json
import urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "tools" / "training_data"

DATASETS = {
    "Mild Demented": [
        "https://raw.githubusercontent.com/SudarshanGouda/Alzheimer_MRI/main/mildDem716.jpg",
    ],
    "Moderate Demented": [
        "https://raw.githubusercontent.com/SudarshanGouda/Alzheimer_MRI/main/moderateDem47.jpg",
    ],
    "Non Demented": [
        "https://raw.githubusercontent.com/SudarshanGouda/Alzheimer_MRI/main/nonDem2546.jpg",
    ],
    "Very Mild Demented": [
        "https://raw.githubusercontent.com/SudarshanGouda/Alzheimer_MRI/main/verymildDem1782.jpg",
    ],
}

GITHUB_FOLDERS = {
    "Non Demented": "https://api.github.com/repos/Pinkshepz/Alzheimers-Class/contents/Image-dataset/train/NonDemented?per_page=100",
    "Very Mild Demented": "https://api.github.com/repos/Pinkshepz/Alzheimers-Class/contents/Image-dataset/train/VeryMildDemented?per_page=100",
    "Mild Demented": "https://api.github.com/repos/Pinkshepz/Alzheimers-Class/contents/Image-dataset/train/MildDemented?per_page=100",
    "Moderate Demented": "https://api.github.com/repos/Pinkshepz/Alzheimers-Class/contents/Image-dataset/train/ModerateDemented?per_page=100",
}


def download(url: str, dest: Path) -> None:
    dest.parent.mkdir(parents=True, exist_ok=True)
    if dest.exists() and dest.stat().st_size > 0:
        return
    with urllib.request.urlopen(url, timeout=60) as response:
        dest.write_bytes(response.read())


def fetch_github_folder(api_url: str, label: str, limit: int = 80) -> int:
    count = 0
    with urllib.request.urlopen(api_url, timeout=60) as response:
        entries = json.load(response)
    for entry in entries:
        if entry.get("type") != "file":
            continue
        name = entry["name"]
        if not name.lower().endswith((".jpg", ".jpeg", ".png")):
            continue
        dest = OUT / label / f"github_{count}_{name}"
        download(entry["download_url"], dest)
        count += 1
        if count >= limit:
            break
    return count


def main() -> None:
    for label, urls in DATASETS.items():
        for index, url in enumerate(urls):
            download(url, OUT / label / f"seed_{index}_{Path(url).name}")

    for label, api_url in GITHUB_FOLDERS.items():
        fetched = fetch_github_folder(api_url, label)
        print(f"{label}: {fetched} images")

    total = sum(1 for _ in OUT.rglob("*") if _.suffix.lower() in {".jpg", ".jpeg", ".png"})
    print(f"Total images: {total}")
    if total < 16:
        raise SystemExit("Not enough training images downloaded")


if __name__ == "__main__":
    main()
