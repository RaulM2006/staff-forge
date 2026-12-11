package com.staffforge.project.dto;

import com.staffforge.project.ProjectPosition;
import com.staffforge.project.SeniorityLevel;
import com.staffforge.skill.Skill;
import com.staffforge.skill.dto.SkillResponseDto;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

public class ProjectPositionResponseDto {

    private Long id;
    private String title;
    private String description;
    private SeniorityLevel seniorityLevel;
    private LocalDateTime createdAt;
    private List<SkillResponseDto> requiredSkills = List.of();

    public ProjectPositionResponseDto() {}

    public ProjectPositionResponseDto(Long id, String title, String description,
                                      SeniorityLevel seniorityLevel, LocalDateTime createdAt) {
        this(id, title, description, seniorityLevel, createdAt, List.of());
    }

    public ProjectPositionResponseDto(Long id, String title, String description,
                                      SeniorityLevel seniorityLevel, LocalDateTime createdAt,
                                      List<SkillResponseDto> requiredSkills) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.seniorityLevel = seniorityLevel;
        this.createdAt = createdAt;
        this.requiredSkills = requiredSkills != null ? requiredSkills : List.of();
    }

    public static ProjectPositionResponseDto fromEntity(ProjectPosition position) {
        if (position == null) return null;
        List<SkillResponseDto> skills = position.getRequiredSkills() == null
                ? List.of()
                : position.getRequiredSkills().stream()
                .sorted(Comparator.comparing(Skill::getName, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))
                .map(SkillResponseDto::fromEntity)
                .toList();
        return new ProjectPositionResponseDto(
                position.getId(), position.getTitle(), position.getDescription(),
                position.getSeniorityLevel(), position.getCreatedAt(), skills
        );
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public SeniorityLevel getSeniorityLevel() { return seniorityLevel; }
    public void setSeniorityLevel(SeniorityLevel seniorityLevel) { this.seniorityLevel = seniorityLevel; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public List<SkillResponseDto> getRequiredSkills() { return requiredSkills; }
    public void setRequiredSkills(List<SkillResponseDto> requiredSkills) {
        this.requiredSkills = requiredSkills != null ? requiredSkills : List.of();
    }
}
