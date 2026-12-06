package com.staffforge.project.dto;

import com.staffforge.project.SeniorityLevel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public class ProjectPositionRequestDto {

    @NotBlank(message = "Position title is required")
    @Size(max = 100, message = "Position title must not exceed 100 characters")
    private String title;

    private String description;

    @NotNull(message = "Seniority level is required")
    private SeniorityLevel seniorityLevel;

    private List<Long> skillIds;

    public ProjectPositionRequestDto() {}

    public ProjectPositionRequestDto(String title, String description, SeniorityLevel seniorityLevel) {
        this.title = title;
        this.description = description;
        this.seniorityLevel = seniorityLevel;
    }

    public ProjectPositionRequestDto(String title, String description, SeniorityLevel seniorityLevel, List<Long> skillIds) {
        this.title = title;
        this.description = description;
        this.seniorityLevel = seniorityLevel;
        this.skillIds = skillIds;
    }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public SeniorityLevel getSeniorityLevel() { return seniorityLevel; }
    public void setSeniorityLevel(SeniorityLevel seniorityLevel) { this.seniorityLevel = seniorityLevel; }
    public List<Long> getSkillIds() { return skillIds; }
    public void setSkillIds(List<Long> skillIds) { this.skillIds = skillIds; }
}
