package com.petmed.service;

import com.petmed.common.BusinessException;
import com.petmed.entity.PetProfile;
import com.petmed.repository.PetProfileRepository;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PetService {

    private final PetProfileRepository petProfileRepository;

    public PetService(PetProfileRepository petProfileRepository) {
        this.petProfileRepository = petProfileRepository;
    }

    @Transactional
    public Map<String, Object> createPet(Map<String, Object> payload) {
        String name = mustText(payload.get("name"), "name is required");
        String ownerName = mustText(payload.get("owner_name"), "owner_name is required");

        PetProfile pet = new PetProfile();
        pet.setName(name);
        pet.setSpecies(defaultText(payload.get("species"), "unknown"));
        pet.setBreed(optionalText(payload.get("breed")));
        pet.setGender(optionalText(payload.get("gender")));
        pet.setBirthDate(parseDate(payload.get("birth_date"), "birth_date"));
        pet.setOwnerName(ownerName);
        pet.setOwnerPhone(optionalText(payload.get("owner_phone")));
        pet.setNotes(optionalText(payload.get("notes")));

        return toMap(petProfileRepository.save(pet));
    }

    public List<Map<String, Object>> listPets(String keyword) {
        List<PetProfile> rows;
        if (keyword == null || keyword.isBlank()) {
            rows = petProfileRepository.findAllByOrderByIdDesc();
        } else {
            String text = keyword.trim();
            rows = petProfileRepository
                    .findByNameContainingIgnoreCaseOrOwnerNameContainingIgnoreCaseOrBreedContainingIgnoreCaseOrderByIdDesc(
                            text, text, text
                    );
        }
        return rows.stream().map(this::toMap).collect(Collectors.toList());
    }

    public Map<String, Object> getPet(Integer id) {
        PetProfile pet = petProfileRepository.findById(id)
                .orElseThrow(() -> new BusinessException("pet not found", 404));
        return toMap(pet);
    }

    @Transactional
    public Map<String, Object> updatePet(Integer id, Map<String, Object> payload) {
        PetProfile pet = petProfileRepository.findById(id)
                .orElseThrow(() -> new BusinessException("pet not found", 404));

        if (payload.containsKey("name")) {
            pet.setName(mustText(payload.get("name"), "name is required"));
        }
        if (payload.containsKey("species")) {
            pet.setSpecies(defaultText(payload.get("species"), "unknown"));
        }
        if (payload.containsKey("breed")) {
            pet.setBreed(optionalText(payload.get("breed")));
        }
        if (payload.containsKey("gender")) {
            pet.setGender(optionalText(payload.get("gender")));
        }
        if (payload.containsKey("birth_date")) {
            pet.setBirthDate(parseDate(payload.get("birth_date"), "birth_date"));
        }
        if (payload.containsKey("owner_name")) {
            pet.setOwnerName(mustText(payload.get("owner_name"), "owner_name is required"));
        }
        if (payload.containsKey("owner_phone")) {
            pet.setOwnerPhone(optionalText(payload.get("owner_phone")));
        }
        if (payload.containsKey("notes")) {
            pet.setNotes(optionalText(payload.get("notes")));
        }
        return toMap(petProfileRepository.save(pet));
    }

    @Transactional
    public Map<String, Object> deletePet(Integer id) {
        PetProfile pet = petProfileRepository.findById(id)
                .orElseThrow(() -> new BusinessException("pet not found", 404));
        petProfileRepository.delete(pet);
        return Map.of("deleted", id);
    }

    public PetProfile requirePet(Integer id) {
        return petProfileRepository.findById(id)
                .orElseThrow(() -> new BusinessException("pet not found", 404));
    }

    public Map<String, Object> toMap(PetProfile pet) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", pet.getId());
        data.put("name", pet.getName());
        data.put("species", pet.getSpecies());
        data.put("breed", pet.getBreed());
        data.put("gender", pet.getGender());
        data.put("birth_date", pet.getBirthDate() == null ? null : pet.getBirthDate().toString());
        data.put("owner_name", pet.getOwnerName());
        data.put("owner_phone", pet.getOwnerPhone());
        data.put("notes", pet.getNotes());
        data.put("created_at", pet.getCreatedAt() == null ? null : pet.getCreatedAt().toString());
        data.put("updated_at", pet.getUpdatedAt() == null ? null : pet.getUpdatedAt().toString());
        return data;
    }

    private String mustText(Object value, String message) {
        String text = optionalText(value);
        if (text == null || text.isBlank()) {
            throw new BusinessException(message);
        }
        return text;
    }

    private String defaultText(Object value, String defaultValue) {
        String text = optionalText(value);
        return (text == null || text.isBlank()) ? defaultValue : text;
    }

    private String optionalText(Object value) {
        if (value == null) {
            return null;
        }
        String text = String.valueOf(value).trim();
        return text.isEmpty() ? null : text;
    }

    private LocalDate parseDate(Object value, String fieldName) {
        String text = optionalText(value);
        if (text == null) {
            return null;
        }
        try {
            return LocalDate.parse(text);
        } catch (Exception ex) {
            throw new BusinessException(fieldName + " must use YYYY-MM-DD format");
        }
    }
}
