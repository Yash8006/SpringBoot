package com.devconnect.DevConnect.dto.developer;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import jakarta.validation.constraints.*;
import org.hibernate.validator.constraints.URL;

import java.util.List;

public class PatchDeveloperRequestDTO {

    @JsonSetter(value = "name", nulls = Nulls.FAIL)
    @Size(min = 2, max = 100)
    @Pattern(regexp = "(?s).*\\P{javaWhitespace}.*", message = "must not be blank")
    private String name;

    @JsonSetter(value = "email", nulls = Nulls.FAIL)
    @Email
    @Size(max = 255)
    @Pattern(regexp = "(?s).*\\P{javaWhitespace}.*", message = "must not be blank")
    private String email;

    @JsonSetter(value = "phoneNumber", nulls = Nulls.FAIL)
    @Pattern(regexp = "^\\+[1-9]\\d{6,14}$", message = "must be in E.164 format")
    private String phoneNumber;

    @JsonSetter(value = "bio", nulls = Nulls.FAIL)
    @Size(max = 2000)
    @Pattern(regexp = "(?s).*\\P{javaWhitespace}.*", message = "must not be blank")
    private String bio;

    @JsonSetter(value = "yearsOfExperience", nulls = Nulls.FAIL)
    @DecimalMin("0")
    @DecimalMax("60")
    private Double yearsOfExperience;

    @JsonSetter(value = "skillIds", nulls = Nulls.FAIL)
    private List<@NotNull @Positive Long> skillIds;

    @URL
    @Size(max = 255)
    private String githubUrl;
    private boolean githubUrlPresent;

    @URL
    @Size(max = 255)
    private String linkedInUrl;
    private boolean linkedInUrlPresent;

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public String getBio() {
        return bio;
    }

    public Double getYearsOfExperience() {
        return yearsOfExperience;
    }

    public List<Long> getSkillIds() {
        return skillIds;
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

    public String getLinkedInUrl() {
        return linkedInUrl;
    }

    @JsonSetter(nulls = Nulls.SET)
    public void setLinkedInUrl(String linkedInUrl) {
        this.linkedInUrl = linkedInUrl;
        this.linkedInUrlPresent = true;
    }

    public boolean hasLinkedInUrl() {
        return linkedInUrlPresent;
    }
}
