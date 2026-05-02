#!/usr/bin/env python
from __future__ import annotations

import argparse
import importlib
import os
import shutil
import sys
import types
from pathlib import Path


def parse_args() -> argparse.Namespace:
    parser = argparse.ArgumentParser(
        description="Export YOLO .pt model to ONNX. This script only handles conversion."
    )
    parser.add_argument(
        "--input",
        required=True,
        help="Path to input .pt model, e.g. G:/model/oxford-iiit-pet/runs/yolov8_pet/weights/best.pt",
    )
    parser.add_argument(
        "--output",
        default="",
        help="Optional target ONNX path. If empty, uses Ultralytics default export path.",
    )
    parser.add_argument("--imgsz", type=int, default=640, help="Inference image size.")
    parser.add_argument("--opset", type=int, default=12, help="ONNX opset version.")
    parser.add_argument(
        "--dynamic",
        action="store_true",
        help="Enable dynamic axes for ONNX export.",
    )
    parser.add_argument(
        "--simplify",
        action="store_true",
        help="Enable ONNX graph simplify (requires onnxslim and onnxruntime).",
    )
    return parser.parse_args()


def ensure_package(module_name: str, pip_names: str) -> None:
    try:
        importlib.import_module(module_name)
    except ImportError as exc:
        raise RuntimeError(
            f"缺少依赖 {module_name}，请执行：\"{sys.executable}\" -m pip install {pip_names}"
        ) from exc


def load_yolo_class():
    try:
        from ultralytics import YOLO  # type: ignore

        return YOLO
    except Exception as exc:
        # Ultralytics 8.4.x may import SAM during lazy load and crash on torchvision::nms mismatch.
        if "torchvision::nms" not in str(exc):
            raise

        sam_stub = types.ModuleType("ultralytics.models.sam")
        sam_stub.SAM = type("SAM", (), {})
        sys.modules["ultralytics.models.sam"] = sam_stub

        from ultralytics import YOLO  # type: ignore

        return YOLO


def main() -> int:
    os.environ.setdefault("YOLO_AUTOINSTALL", "False")
    args = parse_args()

    input_path = Path(args.input).expanduser().resolve()
    if not input_path.exists():
        raise FileNotFoundError(f"Input model not found: {input_path}")
    if input_path.suffix.lower() != ".pt":
        raise ValueError(f"Input must be a .pt file: {input_path}")

    ensure_package("onnx", "onnx>=1.12.0,<2.0.0")
    if args.simplify:
        ensure_package("onnxslim", "onnxslim>=0.1.71")
        ensure_package("onnxruntime", "onnxruntime")

    YOLO = load_yolo_class()

    model = YOLO(str(input_path))
    exported_path = model.export(
        format="onnx",
        imgsz=args.imgsz,
        opset=args.opset,
        simplify=args.simplify,
        dynamic=args.dynamic,
    )
    exported_path = Path(exported_path).resolve()

    if args.output:
        target_path = Path(args.output).expanduser().resolve()
        target_path.parent.mkdir(parents=True, exist_ok=True)
        if exported_path != target_path:
            shutil.copy2(exported_path, target_path)
        print(str(target_path))
    else:
        print(str(exported_path))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
