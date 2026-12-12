package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.SkillRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Component
class SkillLookup {

    private final SkillRepository skillRepository;

    SkillLookup(SkillRepository skillRepository) {
        this.skillRepository = skillRepository;
    }

    List<Skill> findSkills(List<Long> skillIds) {
        if (skillIds == null || skillIds.isEmpty()) {
            return List.of();
        }
        Set<Long> distinctIds = new HashSet<>(skillIds);
        List<Skill> skills = skillRepository.findAllById(distinctIds);
        if (skills.size() != distinctIds.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "One or more skill IDs do not exist");
        }
        return skills;
    }
}
