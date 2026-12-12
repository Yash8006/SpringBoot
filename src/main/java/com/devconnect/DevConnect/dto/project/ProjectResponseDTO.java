package com.devconnect.DevConnect.dto.project;

import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.Skill;

import java.time.LocalDateTime;
import java.util.List;

public record ProjectResponseDTO(
        Long projectId, String projectTitle, String description, Long ownerId,
        List<String> techStack, String githubUrl, LocalDateTime createdAt) {

    public static ProjectResponseDTO from(Project project) {
        List<String> techStack = project.getTechStack().stream().map(Skill::getName).sorted().toList();
        return new ProjectResponseDTO(project.getProjectId(), project.getProjectTitle(), project.getDescription(),
                project.getOwner().getDeveloperId(), techStack, project.getGithubUrl(), project.getCreatedAt());
    }
}
