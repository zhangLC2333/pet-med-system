package com.petmed.controller;

import com.petmed.common.ApiResponse;
import com.petmed.service.RecognitionService;
import java.util.List;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/recognitions")
public class RecognitionController {

    private final RecognitionService recognitionService;

    public RecognitionController(RecognitionService recognitionService) {
        this.recognitionService = recognitionService;
    }

    @GetMapping("/models")
    public ApiResponse<List<Map<String, Object>>> listModels() {
        return ApiResponse.success(recognitionService.listModels());
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<Map<String, Object>> createLegacy(
            @RequestPart(value = "file", required = false) MultipartFile file,
            @RequestPart(value = "model_file", required = false) MultipartFile modelFile,
            @RequestParam Map<String, String> params
    ) {
        return ApiResponse.success(recognitionService.createLegacy(params, file, modelFile));
    }

    @PostMapping(value = "/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<Map<String, Object>> detectImage(
            @RequestPart(value = "file", required = false) MultipartFile file,
            @RequestPart(value = "model_file", required = false) MultipartFile modelFile,
            @RequestParam Map<String, String> params
    ) {
        return ApiResponse.success(recognitionService.detectImage(params, file, modelFile));
    }

    @PostMapping(value = "/video", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<Map<String, Object>> detectVideo(
            @RequestPart(value = "file", required = false) MultipartFile file,
            @RequestPart(value = "model_file", required = false) MultipartFile modelFile,
            @RequestParam Map<String, String> params
    ) {
        return ApiResponse.success(recognitionService.detectVideo(params, file, modelFile));
    }

    @PostMapping(value = "/camera", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<Map<String, Object>> detectCamera(
            @RequestPart(value = "file", required = false) MultipartFile file,
            @RequestPart(value = "model_file", required = false) MultipartFile modelFile,
            @RequestParam Map<String, String> params
    ) {
        return ApiResponse.success(recognitionService.detectCamera(params, file, modelFile));
    }

    @GetMapping
    public ApiResponse<List<Map<String, Object>>> listRecognitions(
            @RequestParam(value = "pet_id", required = false) Integer petId
    ) {
        return ApiResponse.success(recognitionService.listRecognitions(petId));
    }

    @GetMapping("/{id}")
    public ApiResponse<Map<String, Object>> getRecognition(@PathVariable("id") Integer id) {
        return ApiResponse.success(recognitionService.getRecognition(id));
    }
}
