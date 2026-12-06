package com.staffforge.project;

import com.staffforge.project.dto.ProjectPositionRequestDto;
import com.staffforge.project.dto.ProjectPositionResponseDto;
import com.staffforge.project.dto.ProjectRequestDto;
import com.staffforge.project.dto.ProjectResponseDto;
import com.staffforge.project.exception.ProjectNotFoundException;
import com.staffforge.skill.Skill;
import com.staffforge.skill.SkillRepository;
import com.staffforge.skill.exception.SkillNotFoundException;
import com.staffforge.user.Role;
import com.staffforge.user.User;
import com.staffforge.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProjectServiceTest {

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private ProjectPositionRepository positionRepository;

    @Mock
    private SkillRepository skillRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ProjectService projectService;

    @Test
    void shouldCreateProject() {
        ProjectRequestDto request = new ProjectRequestDto(
                "  StaffForge  ", "Project description",
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), null);

        when(projectRepository.save(any(Project.class))).thenAnswer(invocation -> {
            Project project = invocation.getArgument(0);
            project.setId(1L);
            return project;
        });

        ProjectResponseDto result = projectService.createProject(request);

        assertEquals(1L, result.getId());
        assertEquals("StaffForge", result.getName());
        assertEquals(ProjectStatus.PLANNED, result.getStatus());
        verify(projectRepository).save(any(Project.class));
    }

    @Test
    void shouldAssignProjectManagerWhenCreatorEmailIsProvided() {
        User pm = new User("pm@staffforge.com", "pwd", "Maria", "Popescu", Role.PROJECT_MANAGER);
        pm.setId(2L);

        ProjectRequestDto request = new ProjectRequestDto(
                "StaffForge", "Project description",
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), ProjectStatus.ACTIVE);

        when(userRepository.findByEmail("pm@staffforge.com")).thenReturn(Optional.of(pm));
        when(projectRepository.save(any(Project.class))).thenAnswer(invocation -> {
            Project project = invocation.getArgument(0);
            project.setId(1L);
            return project;
        });

        ProjectResponseDto result = projectService.createProject(request, "pm@staffforge.com");

        assertEquals(2L, result.getProjectManagerId());
        assertEquals("Maria Popescu", result.getProjectManagerName());
    }

    @Test
    void shouldRejectEndDateBeforeStartDate() {
        ProjectRequestDto request = new ProjectRequestDto(
                "StaffForge", "Project description",
                LocalDate.of(2026, 12, 31), LocalDate.of(2026, 1, 1), ProjectStatus.ACTIVE);

        assertThrows(IllegalArgumentException.class, () -> projectService.createProject(request));
        verify(projectRepository, never()).save(any(Project.class));
    }

    @Test
    void shouldReturnAllProjects() {
        Project project = new Project("StaffForge", "Description",
                LocalDate.of(2026, 1, 1), null, ProjectStatus.ACTIVE);
        project.setId(1L);
        when(projectRepository.findAll()).thenReturn(List.of(project));

        List<ProjectResponseDto> result = projectService.getAllProjects();

        assertEquals(1, result.size());
        assertEquals("StaffForge", result.get(0).getName());
    }

    @Test
    void shouldAddPositionToProject() {
        Project project = new Project("StaffForge", "Description",
                LocalDate.of(2026, 1, 1), null, ProjectStatus.ACTIVE);
        project.setId(1L);
        when(projectRepository.findById(1L)).thenReturn(Optional.of(project));
        when(positionRepository.save(any(ProjectPosition.class))).thenAnswer(invocation -> {
            ProjectPosition position = invocation.getArgument(0);
            position.setId(10L);
            return position;
        });

        ProjectPositionResponseDto result = projectService.addPosition(
                1L, new ProjectPositionRequestDto("Backend Developer", "Build APIs", SeniorityLevel.SENIOR));

        assertEquals(10L, result.getId());
        assertEquals("Backend Developer", result.getTitle());
        assertEquals(SeniorityLevel.SENIOR, result.getSeniorityLevel());
    }

    @Test
    void shouldThrowWhenProjectDoesNotExistForPosition() {
        when(projectRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ProjectNotFoundException.class, () -> projectService.addPosition(
                99L, new ProjectPositionRequestDto("Developer", "Build", SeniorityLevel.MID)));
        verify(positionRepository, never()).save(any(ProjectPosition.class));
    }

    @Test
    void shouldAttachRequiredSkillsWhenAddingPosition() {
        Project project = new Project("StaffForge", "Description",
                LocalDate.of(2026, 1, 1), null, ProjectStatus.ACTIVE);
        project.setId(1L);

        Skill java = new Skill("Java", "Backend", "Java 21");
        java.setId(100L);
        Skill spring = new Skill("Spring Boot", "Backend", "Spring");
        spring.setId(101L);

        when(projectRepository.findById(1L)).thenReturn(Optional.of(project));
        when(skillRepository.findById(100L)).thenReturn(Optional.of(java));
        when(skillRepository.findById(101L)).thenReturn(Optional.of(spring));
        when(positionRepository.save(any(ProjectPosition.class))).thenAnswer(invocation -> {
            ProjectPosition position = invocation.getArgument(0);
            position.setId(11L);
            return position;
        });

        ProjectPositionRequestDto request = new ProjectPositionRequestDto(
                "Backend Developer", "Build APIs", SeniorityLevel.SENIOR, List.of(101L, 100L, 101L));
        ProjectPositionResponseDto result = projectService.addPosition(1L, request);

        assertEquals(11L, result.getId());
        assertEquals(2, result.getRequiredSkills().size());
        assertEquals("Java", result.getRequiredSkills().get(0).getName());
        assertEquals("Spring Boot", result.getRequiredSkills().get(1).getName());
    }

    @Test
    void shouldThrowSkillNotFoundWhenPositionReferencesUnknownSkill() {
        Project project = new Project("StaffForge", "Description",
                LocalDate.of(2026, 1, 1), null, ProjectStatus.ACTIVE);
        project.setId(1L);

        when(projectRepository.findById(1L)).thenReturn(Optional.of(project));
        when(skillRepository.findById(999L)).thenReturn(Optional.empty());

        ProjectPositionRequestDto request = new ProjectPositionRequestDto(
                "Backend Developer", "Build APIs", SeniorityLevel.SENIOR, List.of(999L));

        assertThrows(SkillNotFoundException.class, () -> projectService.addPosition(1L, request));
        verify(positionRepository, never()).save(any(ProjectPosition.class));
    }
}
