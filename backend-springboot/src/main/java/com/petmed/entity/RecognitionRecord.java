package com.petmed.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "recognition_records")
public class RecognitionRecord extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pet_id")
    private PetProfile pet;

    @Column(name = "image_path", nullable = false, length = 512)
    private String imagePath;

    @Column(name = "predicted_breed", nullable = false, length = 80)
    private String predictedBreed;

    @Column(nullable = false)
    private Double confidence = 0.0;

    @Column(name = "model_name", nullable = false, length = 120)
    private String modelName = "unknown";

    @Column(name = "inference_ms")
    private Double inferenceMs;

    @Column(name = "extra_json", columnDefinition = "json")
    private String extraJson;

    @JsonIgnore
    @OneToOne(mappedBy = "recognition", fetch = FetchType.LAZY)
    private MedicalRecord medicalRecord;

    public Integer getId() {
        return id;
    }

    public PetProfile getPet() {
        return pet;
    }

    public void setPet(PetProfile pet) {
        this.pet = pet;
    }

    public String getImagePath() {
        return imagePath;
    }

    public void setImagePath(String imagePath) {
        this.imagePath = imagePath;
    }

    public String getPredictedBreed() {
        return predictedBreed;
    }

    public void setPredictedBreed(String predictedBreed) {
        this.predictedBreed = predictedBreed;
    }

    public Double getConfidence() {
        return confidence;
    }

    public void setConfidence(Double confidence) {
        this.confidence = confidence;
    }

    public String getModelName() {
        return modelName;
    }

    public void setModelName(String modelName) {
        this.modelName = modelName;
    }

    public Double getInferenceMs() {
        return inferenceMs;
    }

    public void setInferenceMs(Double inferenceMs) {
        this.inferenceMs = inferenceMs;
    }

    public String getExtraJson() {
        return extraJson;
    }

    public void setExtraJson(String extraJson) {
        this.extraJson = extraJson;
    }
}
