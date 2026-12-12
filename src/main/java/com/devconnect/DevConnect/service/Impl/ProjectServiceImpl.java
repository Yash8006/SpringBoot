package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.project.*;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.service.ProjectService;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class ProjectServiceImpl implements ProjectService {

    private final ProjectRepository projectRepository;
    private final DeveloperRepository developerRepository;
    private final SkillLookup skillLookup;

    public ProjectServiceImpl(ProjectRepository projectRepository, DeveloperRepository developerRepository,
                              SkillLookup skillLookup) {
        this.projectRepository = projectRepository;
        this.developerRepository = developerRepository;
        this.skillLookup = skillLookup;
    }

    @Override
    public List<ProjectResponseDTO> getAllProjects() {
        return projectRepository.findAll(Sort.by("projectId")).stream().map(ProjectResponseDTO::from).toList();
    }

    @Override
    public ProjectResponseDTO getProjectById(Long id) {
        return ProjectResponseDTO.from(requireProject(projectRepository.findById(id), id));
    }

    @Override
    public List<ProjectResponseDTO> getProjectsBySkill(String skill) {
        return projectRepository.findBySkill(skill.strip()).stream().map(ProjectResponseDTO::from).toList();
    }

    @Override
    public List<ProjectResponseDTO> getProjectsByDeveloperId(Long developerId) {
        if (!developerRepository.existsById(developerId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Developer " + developerId + " was not found");
        }
        return projectRepository.findByDeveloperId(developerId).stream().map(ProjectResponseDTO::from).toList();
    }

    @Override
    @Transactional
    public ProjectResponseDTO createProject(CreateProjectRequestDTO request) {
        return saveReplacement(new Project(), request);
    }

    @Override
    @Transactional
    public ProjectResponseDTO replaceProject(Long id, UpdateProjectRequestDTO request) {
        return saveReplacement(requireProject(projectRepository.findByIdForUpdate(id), id), request);
    }

    @Override
    @Transactional
    public ProjectResponseDTO updateProject(Long id, PatchProjectRequestDTO request) {
        Project project = requireProject(projectRepository.findByIdForUpdate(id), id);
        if (request.getProjectTitle() != null || request.getOwnerId() != null) {
            String title = request.getProjectTitle() == null ? project.getProjectTitle() : request.getProjectTitle().strip();
            Developer owner = request.getOwnerId() == null ? project.getOwner() : findOwner(request.getOwnerId());
            checkDuplicate(id, owner.getDeveloperId(), title);
            project.setProjectTitle(title);
            project.setOwner(owner);
        }
        if (request.getDescription() != null) {
            project.setDescription(request.getDescription());
        }
        if (request.getTechStackIds() != null) {
            project.setTechStack(skillLookup.findSkills(request.getTechStackIds()));
        }
        if (request.hasGithubUrl()) {
            project.setGithubUrl(request.getGithubUrl());
        }
        return ProjectResponseDTO.from(projectRepository.saveAndFlush(project));
    }

    private ProjectResponseDTO saveReplacement(Project project, CreateProjectRequestDTO request) {
        Developer owner = findOwner(request.getOwnerId());
        String title = request.getProjectTitle().strip();
        checkDuplicate(project.getProjectId(), owner.getDeveloperId(), title);
        project.setProjectTitle(title);
        project.setDescription(request.getDescription());
        project.setOwner(owner);
        project.setTechStack(skillLookup.findSkills(request.getTechStackIds()));
        project.setGithubUrl(request.getGithubUrl());
        return ProjectResponseDTO.from(projectRepository.saveAndFlush(project));
    }

    private Project requireProject(Optional<Project> project, Long id) {
        return project
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Project " + id + " was not found"));
    }

    private Developer findOwner(Long id) {
        return developerRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Owner " + id + " does not exist"));
    }

    private void checkDuplicate(Long projectId, Long ownerId, String title) {
        boolean duplicate = projectId == null
                ? projectRepository.existsByOwner_DeveloperIdAndProjectTitle(ownerId, title)
                : projectRepository.existsByOwner_DeveloperIdAndProjectTitleAndProjectIdNot(ownerId, title, projectId);
        if (duplicate) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The owner already has a project with this title");
        }
    }
}
