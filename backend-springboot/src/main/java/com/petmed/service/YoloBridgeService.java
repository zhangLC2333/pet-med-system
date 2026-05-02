package com.petmed.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.petmed.common.BusinessException;
import com.petmed.config.AppProperties;
import com.petmed.util.PathUtils;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.springframework.stereotype.Service;

@Service
public class YoloBridgeService {

    private final AppProperties appProperties;
    private final ObjectMapper objectMapper;

    public YoloBridgeService(AppProperties appProperties, ObjectMapper objectMapper) {
        this.appProperties = appProperties;
        this.objectMapper = objectMapper;
    }

    public PredictionResult predict(PredictCommand command) {
        Path scriptPath = PathUtils.resolvePath(appProperties.getYolo().getScriptPath());
        if (scriptPath == null || !Files.exists(scriptPath)) {
            throw new BusinessException("yolo script not found: " + appProperties.getYolo().getScriptPath(), 500);
        }

        List<String> cmd = new ArrayList<>();
        cmd.add(blankToDefault(appProperties.getYolo().getPythonExecutable(), "python"));
        cmd.add(scriptPath.toString());
        cmd.add("--mode");
        cmd.add(command.mode());

        if (command.inputPath() != null && !command.inputPath().isBlank()) {
            cmd.add("--input");
            cmd.add(command.inputPath());
        }
        if (command.modelPath() != null && !command.modelPath().isBlank()) {
            cmd.add("--model-path");
            cmd.add(command.modelPath());
        }
        if (command.device() != null && !command.device().isBlank()) {
            cmd.add("--device");
            cmd.add(command.device());
        }
        if (command.sampleFps() != null) {
            cmd.add("--sample-fps");
            cmd.add(String.valueOf(command.sampleFps()));
        }
        if (command.maxFrames() != null) {
            cmd.add("--max-frames");
            cmd.add(String.valueOf(command.maxFrames()));
        }
        if (command.cameraIndex() != null) {
            cmd.add("--camera-index");
            cmd.add(String.valueOf(command.cameraIndex()));
        }
        if (command.durationSec() != null) {
            cmd.add("--duration-sec");
            cmd.add(String.valueOf(command.durationSec()));
        }

        ProcessBuilder processBuilder = new ProcessBuilder(cmd);
        processBuilder.directory(PathUtils.baseDir().toFile());
        processBuilder.environment().putIfAbsent("YOLO_VERBOSE", "False");
        processBuilder.environment().putIfAbsent("YOLO_AUTOINSTALL", "False");
        try {
            Process process = processBuilder.start();
            boolean finished = process.waitFor(10, TimeUnit.MINUTES);
            if (!finished) {
                process.destroyForcibly();
                throw new BusinessException("yolo inference timeout", 504);
            }

            String stdout = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
            String stderr = new String(process.getErrorStream().readAllBytes(), StandardCharsets.UTF_8).trim();
            if (process.exitValue() != 0) {
                String message = stderr.isBlank() ? stdout : stderr;
                throw new BusinessException("yolo inference failed: " + message, 500);
            }
            if (stdout.isBlank()) {
                throw new BusinessException("yolo script returned empty output", 500);
            }
            String jsonText = extractJsonPayload(stdout);
            Map<String, Object> payload = objectMapper.readValue(jsonText, new TypeReference<>() {
            });
            return toResult(payload);
        } catch (IOException ex) {
            throw new BusinessException("failed to execute yolo script: " + ex.getMessage(), 500);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new BusinessException("yolo inference interrupted", 500);
        }
    }

    private String extractJsonPayload(String stdout) {
        if (stdout == null || stdout.isBlank()) {
            throw new BusinessException("yolo script returned empty output", 500);
        }

        String[] lines = stdout.split("\\R");
        for (int i = lines.length - 1; i >= 0; i--) {
            String line = lines[i].trim();
            if (line.startsWith("{") && line.endsWith("}")) {
                return line;
            }
        }

        int start = stdout.indexOf('{');
        int end = stdout.lastIndexOf('}');
        if (start >= 0 && end > start) {
            return stdout.substring(start, end + 1).trim();
        }
        throw new BusinessException("invalid yolo output: " + preview(stdout), 500);
    }

    private String preview(String text) {
        if (text == null) {
            return "";
        }
        String compact = text.replace('\n', ' ').replace('\r', ' ').trim();
        return compact.length() <= 240 ? compact : compact.substring(0, 240) + "...";
    }

    private PredictionResult toResult(Map<String, Object> payload) {
        String predictedBreed = text(payload.get("predicted_breed"), "unknown");
        double confidence = toDouble(payload.get("confidence"), 0.0);
        String modelName = text(payload.get("model_name"), "unknown");
        Double inferenceMs = toNullableDouble(payload.get("inference_ms"));
        Map<String, Object> extraJson = map(payload.get("extra_json"));
        return new PredictionResult(predictedBreed, confidence, modelName, inferenceMs, extraJson);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> map(Object value) {
        if (value instanceof Map<?, ?> raw) {
            return (Map<String, Object>) raw;
        }
        return new LinkedHashMap<>();
    }

    private String blankToDefault(String value, String defaultValue) {
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        return value;
    }

    private String text(Object value, String defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        String text = String.valueOf(value).trim();
        return text.isBlank() ? defaultValue : text;
    }

    private double toDouble(Object value, double defaultValue) {
        Double parsed = toNullableDouble(value);
        return parsed == null ? defaultValue : parsed;
    }

    private Double toNullableDouble(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return Double.parseDouble(String.valueOf(value));
        } catch (Exception ex) {
            return null;
        }
    }

    public record PredictCommand(
            String mode,
            String inputPath,
            String modelPath,
            String device,
            Double sampleFps,
            Integer maxFrames,
            Integer cameraIndex,
            Double durationSec
    ) {
    }

    public record PredictionResult(
            String predictedBreed,
            double confidence,
            String modelName,
            Double inferenceMs,
            Map<String, Object> extraJson
    ) {
    }
}
