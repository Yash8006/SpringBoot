package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.developer.*;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.service.DeveloperService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class DeveloperServiceImpl implements DeveloperService {

    private final DeveloperRepository developerRepository;
    private final SkillLookup skillLookup;

    public DeveloperServiceImpl(DeveloperRepository developerRepository, SkillLookup skillLookup) {
        this.developerRepository = developerRepository;
        this.skillLookup = skillLookup;
    }

    @Override
    public List<DeveloperResponseDTO> getAllDevelopers() {
        return developerRepository.findAll(Sort.by("developerId")).stream()
                .map(DeveloperResponseDTO::from).toList();
    }

    @Override
    public DeveloperResponseDTO getDeveloperById(Long id) {
        return DeveloperResponseDTO.from(requireDeveloper(developerRepository.findById(id), id));
    }

    @Override
    public List<DeveloperResponseDTO> getDevelopersBySkill(String skill, String name, int count) {
        String nameFilter = name == null ? "" : name.strip();
        return developerRepository.findBySkill(skill.strip(), nameFilter, PageRequest.ofSize(count)).stream()
                .map(DeveloperResponseDTO::from).toList();
    }

    @Override
    @Transactional
    public DeveloperResponseDTO createDeveloper(CreateDeveloperRequestDTO request) {
        return saveReplacement(new Developer(), request);
    }

    @Override
    @Transactional
    public DeveloperResponseDTO replaceDeveloper(Long id, UpdateDeveloperRequestDTO request) {
        return saveReplacement(requireDeveloper(developerRepository.findByIdForUpdate(id), id), request);
    }

    @Override
    @Transactional
    public DeveloperResponseDTO updateDeveloper(Long id, PatchDeveloperRequestDTO request) {
        Developer developer = requireDeveloper(developerRepository.findByIdForUpdate(id), id);
        if (request.getEmail() != null || request.getPhoneNumber() != null) {
            String email = request.getEmail() == null ? developer.getEmail() : normalizeEmail(request.getEmail());
            String phoneNumber = request.getPhoneNumber() == null ? developer.getPhoneNumber() : request.getPhoneNumber();
            checkDuplicate(id, email, phoneNumber);
            developer.setEmail(email);
            developer.setPhoneNumber(phoneNumber);
        }
        if (request.getName() != null) {
            developer.setName(request.getName());
        }
        if (request.getBio() != null) {
            developer.setBio(request.getBio());
        }
        if (request.getYearsOfExperience() != null) {
            developer.setYearsOfExperience(request.getYearsOfExperience());
        }
        if (request.getSkillIds() != null) {
            developer.replaceSkills(skillLookup.findSkills(request.getSkillIds()));
        }
        if (request.hasGithubUrl()) {
            developer.setGitHubURL(request.getGithubUrl());
        }
        if (request.hasLinkedInUrl()) {
            developer.setLinkedInURL(request.getLinkedInUrl());
        }
        return DeveloperResponseDTO.from(developerRepository.saveAndFlush(developer));
    }

    private DeveloperResponseDTO saveReplacement(Developer developer, CreateDeveloperRequestDTO request) {
        String email = normalizeEmail(request.getEmail());
        checkDuplicate(developer.getDeveloperId(), email, request.getPhoneNumber());
        developer.setName(request.getName());
        developer.setEmail(email);
        developer.setPhoneNumber(request.getPhoneNumber());
        developer.setBio(request.getBio());
        developer.setYearsOfExperience(request.getYearsOfExperience());
        developer.setGitHubURL(request.getGithubUrl());
        developer.setLinkedInURL(request.getLinkedInUrl());
        developer.replaceSkills(skillLookup.findSkills(request.getSkillIds()));
        return DeveloperResponseDTO.from(developerRepository.saveAndFlush(developer));
    }

    private Developer requireDeveloper(Optional<Developer> developer, Long id) {
        return developer
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Developer " + id + " was not found"));
    }

    private void checkDuplicate(Long id, String email, String phoneNumber) {
        boolean duplicate = id == null
                ? developerRepository.existsByEmailIgnoreCaseOrPhoneNumber(email, phoneNumber)
                : developerRepository.existsDuplicate(id, email, phoneNumber);
        if (duplicate) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A developer already uses this email or phone number");
        }
    }

    private String normalizeEmail(String email) {
        return email.toLowerCase(Locale.ROOT);
    }
}
