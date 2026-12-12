package com.devconnect.DevConnect.repository;

import com.devconnect.DevConnect.model.Project;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ProjectRepository extends JpaRepository<Project, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Project p where p.projectId = :id")
    Optional<Project> findByIdForUpdate(Long id);

    boolean existsByOwner_DeveloperIdAndProjectTitle(Long ownerId, String projectTitle);

    boolean existsByOwner_DeveloperIdAndProjectTitleAndProjectIdNot(Long ownerId, String projectTitle, Long projectId);

    @Query("""
            select distinct p from Project p join p.techStack skill
            where lower(skill.name) = lower(:skillName)
            order by p.projectId
            """)
    List<Project> findBySkill(String skillName);

    @Query("""
            select p from Project p
            where p.owner.developerId = :developerId or exists (
                select m.id from ProjectMember m
                where m.project = p and m.developer.developerId = :developerId
            )
            order by p.projectId
            """)
    List<Project> findByDeveloperId(Long developerId);
}
