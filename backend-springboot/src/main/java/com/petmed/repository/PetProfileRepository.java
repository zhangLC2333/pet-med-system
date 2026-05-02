package com.petmed.repository;

import com.petmed.entity.PetProfile;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PetProfileRepository extends JpaRepository<PetProfile, Integer> {

    List<PetProfile> findByNameContainingIgnoreCaseOrOwnerNameContainingIgnoreCaseOrBreedContainingIgnoreCaseOrderByIdDesc(
            String name,
            String ownerName,
            String breed
    );

    List<PetProfile> findAllByOrderByIdDesc();
}
