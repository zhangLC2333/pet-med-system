package com.petmed.service;

import com.petmed.common.BusinessException;
import com.petmed.entity.DiagnosisRecord;
import com.petmed.entity.MedicalRecord;
import com.petmed.entity.PetProfile;
import com.petmed.entity.RecognitionRecord;
import com.petmed.repository.DiagnosisRecordRepository;
import com.petmed.repository.MedicalRecordRepository;
import com.petmed.repository.RecognitionRecordRepository;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MedicalService {

    private final PetService petService;
    private final RecognitionRecordRepository recognitionRecordRepository;
    private final MedicalRecordRepository medicalRecordRepository;
    private final DiagnosisRecordRepository diagnosisRecordRepository;

    public MedicalService(
            PetService petService,
            RecognitionRecordRepository recognitionRecordRepository,
            MedicalRecordRepository medicalRecordRepository,
            DiagnosisRecordRepository diagnosisRecordRepository
    ) {
        this.petService = petService;
        this.recognitionRecordRepository = recognitionRecordRepository;
        this.medicalRecordRepository = medicalRecordRepository;
        this.diagnosisRecordRepository = diagnosisRecordRepository;
    }

    @Transactional
    public Map<String, Object> createMedicalRecord(Map<String, Object> payload) {
        Integer petId = toInteger(payload.get("pet_id"), "pet_id is required");
        PetProfile pet = petService.requirePet(petId);

        RecognitionRecord recognition = null;
        Integer recognitionId = toOptionalInteger(payload.get("recognition_id"), "recognition_id");
        if (recognitionId != null) {
            recognition = recognitionRecordRepository.findById(recognitionId)
                    .orElseThrow(() -> new BusinessException("recognition not found", 404));
            if (recognition.getPet() != null && !petId.equals(recognition.getPet().getId())) {
                throw new BusinessException("recognition.pet_id does not match pet_id", 400);
            }
            if (recognition.getPet() == null) {
                recognition.setPet(pet);
            }
        }

        MedicalRecord row = new MedicalRecord();
        row.setPet(pet);
        row.setRecognition(recognition);
        row.setVisitTime(parseDateTime(payload.get("visit_time"), "visit_time", LocalDateTime.now()));
        row.setSymptoms(optionalText(payload.get("symptoms")));
        row.setDiagnosisSummary(optionalText(payload.get("diagnosis_summary")));
        row.setTreatmentNotes(optionalText(payload.get("treatment_notes")));

        return toMedicalMap(medicalRecordRepository.save(row));
    }

    public List<Map<String, Object>> listMedicalRecords(Integer petId) {
        List<MedicalRecord> rows;
        if (petId == null) {
            rows = medicalRecordRepository.findAllByOrderByIdDesc();
        } else {
            rows = medicalRecordRepository.findByPet_IdOrderByIdDesc(petId);
        }
        return rows.stream().map(this::toMedicalMap).collect(Collectors.toList());
    }

    public Map<String, Object> getMedicalRecord(Integer id) {
        MedicalRecord row = medicalRecordRepository.findById(id)
                .orElseThrow(() -> new BusinessException("medical record not found", 404));
        return toMedicalMap(row);
    }

    @Transactional
    public Map<String, Object> createDiagnosis(Map<String, Object> payload) {
        Integer medicalRecordId = toInteger(payload.get("medical_record_id"), "medical_record_id is required");
        String doctorName = mustText(payload.get("doctor_name"), "doctor_name is required");
        String diagnosisResult = mustText(payload.get("diagnosis_result"), "diagnosis_result is required");

        MedicalRecord medicalRecord = medicalRecordRepository.findById(medicalRecordId)
                .orElseThrow(() -> new BusinessException("medical record not found", 404));

        DiagnosisRecord row = new DiagnosisRecord();
        row.setMedicalRecord(medicalRecord);
        row.setDoctorName(doctorName);
        row.setDiagnosisResult(diagnosisResult);
        row.setAdvice(optionalText(payload.get("advice")));

        return toDiagnosisMap(diagnosisRecordRepository.save(row));
    }

    public List<Map<String, Object>> listDiagnoses(Integer medicalRecordId) {
        List<DiagnosisRecord> rows;
        if (medicalRecordId == null) {
            rows = diagnosisRecordRepository.findAllByOrderByIdDesc();
        } else {
            rows = diagnosisRecordRepository.findByMedicalRecord_IdOrderByIdDesc(medicalRecordId);
        }
        return rows.stream().map(this::toDiagnosisMap).collect(Collectors.toList());
    }

    public Map<String, Object> toMedicalMap(MedicalRecord row) {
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

    public Map<String, Object> toDiagnosisMap(DiagnosisRecord row) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", row.getId());
        data.put("medical_record_id", row.getMedicalRecord() == null ? null : row.getMedicalRecord().getId());
        data.put("doctor_name", row.getDoctorName());
        data.put("diagnosis_result", row.getDiagnosisResult());
        data.put("advice", row.getAdvice());
        data.put("created_at", row.getCreatedAt() == null ? null : row.getCreatedAt().toString());
        data.put("updated_at", row.getUpdatedAt() == null ? null : row.getUpdatedAt().toString());
        return data;
    }

    private Integer toInteger(Object value, String message) {
        Integer parsed = toOptionalInteger(value, message);
        if (parsed == null) {
            throw new BusinessException(message);
        }
        return parsed;
    }

    private Integer toOptionalInteger(Object value, String field) {
        String text = optionalText(value);
        if (text == null) {
            return null;
        }
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException ex) {
            throw new BusinessException(field + " must be integer");
        }
    }

    private String mustText(Object value, String message) {
        String text = optionalText(value);
        if (text == null || text.isBlank()) {
            throw new BusinessException(message);
        }
        return text;
    }

    private String optionalText(Object value) {
        if (value == null) {
            return null;
        }
        String text = String.valueOf(value).trim();
        return text.isEmpty() ? null : text;
    }

    private LocalDateTime parseDateTime(Object value, String fieldName, LocalDateTime defaultValue) {
        String text = optionalText(value);
        if (text == null) {
            return defaultValue;
        }
        try {
            return LocalDateTime.parse(text);
        } catch (Exception ex) {
            throw new BusinessException(fieldName + " must use ISO format");
        }
    }
}
