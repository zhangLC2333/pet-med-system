package com.petmed.repository;

import com.petmed.entity.RecognitionRecord;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RecognitionRecordRepository extends JpaRepository<RecognitionRecord, Integer> {

    List<RecognitionRecord> findByPet_IdOrderByIdDesc(Integer petId);

    List<RecognitionRecord> findAllByOrderByIdDesc();
}
