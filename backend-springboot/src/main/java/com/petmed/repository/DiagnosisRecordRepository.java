package com.petmed.repository;

import com.petmed.entity.DiagnosisRecord;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DiagnosisRecordRepository extends JpaRepository<DiagnosisRecord, Integer> {

    List<DiagnosisRecord> findByMedicalRecord_IdOrderByIdDesc(Integer medicalRecordId);

    List<DiagnosisRecord> findAllByOrderByIdDesc();
}
