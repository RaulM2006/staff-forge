package com.staffforge.project;

import com.staffforge.BackendApplication;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = BackendApplication.class)
@AutoConfigureMockMvc
@Transactional
class ProjectControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private ProjectPositionRepository positionRepository;

    @BeforeEach
    void setUp() {
        positionRepository.deleteAll();
        projectRepository.deleteAll();
    }

    @Test
    void shouldRequireAuthenticationForGetProjects() throws Exception {
        mockMvc.perform(get("/api/projects"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "PROJECT_MANAGER")
    void shouldAllowProjectManagerToCreateProject() throws Exception {
        String request = """
                {
                  "name": "StaffForge",
                  "description": "Staff management platform",
                  "startDate": "2026-01-01"
                }
                """;

        mockMvc.perform(post("/api/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name", is("StaffForge")))
                .andExpect(jsonPath("$.status", is("PLANNED")));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void shouldAllowAdminToFetchProjects() throws Exception {
        projectRepository.save(new Project("StaffForge", "Description",
                LocalDate.of(2026, 1, 1), null, ProjectStatus.ACTIVE));

        mockMvc.perform(get("/api/projects"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name", is("StaffForge")));
    }

    @Test
    @WithMockUser(roles = "EMPLOYEE")
    void shouldRejectEmployeeFromCreatingProject() throws Exception {
        String request = """
                {
                  "name": "StaffForge",
                  "description": "Description",
                  "startDate": "2026-01-01"
                }
                """;

        mockMvc.perform(post("/api/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "PROJECT_MANAGER")
    void shouldAddPositionToExistingProject() throws Exception {
        Project project = projectRepository.save(new Project("StaffForge", "Description",
                LocalDate.of(2026, 1, 1), null, ProjectStatus.ACTIVE));
        String request = """
                {
                  "title": "Backend Developer",
                  "description": "Build APIs",
                  "seniorityLevel": "SENIOR"
                }
                """;

        mockMvc.perform(post("/api/projects/{id}/positions", project.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title", is("Backend Developer")))
                .andExpect(jsonPath("$.seniorityLevel", is("SENIOR")));
    }

    @Test
    @WithMockUser(roles = "PROJECT_MANAGER")
    void shouldReturnNotFoundForMissingProjectPosition() throws Exception {
        String request = """
                {
                  "title": "Backend Developer",
                  "description": "Build APIs",
                  "seniorityLevel": "SENIOR"
                }
                """;

        mockMvc.perform(post("/api/projects/999/positions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isNotFound());
    }
}
