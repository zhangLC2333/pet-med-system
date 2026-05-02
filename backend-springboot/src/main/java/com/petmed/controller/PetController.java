package com.petmed.controller;

import com.petmed.common.ApiResponse;
import com.petmed.service.PetService;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/pets")
public class PetController {

    private final PetService petService;

    public PetController(PetService petService) {
        this.petService = petService;
    }

    @PostMapping
    public ApiResponse<Map<String, Object>> createPet(@RequestBody Map<String, Object> payload) {
        return ApiResponse.success(petService.createPet(payload));
    }

    @GetMapping
    public ApiResponse<List<Map<String, Object>>> listPets(@RequestParam(value = "q", required = false) String keyword) {
        return ApiResponse.success(petService.listPets(keyword));
    }

    @GetMapping("/{id}")
    public ApiResponse<Map<String, Object>> getPet(@PathVariable("id") Integer id) {
        return ApiResponse.success(petService.getPet(id));
    }

    @PutMapping("/{id}")
    public ApiResponse<Map<String, Object>> updatePet(
            @PathVariable("id") Integer id,
            @RequestBody Map<String, Object> payload
    ) {
        return ApiResponse.success(petService.updatePet(id, payload));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Map<String, Object>> deletePet(@PathVariable("id") Integer id) {
        return ApiResponse.success(petService.deletePet(id));
    }
}
