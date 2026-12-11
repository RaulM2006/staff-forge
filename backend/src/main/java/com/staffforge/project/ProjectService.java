package com.staffforge.project;

import com.staffforge.project.dto.ProjectPositionRequestDto;
import com.staffforge.project.dto.ProjectPositionResponseDto;
import com.staffforge.project.dto.ProjectRequestDto;
import com.staffforge.project.dto.ProjectResponseDto;
import com.staffforge.project.exception.ProjectNotFoundException;
import com.staffforge.skill.Skill;
import com.staffforge.skill.SkillRepository;
import com.staffforge.skill.exception.SkillNotFoundException;
import com.staffforge.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final ProjectPositionRepository positionRepository;
    private final SkillRepository skillRepository;
    private final UserRepository userRepository;

    public ProjectService(ProjectRepository projectRepository,
                          ProjectPositionRepository positionRepository,
                          SkillRepository skillRepository,
                          UserRepository userRepository) {
        this.projectRepository = projectRepository;
        this.positionRepository = positionRepository;
        this.skillRepository = skillRepository;
        this.userRepository = userRepository;
    }

    public List<ProjectResponseDto> getAllProjects() {
        return projectRepository.findAll().stream()
                .map(ProjectResponseDto::fromEntity)
                .toList();
    }

    @Transactional
    public ProjectResponseDto createProject(ProjectRequestDto request) {
        return createProject(request, null);
    }

    @Transactional
    public ProjectResponseDto createProject(ProjectRequestDto request, String creatorEmail) {
        validateDates(request.getStartDate(), request.getEndDate());

        ProjectStatus status = request.getStatus() != null
                ? request.getStatus()
                : ProjectStatus.PLANNED;

        Project project = new Project(
                request.getName().trim(),
                request.getDescription(),
                request.getStartDate(),
                request.getEndDate(),
                status
        );

        if (creatorEmail != null && !creatorEmail.isBlank() && userRepository != null) {
            userRepository.findByEmail(creatorEmail).ifPresent(project::setProjectManager);
        }

        Project saved = projectRepository.save(project);
        return ProjectResponseDto.fromEntity(saved);
    }

    @Transactional
    public ProjectPositionResponseDto addPosition(Long projectId, ProjectPositionRequestDto request) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ProjectNotFoundException(projectId));

        ProjectPosition position = new ProjectPosition(
                project,
                request.getTitle().trim(),
                request.getDescription(),
                request.getSeniorityLevel()
        );

        if (request.getSkillIds() != null && !request.getSkillIds().isEmpty()) {
            Set<Skill> skills = new LinkedHashSet<>();
            for (Long skillId : new LinkedHashSet<>(request.getSkillIds())) {
                if (skillId == null) {
                    continue;
                }
                Skill skill = skillRepository.findById(skillId)
                        .orElseThrow(() -> new SkillNotFoundException(skillId));
                skills.add(skill);
            }
            position.setRequiredSkills(skills);
        }

        project.addPosition(position);
        ProjectPosition saved = positionRepository.save(position);
        return ProjectPositionResponseDto.fromEntity(saved);
    }

    private void validateDates(java.time.LocalDate startDate, java.time.LocalDate endDate) {
        if (endDate != null && startDate != null && endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("End date must not be before start date");
        }
    }
}
