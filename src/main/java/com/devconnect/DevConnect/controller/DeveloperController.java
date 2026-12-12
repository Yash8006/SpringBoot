package com.devconnect.DevConnect.controller;

import com.devconnect.DevConnect.dto.developer.*;
import com.devconnect.DevConnect.service.DeveloperService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/developers")
public class DeveloperController {

    private final DeveloperService developerService;

    public DeveloperController(DeveloperService developerService) {
        this.developerService = developerService;
    }

    @GetMapping
    public List<DeveloperResponseDTO> getDevelopers() {
        return developerService.getAllDevelopers();
    }

    @GetMapping("/{id}")
    public DeveloperResponseDTO getDeveloperById(@PathVariable Long id) {
        return developerService.getDeveloperById(id);
    }

    @GetMapping("/search")
    public List<DeveloperResponseDTO> getDeveloperBySkill(
            @RequestParam @NotBlank String skill,
            @RequestParam(required = false) String name,
            @RequestParam(defaultValue = "10") @Positive int count) {
        return developerService.getDevelopersBySkill(skill, name, count);
    }

    @PostMapping
    public ResponseEntity<DeveloperResponseDTO> createDeveloper(@Valid @RequestBody CreateDeveloperRequestDTO request) {
        DeveloperResponseDTO developer = developerService.createDeveloper(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .path("/{id}").buildAndExpand(developer.id()).toUri();
        return ResponseEntity.created(location).body(developer);
    }

    @PutMapping("/{id}")
    public DeveloperResponseDTO replaceDeveloper(
            @PathVariable Long id, @Valid @RequestBody UpdateDeveloperRequestDTO request) {
        return developerService.replaceDeveloper(id, request);
    }

    @PatchMapping("/{id}")
    public DeveloperResponseDTO updateDeveloper(
            @PathVariable Long id, @Valid @RequestBody PatchDeveloperRequestDTO request) {
        return developerService.updateDeveloper(id, request);
    }
}
