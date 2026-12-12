package com.devconnect.DevConnect.dto.project;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import jakarta.validation.constraints.*;
import org.hibernate.validator.constraints.URL;

import java.util.List;

public class PatchProjectRequestDTO {

    @JsonSetter(value = "projectTitle", nulls = Nulls.FAIL)
    @Size(max = 255)
    @Pattern(regexp = "(?s).*\\P{javaWhitespace}.*", message = "must not be blank")
    private String projectTitle;

    @JsonSetter(value = "description", nulls = Nulls.FAIL)
    @Size(max = 2000)
    @Pattern(regexp = "(?s).*\\P{javaWhitespace}.*", message = "must not be blank")
    private String description;

    @JsonSetter(value = "ownerId", nulls = Nulls.FAIL)
    @Positive
    private Long ownerId;

    @JsonSetter(value = "techStackIds", nulls = Nulls.FAIL)
    private List<@NotNull @Positive Long> techStackIds;

    @URL
    @Size(max = 255)
    private String githubUrl;
    private boolean githubUrlPresent;

    public String getProjectTitle() {
        return projectTitle;
    }

    public String getDescription() {
        return description;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public List<Long> getTechStackIds() {
        return techStackIds;
    }

    public String getGithubUrl() {
        return githubUrl;
    }

    @JsonSetter(nulls = Nulls.SET)
    public void setGithubUrl(String githubUrl) {
        this.githubUrl = githubUrl;
        this.githubUrlPresent = true;
    }

    public boolean hasGithubUrl() {
        return githubUrlPresent;
    }
}
