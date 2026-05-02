#!/usr/bin/env python
from __future__ import annotations

import argparse
import json
import os
import sys
import time
import types
from pathlib import Path

import numpy as np


def parse_args() -> argparse.Namespace:
    parser = argparse.ArgumentParser(description="YOLO bridge script for Spring Boot backend")
    parser.add_argument("--mode", required=True, choices=["image", "video", "camera"])
    parser.add_argument("--input", default="", help="Input image/video path for image/video mode")
    parser.add_argument("--model-path", required=True, help="YOLO model path (.pt/.onnx/...)")
    parser.add_argument("--device", default="", help="YOLO device, e.g. cpu/cuda:0")
    parser.add_argument("--sample-fps", type=float, default=2.0)
    parser.add_argument("--max-frames", type=int, default=48)
    parser.add_argument("--camera-index", type=int, default=0)
    parser.add_argument("--duration-sec", type=float, default=4.0)
    return parser.parse_args()


def require_cv2():
    try:
        import cv2  # type: ignore

        return cv2
    except ImportError as exc:
        raise RuntimeError(
            f"缺少依赖 cv2，请执行：\"{sys.executable}\" -m pip install opencv-python"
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


def resolve_name(names, class_id: int) -> str:
    if isinstance(names, dict):
        return str(names.get(class_id, class_id))
    if isinstance(names, list) and 0 <= class_id < len(names):
        return str(names[class_id])
    return str(class_id)


def parse_result(results, elapsed_ms: float, model_name: str) -> dict:
    if not results:
        return {
            "predicted_breed": "unknown",
            "confidence": 0.0,
            "model_name": model_name,
            "inference_ms": elapsed_ms,
            "extra_json": {"warning": "No prediction result"},
        }

    result = results[0]
    probs = getattr(result, "probs", None)
    if probs is not None:
        class_id = int(probs.top1)
        confidence = float(probs.top1conf.item())
        return {
            "predicted_breed": resolve_name(result.names, class_id),
            "confidence": confidence,
            "model_name": model_name,
            "inference_ms": elapsed_ms,
            "extra_json": {"task": "classify", "class_id": class_id},
        }

    boxes = getattr(result, "boxes", None)
    if boxes is not None and len(boxes) > 0:
        confidences = boxes.conf.tolist()
        top_idx = max(range(len(confidences)), key=confidences.__getitem__)
        class_id = int(boxes.cls[top_idx].item())
        confidence = float(boxes.conf[top_idx].item())
        return {
            "predicted_breed": resolve_name(result.names, class_id),
            "confidence": confidence,
            "model_name": model_name,
            "inference_ms": elapsed_ms,
            "extra_json": {"task": "detect", "class_id": class_id},
        }

    return {
        "predicted_breed": "unknown",
        "confidence": 0.0,
        "model_name": model_name,
        "inference_ms": elapsed_ms,
        "extra_json": {"warning": "Unsupported result structure"},
    }


def predict_frame(model, frame: np.ndarray, model_name: str, device: str) -> dict:
    start = time.perf_counter()
    kwargs = {"source": frame, "verbose": False}
    if device:
        kwargs["device"] = device
    results = model.predict(**kwargs)
    elapsed_ms = (time.perf_counter() - start) * 1000.0
    return parse_result(results, elapsed_ms, model_name)


def decode_image(path: Path) -> np.ndarray:
    if not path.exists():
        raise FileNotFoundError(f"Image not found: {path}")
    try:
        cv2 = require_cv2()
        data = np.fromfile(str(path), dtype=np.uint8)
        frame = cv2.imdecode(data, cv2.IMREAD_COLOR)
        if frame is None:
            raise ValueError(f"Failed to decode image: {path}")
        return frame
    except RuntimeError:
        # PIL fallback for image mode when cv2 is not installed.
        from PIL import Image

        image = Image.open(path).convert("RGB")
        rgb = np.asarray(image)
        if rgb.ndim != 3 or rgb.shape[2] != 3:
            raise ValueError(f"Unsupported image shape: {rgb.shape}")
        return rgb[:, :, ::-1].copy()  # RGB -> BGR (align with cv2 style input)


def aggregate_predictions(predictions: list[dict], source_type: str, model_name: str) -> dict:
    if not predictions:
        return {
            "predicted_breed": "unknown",
            "confidence": 0.0,
            "model_name": model_name,
            "inference_ms": None,
            "extra_json": {
                "source_type": source_type,
                "warning": "No sampled frames",
            },
        }

    score_map: dict[str, float] = {}
    confidence_map: dict[str, float] = {}
    inference_times: list[float] = []

    for item in predictions:
        breed = str(item.get("predicted_breed", "unknown"))
        confidence = float(item.get("confidence") or 0.0)
        score_map[breed] = score_map.get(breed, 0.0) + confidence
        confidence_map[breed] = max(confidence_map.get(breed, 0.0), confidence)
        if item.get("inference_ms") is not None:
            inference_times.append(float(item["inference_ms"]))

    top_breed, top_score = max(score_map.items(), key=lambda kv: kv[1])
    total_score = sum(score_map.values()) or 1.0
    normalized_confidence = top_score / total_score
    best_confidence = confidence_map.get(top_breed, 0.0)
    final_confidence = max(normalized_confidence, best_confidence)

    candidates = sorted(score_map.items(), key=lambda kv: kv[1], reverse=True)[:3]
    return {
        "predicted_breed": top_breed,
        "confidence": float(final_confidence),
        "model_name": model_name,
        "inference_ms": float(sum(inference_times) / len(inference_times)) if inference_times else None,
        "extra_json": {
            "source_type": source_type,
            "sampled_frames": len(predictions),
            "top_candidates": [
                {"breed": breed, "score": float(score)} for breed, score in candidates
            ],
        },
    }


def predict_image(model, model_name: str, device: str, input_path: Path) -> dict:
    frame = decode_image(input_path)
    prediction = predict_frame(model, frame, model_name, device)
    prediction["extra_json"] = {
        **(prediction.get("extra_json") or {}),
        "source_type": "image",
        "source_path": str(input_path),
    }
    return prediction


def predict_video(
    model,
    model_name: str,
    device: str,
    input_path: Path,
    sample_fps: float,
    max_frames: int,
) -> dict:
    cv2 = require_cv2()

    if not input_path.exists():
        raise FileNotFoundError(f"Video not found: {input_path}")

    sample_fps = max(float(sample_fps), 0.1)
    max_frames = max(int(max_frames), 1)

    capture = cv2.VideoCapture(str(input_path))
    if not capture.isOpened():
        raise ValueError(f"Cannot open video file: {input_path}")

    fps = float(capture.get(cv2.CAP_PROP_FPS) or 0.0)
    interval = max(int(round((fps or 25.0) / sample_fps)), 1)
    frame_index = 0
    total_frames = 0
    sampled: list[dict] = []

    try:
        while len(sampled) < max_frames:
            ok, frame = capture.read()
            if not ok:
                break
            if frame_index % interval == 0:
                pred = predict_frame(model, frame, model_name, device)
                pred["extra_json"] = {
                    **(pred.get("extra_json") or {}),
                    "frame_index": frame_index,
                }
                sampled.append(pred)
            frame_index += 1
            total_frames += 1
    finally:
        capture.release()

    aggregated = aggregate_predictions(sampled, "video", model_name)
    aggregated["extra_json"] = {
        **(aggregated.get("extra_json") or {}),
        "source_path": str(input_path),
        "sample_fps": sample_fps,
        "total_frames": total_frames,
    }
    return aggregated


def predict_camera(
    model,
    model_name: str,
    device: str,
    camera_index: int,
    duration_sec: float,
    sample_fps: float,
    max_frames: int,
) -> dict:
    cv2 = require_cv2()

    sample_fps = max(float(sample_fps), 0.1)
    max_frames = max(int(max_frames), 1)
    duration_sec = max(float(duration_sec), 1.0)

    capture = cv2.VideoCapture(int(camera_index))
    if not capture.isOpened():
        raise RuntimeError(f"Cannot open camera index: {camera_index}")

    fps = float(capture.get(cv2.CAP_PROP_FPS) or 0.0)
    interval = max(int(round((fps or 25.0) / sample_fps)), 1)

    sampled: list[dict] = []
    frame_index = 0
    end_time = time.time() + duration_sec

    try:
        while time.time() <= end_time and len(sampled) < max_frames:
            ok, frame = capture.read()
            if not ok:
                continue
            if frame_index % interval == 0:
                pred = predict_frame(model, frame, model_name, device)
                pred["extra_json"] = {
                    **(pred.get("extra_json") or {}),
                    "frame_index": frame_index,
                }
                sampled.append(pred)
            frame_index += 1
    finally:
        capture.release()

    aggregated = aggregate_predictions(sampled, "camera", model_name)
    aggregated["extra_json"] = {
        **(aggregated.get("extra_json") or {}),
        "camera_index": int(camera_index),
        "duration_sec": duration_sec,
        "sample_fps": sample_fps,
    }
    return aggregated


def run(args: argparse.Namespace) -> dict:
    model_path = Path(args.model_path).expanduser().resolve()
    if not model_path.exists():
        raise FileNotFoundError(f"Model not found: {model_path}")

    YOLO = load_yolo_class()

    model = YOLO(str(model_path))
    model_name = model_path.name

    if args.mode == "image":
        if not args.input:
            raise ValueError("--input is required when mode=image")
        return predict_image(model, model_name, args.device, Path(args.input).expanduser().resolve())

    if args.mode == "video":
        if not args.input:
            raise ValueError("--input is required when mode=video")
        return predict_video(
            model=model,
            model_name=model_name,
            device=args.device,
            input_path=Path(args.input).expanduser().resolve(),
            sample_fps=args.sample_fps,
            max_frames=args.max_frames,
        )

    return predict_camera(
        model=model,
        model_name=model_name,
        device=args.device,
        camera_index=args.camera_index,
        duration_sec=args.duration_sec,
        sample_fps=args.sample_fps,
        max_frames=args.max_frames,
    )


def main() -> int:
    os.environ.setdefault("YOLO_AUTOINSTALL", "False")
    args = parse_args()
    payload = run(args)
    print(json.dumps(payload, ensure_ascii=False))
    return 0


if __name__ == "__main__":
    try:
        raise SystemExit(main())
    except Exception as exc:
        print(str(exc), file=sys.stderr)
        raise SystemExit(1)
