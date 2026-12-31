#!/usr/bin/env python3
"""
Laptop-schonende OCR-Box-Extraktion aus dem Hugging-Face-Datensatz
`albertobarnabo/synthetic-receipts-ocr` (gefiltert auf deutsche Kassenbons, locale == "DE").

Extrahiert per RapidOCR (ONNX, CPU-only) für 30 deutsche Belege jeweils die
`clean`- und `photo`-Variante (= 60 kompakte JSON-Fixtures mit Bounding-Boxes + Ground Truth)
unter `app/src/test/resources/receipt_image_boxes/`.

Die heruntergeladenen Bilder landen ausschließlich in `scripts/tmp_receipt_images/` (.gitignore),
sodass das Git-Repository schlank bleibt und die JVM-Tests in Sekunden (auch in CI) laufen.
"""

from __future__ import annotations

import argparse
import json
import os
import sys
import time
from pathlib import Path
from typing import Any

import requests
from PIL import Image

HF_ROWS_URL = "https://datasets-server.huggingface.co/rows"
DATASET_NAME = "albertobarnabo/synthetic-receipts-ocr"
REPO_ROOT = Path(__file__).resolve().parent.parent
DEFAULT_OUT_DIR = REPO_ROOT / "app" / "src" / "test" / "resources" / "receipt_image_boxes"
TMP_IMG_DIR = REPO_ROOT / "scripts" / "tmp_receipt_images"


def fetch_german_rows(target_receipts: int, split: str = "eval") -> list[dict[str, Any]]:
    """Lädt fortlaufend Seiten über die Hugging-Face-API und filtert auf locale == 'DE'."""
    de_rows: list[dict[str, Any]] = []
    offset = 0
    page_size = 100

    while len(de_rows) < target_receipts:
        resp = requests.get(
            HF_ROWS_URL,
            params={
                "dataset": DATASET_NAME,
                "config": "default",
                "split": split,
                "offset": offset,
                "length": page_size,
            },
            timeout=30,
        )
        resp.raise_for_status()
        payload = resp.json()
        rows = payload.get("rows", [])
        if not rows:
            break

        for entry in rows:
            row = entry.get("row", {})
            if row.get("locale") == "DE":
                de_rows.append(row)
                if len(de_rows) >= target_receipts:
                    break

        offset += len(rows)
        if len(rows) < page_size:
            break

    return de_rows


def download_image(url: str, dest: Path) -> Path:
    if dest.exists() and dest.stat().st_size > 0:
        return dest
    resp = requests.get(url, timeout=30)
    resp.raise_for_status()
    dest.parent.mkdir(parents=True, exist_ok=True)
    dest.write_bytes(resp.content)
    return dest


def extract_boxes_rapidocr(ocr_engine: Any, img_path: Path) -> list[dict[str, Any]]:
    result, _ = ocr_engine(str(img_path))
    boxes: list[dict[str, Any]] = []
    if not result:
        return boxes

    for entry in result:
        # RapidOCR liefert [polygon, text, confidence]
        polygon, text, _conf = entry[0], entry[1], entry[2]
        clean_text = str(text).strip()
        if not clean_text:
            continue
        xs = [float(pt[0]) for pt in polygon]
        ys = [float(pt[1]) for pt in polygon]
        left = int(round(min(xs)))
        top = int(round(min(ys)))
        right = max(left + 1, int(round(max(xs))))
        bottom = max(top + 1, int(round(max(ys))))
        boxes.append(
            {
                "text": clean_text,
                "left": left,
                "top": top,
                "right": right,
                "bottom": bottom,
            }
        )
    return boxes


def extract_boxes_from_dataset(raw_words_json: str) -> list[dict[str, Any]]:
    words = json.loads(raw_words_json) if raw_words_json else []
    boxes: list[dict[str, Any]] = []
    for w in words:
        clean_text = str(w.get("text", "")).strip()
        if not clean_text:
            continue
        left = int(round(float(w["x0"])))
        top = int(round(float(w["y0"])))
        right = max(left + 1, int(round(float(w["x1"]))))
        bottom = max(top + 1, int(round(float(w["y1"]))))
        boxes.append(
            {
                "text": clean_text,
                "left": left,
                "top": top,
                "right": right,
                "bottom": bottom,
            }
        )
    return boxes


def build_fixture(
    row: dict[str, Any],
    variant: str,
    boxes: list[dict[str, Any]],
    img_width: int,
    img_height: int,
) -> dict[str, Any]:
    fields = json.loads(row["fields"]) if isinstance(row.get("fields"), str) else (row.get("fields") or {})
    expected_items = []
    for line in fields.get("lines") or []:
        expected_items.append(
            {
                "name": str(line.get("name", "")).strip(),
                "qty": int(line.get("qty") or 1),
                "total": float(line.get("total") or 0.0),
            }
        )

    source_id = str(row["id"])
    fixture_id = f"de_{source_id}_{variant}"
    return {
        "id": fixture_id,
        "sourceId": source_id,
        "dataset": DATASET_NAME,
        "variant": variant,
        "degradations": "" if variant == "clean" else str(row.get("degradations") or ""),
        "imageWidth": img_width,
        "imageHeight": img_height,
        "expectedMerchant": fields.get("merchant"),
        "expectedTotal": float(fields["total"]) if fields.get("total") is not None else None,
        "expectedDate": fields.get("date"),
        "expectedItems": expected_items,
        "boxes": boxes,
    }


def main() -> int:
    parser = argparse.ArgumentParser(description="Extrahiert OCR-Bounding-Boxes für deutsche Kassenbons.")
    parser.add_argument("--count", type=int, default=30, help="Anzahl deutscher Belege (jeweils clean + photo = 2*count Fixtures).")
    parser.add_argument("--split", default="eval", choices=["eval", "train"], help="Dataset-Split.")
    parser.add_argument("--mode", default="rapidocr", choices=["rapidocr", "dataset-boxes"], help="Box-Quelle.")
    parser.add_argument("--out-dir", type=Path, default=DEFAULT_OUT_DIR, help="Zielordner für JSON-Fixtures.")
    parser.add_argument("--keep-images", action="store_true", help="Temporäre Bilder in scripts/tmp_receipt_images behalten.")
    args = parser.parse_args()

    # ONNX-Threads begrenzen, damit schwache Laptops flüssig bleiben
    os.environ.setdefault("OMP_NUM_THREADS", "2")
    os.environ.setdefault("OPENBLAS_NUM_THREADS", "2")

    ocr_engine = None
    if args.mode == "rapidocr":
        from rapidocr_onnxruntime import RapidOCR

        ocr_engine = RapidOCR(intra_op_num_threads=2, inter_op_num_threads=1)

    print(f"Lade {args.count} deutsche Belege aus {DATASET_NAME} ({args.split})...", flush=True)
    rows = fetch_german_rows(args.count, split=args.split)
    print(f"Gefunden: {len(rows)} deutsche Belege. Starte Extraktion ({args.mode})...", flush=True)

    args.out_dir.mkdir(parents=True, exist_ok=True)
    # Alte Fixtures bereinigen, damit der Manifest-Stand konsistent bleibt
    for old_file in args.out_dir.glob("*.json"):
        old_file.unlink()

    TMP_IMG_DIR.mkdir(parents=True, exist_ok=True)
    fixture_files: list[str] = []
    started = time.time()

    for idx, row in enumerate(rows, start=1):
        source_id = str(row["id"])
        for variant in ("clean", "photo"):
            img_info = row.get(f"image_{variant}") or {}
            img_url = img_info.get("src")
            img_w = int(img_info.get("width") or 0)
            img_h = int(img_info.get("height") or 0)

            if args.mode == "rapidocr":
                if not img_url:
                    continue
                img_path = TMP_IMG_DIR / f"de_{source_id}_{variant}.jpg"
                download_image(img_url, img_path)
                if img_w == 0 or img_h == 0:
                    with Image.open(img_path) as im:
                        img_w, img_h = im.size
                boxes = extract_boxes_rapidocr(ocr_engine, img_path)
                if not args.keep_images:
                    img_path.unlink(missing_ok=True)
            else:
                words_key = "words" if variant == "clean" else "words_photo"
                boxes = extract_boxes_from_dataset(row.get(words_key) or "[]")

            fixture = build_fixture(row, variant, boxes, img_w, img_h)
            filename = f"{fixture['id']}.json"
            out_path = args.out_dir / filename
            out_path.write_text(
                json.dumps(fixture, ensure_ascii=False, separators=(",", ":")),
                encoding="utf-8",
            )
            fixture_files.append(filename)

        if idx % 5 == 0 or idx == len(rows):
            elapsed = time.time() - started
            print(f"  [{idx}/{len(rows)}] {len(fixture_files)} Fixtures erzeugt ({elapsed:.1f}s)", flush=True)

    manifest = {
        "dataset": DATASET_NAME,
        "split": args.split,
        "mode": args.mode,
        "count": len(fixture_files),
        "files": sorted(fixture_files),
    }
    (args.out_dir / "manifest.json").write_text(
        json.dumps(manifest, ensure_ascii=False, indent=2) + "\n",
        encoding="utf-8",
    )

    if not args.keep_images:
        try:
            TMP_IMG_DIR.rmdir()
        except OSError:
            pass

    print(f"Fertig! {len(fixture_files)} JSON-Fixtures in {args.out_dir}", flush=True)
    return 0


if __name__ == "__main__":
    sys.exit(main())
