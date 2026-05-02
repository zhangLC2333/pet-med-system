package com.petmed.repository;

import com.petmed.entity.MedicalRecord;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MedicalRecordRepository extends JpaRepository<MedicalRecord, Integer> {

    List<MedicalRecord> findByPet_IdOrderByIdDesc(Integer petId);

    List<MedicalRecord> findAllByOrderByIdDesc();

    Optional<MedicalRecord> findByRecognition_Id(Integer recognitionId);
}
