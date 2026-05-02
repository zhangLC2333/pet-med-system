package com.petmed.controller;

import com.petmed.common.ApiResponse;
import com.petmed.service.MedicalService;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class MedicalController {

    private final MedicalService medicalService;

    public MedicalController(MedicalService medicalService) {
        this.medicalService = medicalService;
    }

    @PostMapping("/medical-records")
    public ApiResponse<Map<String, Object>> createMedicalRecord(@RequestBody Map<String, Object> payload) {
        return ApiResponse.success(medicalService.createMedicalRecord(payload));
    }

    @GetMapping("/medical-records")
    public ApiResponse<List<Map<String, Object>>> listMedicalRecords(
            @RequestParam(value = "pet_id", required = false) Integer petId
    ) {
        return ApiResponse.success(medicalService.listMedicalRecords(petId));
    }

    @GetMapping("/medical-records/{id}")
    public ApiResponse<Map<String, Object>> getMedicalRecord(@PathVariable("id") Integer id) {
        return ApiResponse.success(medicalService.getMedicalRecord(id));
    }

    @PostMapping("/diagnoses")
    public ApiResponse<Map<String, Object>> createDiagnosis(@RequestBody Map<String, Object> payload) {
        return ApiResponse.success(medicalService.createDiagnosis(payload));
    }

    @GetMapping("/diagnoses")
    public ApiResponse<List<Map<String, Object>>> listDiagnoses(
            @RequestParam(value = "medical_record_id", required = false) Integer medicalRecordId
    ) {
        return ApiResponse.success(medicalService.listDiagnoses(medicalRecordId));
    }
}
