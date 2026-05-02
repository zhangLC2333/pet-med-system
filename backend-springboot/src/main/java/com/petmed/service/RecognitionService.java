package com.petmed.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.petmed.common.BusinessException;
import com.petmed.config.AppProperties;
import com.petmed.entity.MedicalRecord;
import com.petmed.entity.PetProfile;
import com.petmed.entity.RecognitionRecord;
import com.petmed.repository.MedicalRecordRepository;
import com.petmed.repository.RecognitionRecordRepository;
import com.petmed.util.JsonUtils;
import com.petmed.util.PathUtils;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class RecognitionService {

    private static final Set<String> IMAGE_EXTENSIONS = Set.of(".jpg", ".jpeg", ".png", ".bmp", ".webp");
    private static final Set<String> VIDEO_EXTENSIONS = Set.of(".mp4", ".avi", ".mov", ".mkv", ".wmv", ".webm");
    private static final Set<String> MODEL_EXTENSIONS = Set.of(".pt", ".onnx", ".engine", ".torchscript");
    private static final DateTimeFormatter DAY_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final RecognitionRecordRepository recognitionRecordRepository;
    private final MedicalRecordRepository medicalRecordRepository;
    private final PetService petService;
    private final AppProperties appProperties;
    private final YoloBridgeService yoloBridgeService;
    private final ObjectMapper objectMapper;

    public RecognitionService(
            RecognitionRecordRepository recognitionRecordRepository,
            MedicalRecordRepository medicalRecordRepository,
            PetService petService,
            AppProperties appProperties,
            YoloBridgeService yoloBridgeService,
            ObjectMapper objectMapper
    ) {
        this.recognitionRecordRepository = recognitionRecordRepository;
        this.medicalRecordRepository = medicalRecordRepository;
        this.petService = petService;
        this.appProperties = appProperties;
        this.yoloBridgeService = yoloBridgeService;
        this.objectMapper = objectMapper;
    }

    public List<Map<String, Object>> listModels() {
        List<ModelOption> options = new ArrayList<>(collectModelRegistry().values());
        options.sort(Comparator.comparing((ModelOption item) -> item.isDefault ? 0 : 1)
                .thenComparing(item -> item.key));
        return options.stream().map(item -> {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("key", item.key);
            map.put("path", item.path);
            map.put("exists", item.exists);
            map.put("is_default", item.isDefault);
            return map;
        }).collect(Collectors.toList());
    }

    @Transactional
    public Map<String, Object> createLegacy(Map<String, String> params, MultipartFile file, MultipartFile modelFile) {
        Path sourcePath = resolveInputPath("image", file, params.get("image_path"), IMAGE_EXTENSIONS, "image_path");
        String manualBreed = text(params.get("predicted_breed"));

        DetectionContext context;
        if (manualBreed != null) {
            ModelSelection modelSelection = resolveModelSelection(params, modelFile, false);
            Map<String, Object> extra = new LinkedHashMap<>();
            extra.put("source_type", "image");
            extra.put("model_key", modelSelection.modelKey());
            if (modelSelection.modelPath() != null) {
                extra.put("model_path", modelSelection.modelPath());
            }
            extra.put("manual", true);
            context = new DetectionContext(
                    modelSelection.modelKey(),
                    modelSelection.modelPath(),
                    new YoloBridgeService.PredictionResult(
                            manualBreed,
                            optionalDouble(params.get("confidence"), "confidence", 0.0),
                            textOrDefault(params.get("model_name"), modelSelection.modelKey()),
                            optionalNullableDouble(params.get("inference_ms"), "inference_ms"),
                            extra
                    )
            );
        } else {
            context = detectByBridge("image", sourcePath, params, modelFile);
            context = attachPredictMeta(context, "image");
        }
        SaveResult saveResult = saveRecognitionAndSync(params, sourcePath.toString(), context.prediction());
        return responsePayload(saveResult.recognition(), saveResult.medicalRecord());
    }

    @Transactional
    public Map<String, Object> detectImage(Map<String, String> params, MultipartFile file, MultipartFile modelFile) {
        Path sourcePath = resolveInputPath("image", file, params.get("image_path"), IMAGE_EXTENSIONS, "image_path");
        DetectionContext context = attachPredictMeta(detectByBridge("image", sourcePath, params, modelFile), "image");
        SaveResult saveResult = saveRecognitionAndSync(params, sourcePath.toString(), context.prediction());
        return responsePayload(saveResult.recognition(), saveResult.medicalRecord());
    }

    @Transactional
    public Map<String, Object> detectVideo(Map<String, String> params, MultipartFile file, MultipartFile modelFile) {
        Path sourcePath = resolveInputPath("video", file, params.get("video_path"), VIDEO_EXTENSIONS, "video_path");
        double sampleFps = optionalDouble(params.get("sample_fps"), "sample_fps", 2.0);
        int maxFrames = optionalInteger(params.get("max_frames"), "max_frames", 48);

        DetectionContext context = detectByBridge("video", sourcePath, params, modelFile, sampleFps, maxFrames, null, null);
        context = attachPredictMeta(context, "video");
        SaveResult saveResult = saveRecognitionAndSync(params, sourcePath.toString(), context.prediction());
        return responsePayload(saveResult.recognition(), saveResult.medicalRecord());
    }

    @Transactional
    public Map<String, Object> detectCamera(
            Map<String, String> params,
            MultipartFile file,
            MultipartFile modelFile
    ) {
        DetectionContext context;
        String sourceRef;
        if (file != null && !file.isEmpty()) {
            Path sourcePath = resolveInputPath("camera", file, null, IMAGE_EXTENSIONS, "file");
            context = detectByBridge("image", sourcePath, params, modelFile);
            context = attachPredictMeta(context, "camera");
            sourceRef = sourcePath.toString();
        } else {
            int cameraIndex = optionalInteger(params.get("camera_index"), "camera_index", 0);
            double durationSec = optionalDouble(params.get("duration_sec"), "duration_sec", 4.0);
            double sampleFps = optionalDouble(params.get("sample_fps"), "sample_fps", 2.0);
            int maxFrames = optionalInteger(params.get("max_frames"), "max_frames", 20);
            context = detectByBridge("camera", null, params, modelFile, sampleFps, maxFrames, cameraIndex, durationSec);
            context = attachPredictMeta(context, "camera");
            sourceRef = "camera://" + cameraIndex;
        }

        SaveResult saveResult = saveRecognitionAndSync(params, sourceRef, context.prediction());
        return responsePayload(saveResult.recognition(), saveResult.medicalRecord());
    }

    public List<Map<String, Object>> listRecognitions(Integer petId) {
        List<RecognitionRecord> rows;
        if (petId == null) {
            rows = recognitionRecordRepository.findAllByOrderByIdDesc();
        } else {
            rows = recognitionRecordRepository.findByPet_IdOrderByIdDesc(petId);
        }
        return rows.stream().map(this::toRecognitionMap).collect(Collectors.toList());
    }

    public Map<String, Object> getRecognition(Integer id) {
        RecognitionRecord row = recognitionRecordRepository.findById(id)
                .orElseThrow(() -> new BusinessException("recognition not found", 404));
        return toRecognitionMap(row);
    }

    private DetectionContext attachPredictMeta(DetectionContext context, String sourceType) {
        Map<String, Object> extra = new LinkedHashMap<>(context.prediction().extraJson());
        extra.put("source_type", sourceType);
        extra.put("model_key", context.modelKey());
        if (context.modelPath() != null) {
            extra.put("model_path", context.modelPath());
        }
        YoloBridgeService.PredictionResult prediction = new YoloBridgeService.PredictionResult(
                context.prediction().predictedBreed(),
                context.prediction().confidence(),
                context.prediction().modelName(),
                context.prediction().inferenceMs(),
                extra
        );
        return new DetectionContext(context.modelKey(), context.modelPath(), prediction);
    }

    private DetectionContext detectByBridge(String mode, Path sourcePath, Map<String, String> params, MultipartFile modelFile) {
        return detectByBridge(mode, sourcePath, params, modelFile, null, null, null, null);
    }

    private DetectionContext detectByBridge(
            String mode,
            Path sourcePath,
            Map<String, String> params,
            MultipartFile modelFile,
            Double sampleFps,
            Integer maxFrames,
            Integer cameraIndex,
            Double durationSec
    ) {
        ModelSelection modelSelection = resolveModelSelection(params, modelFile, true);
        YoloBridgeService.PredictionResult prediction = yoloBridgeService.predict(
                new YoloBridgeService.PredictCommand(
                        mode,
                        sourcePath == null ? null : sourcePath.toString(),
                        modelSelection.modelPath(),
                        appProperties.getYolo().getDevice(),
                        sampleFps,
                        maxFrames,
                        cameraIndex,
                        durationSec
                )
        );
        return new DetectionContext(modelSelection.modelKey(), modelSelection.modelPath(), prediction);
    }

    private SaveResult saveRecognitionAndSync(
            Map<String, String> params,
            String sourcePath,
            YoloBridgeService.PredictionResult prediction
    ) {
        PetProfile pet = resolvePet(params.get("pet_id"));
        boolean autoUpdateBreed = parseBool(params.get("auto_update_pet_breed"), true);
        boolean forceUpdateBreed = parseBool(params.get("force_update_pet_breed"), false);
        boolean autoCreateMedical = parseBool(params.get("auto_create_medical_record"), true);

        RecognitionRecord record = new RecognitionRecord();
        record.setPet(pet);
        record.setImagePath(sourcePath);
        record.setPredictedBreed(prediction.predictedBreed());
        record.setConfidence(prediction.confidence());
        record.setModelName(textOrDefault(prediction.modelName(), "unknown"));
        record.setInferenceMs(prediction.inferenceMs());
        record.setExtraJson(JsonUtils.toJson(objectMapper, prediction.extraJson()));
        record = recognitionRecordRepository.save(record);

        if (pet != null && autoUpdateBreed && (forceUpdateBreed || pet.getBreed() == null || pet.getBreed().isBlank())) {
            pet.setBreed(prediction.predictedBreed());
        }

        MedicalRecord medicalRecord = null;
        if (pet != null && autoCreateMedical) {
            String summary = "AI识别结果: " + prediction.predictedBreed()
                    + " (置信度 " + String.format("%.4f", prediction.confidence()) + ")";
            medicalRecord = new MedicalRecord();
            medicalRecord.setPet(pet);
            medicalRecord.setRecognition(record);
            medicalRecord.setVisitTime(LocalDateTime.now());
            medicalRecord.setSymptoms(textOrDefault(text(params.get("symptoms")), "待补充"));
            medicalRecord.setDiagnosisSummary(textOrDefault(text(params.get("diagnosis_summary")), summary));
            medicalRecord.setTreatmentNotes(text(params.get("treatment_notes")));
            medicalRecord = medicalRecordRepository.save(medicalRecord);
        }
        return new SaveResult(record, medicalRecord);
    }

    private Map<String, Object> responsePayload(RecognitionRecord record, MedicalRecord medicalRecord) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("recognition", toRecognitionMap(record));
        payload.put("medical_record", medicalRecord == null ? null : toMedicalMap(medicalRecord));
        return payload;
    }

    private Map<String, Object> toRecognitionMap(RecognitionRecord row) {
        Map<String, Object> extra = JsonUtils.toMap(objectMapper, row.getExtraJson());
        Integer medicalId = medicalRecordRepository.findByRecognition_Id(row.getId())
                .map(MedicalRecord::getId)
                .orElse(null);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", row.getId());
        data.put("pet_id", row.getPet() == null ? null : row.getPet().getId());
        data.put("image_path", row.getImagePath());
        data.put("predicted_breed", row.getPredictedBreed());
        data.put("confidence", row.getConfidence());
        data.put("model_name", row.getModelName());
        data.put("model_key", extra.get("model_key"));
        data.put("inference_ms", row.getInferenceMs());
        data.put("extra_json", extra);
        data.put("source_type", extra.getOrDefault("source_type", "image"));
        data.put("medical_record_id", medicalId);
        data.put("created_at", row.getCreatedAt() == null ? null : row.getCreatedAt().toString());
        data.put("updated_at", row.getUpdatedAt() == null ? null : row.getUpdatedAt().toString());
        return data;
    }

    private Map<String, Object> toMedicalMap(MedicalRecord row) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", row.getId());
        data.put("pet_id", row.getPet() == null ? null : row.getPet().getId());
        data.put("recognition_id", row.getRecognition() == null ? null : row.getRecognition().getId());
        data.put("visit_time", row.getVisitTime() == null ? null : row.getVisitTime().toString());
        data.put("symptoms", row.getSymptoms());
        data.put("diagnosis_summary", row.getDiagnosisSummary());
        data.put("treatment_notes", row.getTreatmentNotes());
        data.put("created_at", row.getCreatedAt() == null ? null : row.getCreatedAt().toString());
        data.put("updated_at", row.getUpdatedAt() == null ? null : row.getUpdatedAt().toString());
        return data;
    }

    private PetProfile resolvePet(String petIdText) {
        if (petIdText == null || petIdText.isBlank()) {
            return null;
        }
        Integer petId = parseInteger(petIdText, "pet_id");
        return petService.requirePet(petId);
    }

    private Path resolveInputPath(
            String mode,
            MultipartFile file,
            String pathText,
            Set<String> allowedExtensions,
            String pathKey
    ) {
        if (file != null && !file.isEmpty()) {
            return saveUpload(file, mode, allowedExtensions);
        }
        if (pathText == null || pathText.isBlank()) {
            throw new BusinessException("file or " + pathKey + " is required");
        }
        Path path = PathUtils.resolvePath(pathText);
        if (path == null || !Files.exists(path)) {
            throw new BusinessException(pathKey + " not found: " + pathText, 404);
        }
        return path;
    }

    private Path saveUpload(MultipartFile file, String mode, Set<String> allowedExtensions) {
        String filename = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        String suffix = lowerSuffix(filename);
        if (!allowedExtensions.contains(suffix)) {
            throw new BusinessException("unsupported file suffix: " + (suffix.isBlank() ? "unknown" : suffix));
        }

        Path targetDir = storageDir().resolve("uploads")
                .resolve(mode)
                .resolve(LocalDate.now().format(DAY_FORMAT));
        try {
            Files.createDirectories(targetDir);
            String targetName = System.currentTimeMillis() + "_" + UUID.randomUUID().toString().replace("-", "")
                    .substring(0, 8) + suffix;
            Path targetPath = targetDir.resolve(targetName);
            file.transferTo(targetPath);
            return targetPath.toAbsolutePath().normalize();
        } catch (IOException ex) {
            throw new BusinessException("save upload failed: " + ex.getMessage(), 500);
        }
    }

    private Path saveModelUpload(MultipartFile file) {
        String filename = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        String suffix = lowerSuffix(filename);
        if (!MODEL_EXTENSIONS.contains(suffix)) {
            throw new BusinessException("unsupported model suffix: " + (suffix.isBlank() ? "unknown" : suffix));
        }
        String stem = modelStem(filename);
        Path targetDir = manualModelsDir();
        try {
            Files.createDirectories(targetDir);
            Path target = targetDir.resolve(stem + "_" + System.currentTimeMillis() + suffix);
            file.transferTo(target);
            return target.toAbsolutePath().normalize();
        } catch (IOException ex) {
            throw new BusinessException("save model upload failed: " + ex.getMessage(), 500);
        }
    }

    private ModelSelection resolveModelSelection(Map<String, String> params, MultipartFile modelFile, boolean requireModel) {
        if (modelFile != null && !modelFile.isEmpty()) {
            Path modelPath = saveModelUpload(modelFile);
            return new ModelSelection("manual:" + modelPath.getFileName().toString(), modelPath.toString());
        }
        String modelKey = textOrDefault(params.get("model_key"), "default");
        ModelOption option = collectModelRegistry().get(modelKey);
        if (option == null) {
            throw new BusinessException("model_key not found: " + modelKey);
        }
        if (requireModel && (option.path == null || option.path.isBlank() || !option.exists)) {
            throw new BusinessException("model file not found: " + option.path, 404);
        }
        return new ModelSelection(modelKey, option.path);
    }

    private Map<String, ModelOption> collectModelRegistry() {
        Map<String, ModelOption> registry = new LinkedHashMap<>();
        putModel(registry, "default", appProperties.getYolo().getModelPath(), true);

        for (String entry : splitModelEntries(appProperties.getYolo().getModels())) {
            if (entry.contains("=")) {
                String[] split = entry.split("=", 2);
                putModel(registry, split[0].trim(), split[1].trim(), false);
            } else {
                String pathText = entry.trim();
                String key = modelStem(pathText);
                putModel(registry, key, pathText, false);
            }
        }

        String modelDirText = appProperties.getYolo().getModelDir();
        if (modelDirText != null && !modelDirText.isBlank()) {
            Path modelDir = PathUtils.resolvePath(modelDirText);
            if (modelDir != null && Files.isDirectory(modelDir)) {
                try (var stream = Files.list(modelDir)) {
                    stream.filter(Files::isRegularFile)
                            .filter(path -> MODEL_EXTENSIONS.contains(lowerSuffix(path.getFileName().toString())))
                            .sorted(Comparator.comparing(path -> path.getFileName().toString().toLowerCase()))
                            .forEach(path -> putModel(registry, modelStem(path.getFileName().toString()), path.toString(), false));
                } catch (IOException ignored) {
                    // keep registry best-effort
                }
            }
        }

        Path manualDir = manualModelsDir();
        if (Files.isDirectory(manualDir)) {
            try (var stream = Files.list(manualDir)) {
                stream.filter(Files::isRegularFile)
                        .filter(path -> MODEL_EXTENSIONS.contains(lowerSuffix(path.getFileName().toString())))
                        .sorted(Comparator.comparing(path -> path.getFileName().toString().toLowerCase()))
                        .forEach(path -> putModel(registry, "manual:" + modelStem(path.getFileName().toString()), path.toString(), false));
            } catch (IOException ignored) {
                // keep registry best-effort
            }
        }
        return registry;
    }

    private void putModel(Map<String, ModelOption> registry, String key, String pathText, boolean isDefault) {
        if (key == null || key.isBlank() || registry.containsKey(key)) {
            return;
        }
        Path resolvedPath = PathUtils.resolvePath(pathText);
        String path = resolvedPath == null ? "" : resolvedPath.toString();
        boolean exists = resolvedPath != null && Files.exists(resolvedPath);
        registry.put(key, new ModelOption(key, path, exists, isDefault));
    }

    private List<String> splitModelEntries(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        Set<String> entries = new LinkedHashSet<>();
        String normalized = text.replace("\r", "\n");
        for (String line : normalized.split("\n")) {
            for (String item : line.split(";")) {
                String clean = item.trim();
                if (!clean.isBlank()) {
                    entries.add(clean);
                }
            }
        }
        return new ArrayList<>(entries);
    }

    private Path storageDir() {
        Path path = PathUtils.resolvePath(appProperties.getStorageDir());
        if (path == null) {
            path = PathUtils.projectDir().resolve("storage").normalize();
        }
        try {
            Files.createDirectories(path);
        } catch (IOException ex) {
            throw new BusinessException("failed to create storage dir: " + ex.getMessage(), 500);
        }
        return path;
    }

    private Path manualModelsDir() {
        Path path = storageDir().resolve("models").resolve("manual");
        try {
            Files.createDirectories(path);
        } catch (IOException ex) {
            throw new BusinessException("failed to create model dir: " + ex.getMessage(), 500);
        }
        return path;
    }

    private String modelStem(String filename) {
        String text = filename == null ? "" : filename.trim();
        int slash = Math.max(text.lastIndexOf('/'), text.lastIndexOf('\\'));
        String base = slash >= 0 ? text.substring(slash + 1) : text;
        int dot = base.lastIndexOf('.');
        if (dot <= 0) {
            return base.isBlank() ? "model" : base;
        }
        return base.substring(0, dot);
    }

    private String lowerSuffix(String filename) {
        if (filename == null) {
            return "";
        }
        int dot = filename.lastIndexOf('.');
        if (dot < 0) {
            return "";
        }
        return filename.substring(dot).toLowerCase();
    }

    private boolean parseBool(String value, boolean defaultValue) {
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        String text = value.trim().toLowerCase();
        if (Set.of("1", "true", "yes", "y", "on").contains(text)) {
            return true;
        }
        if (Set.of("0", "false", "no", "n", "off").contains(text)) {
            return false;
        }
        throw new BusinessException("invalid boolean value: " + value);
    }

    private Integer parseInteger(String text, String field) {
        try {
            return Integer.parseInt(text.trim());
        } catch (Exception ex) {
            throw new BusinessException(field + " must be integer");
        }
    }

    private Integer optionalInteger(String text, String field, Integer defaultValue) {
        if (text == null || text.isBlank()) {
            return defaultValue;
        }
        return parseInteger(text, field);
    }

    private double optionalDouble(String text, String field, double defaultValue) {
        if (text == null || text.isBlank()) {
            return defaultValue;
        }
        try {
            return Double.parseDouble(text.trim());
        } catch (Exception ex) {
            throw new BusinessException(field + " must be number");
        }
    }

    private Double optionalNullableDouble(String text, String field) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            return Double.parseDouble(text.trim());
        } catch (Exception ex) {
            throw new BusinessException(field + " must be number");
        }
    }

    private String text(String value) {
        if (value == null) {
            return null;
        }
        String t = value.trim();
        return t.isBlank() ? null : t;
    }

    private String textOrDefault(String value, String defaultValue) {
        String text = text(value);
        return text == null ? defaultValue : text;
    }

    private record ModelOption(String key, String path, boolean exists, boolean isDefault) {
    }

    private record ModelSelection(String modelKey, String modelPath) {
    }

    private record DetectionContext(
            String modelKey,
            String modelPath,
            YoloBridgeService.PredictionResult prediction
    ) {
    }

    private record SaveResult(RecognitionRecord recognition, MedicalRecord medicalRecord) {
    }
}
