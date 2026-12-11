package com.staffforge.allocation;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.staffforge.BackendApplication;
import com.staffforge.allocation.dto.CreateAllocationRequestDto;
import com.staffforge.backend.security.jwt.JwtAuthenticationFilter;
import com.staffforge.backend.security.jwt.JwtUtils;
import com.staffforge.employee.EmployeeProfile;
import com.staffforge.employee.EmployeeProfileRepository;
import com.staffforge.project.Project;
import com.staffforge.project.ProjectPosition;
import com.staffforge.project.ProjectPositionRepository;
import com.staffforge.project.ProjectRepository;
import com.staffforge.project.SeniorityLevel;
import com.staffforge.user.Role;
import com.staffforge.user.User;
import com.staffforge.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes = BackendApplication.class)
@AutoConfigureMockMvc
@Transactional
class AllocationControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtUtils jwtUtils;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EmployeeProfileRepository employeeProfileRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private ProjectPositionRepository projectPositionRepository;

    @Autowired
    private AllocationRepository allocationRepository;

    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

    private User pmUser;
    private User employeeUser;
    private EmployeeProfile employeeProfile;
    private ProjectPosition savedPosition;

    @BeforeEach
    void setUp() {
        allocationRepository.deleteAll();
        projectPositionRepository.deleteAll();
        projectRepository.deleteAll();
        employeeProfileRepository.deleteAll();
        userRepository.deleteAll();

        pmUser = userRepository.save(new User(
                "pm@staffforge.com", "$2a$10$abcdefghijklmnopqrstuvwxyz123456", "Maria", "Popescu", Role.PROJECT_MANAGER
        ));

        employeeUser = userRepository.save(new User(
                "emp@staffforge.com", "$2a$10$abcdefghijklmnopqrstuvwxyz123456", "Radu", "Ionescu", Role.EMPLOYEE
        ));

        employeeProfile = employeeProfileRepository.save(new EmployeeProfile(
                employeeUser, "Backend Developer", "Engineering", SeniorityLevel.MID, 80, "Bio"
        ));

        Project project = new Project();
        project.setName("StaffForge Platform");
        project.setStartDate(LocalDate.now());
        project.setProjectManager(pmUser);
        project = projectRepository.save(project);

        savedPosition = projectPositionRepository.save(
                new ProjectPosition(project, "Backend Developer", "Spring Boot", SeniorityLevel.MID)
        );
    }

    @Test
    @DisplayName("Should return 201 Created and update employee capacity when PM creates allocation")
    void shouldCreateAllocationAsProjectManager() throws Exception {
        String pmToken = jwtUtils.generateToken(pmUser.getEmail(), pmUser.getRole().name());
        CreateAllocationRequestDto request = new CreateAllocationRequestDto(
                employeeUser.getId(), savedPosition.getId(), 50, null, null
        );

        mockMvc.perform(post("/api/allocations")
                        .header(JwtAuthenticationFilter.AUTHORIZATION_HEADER, "Bearer " + pmToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.employeeId", is(employeeUser.getId().intValue())))
                .andExpect(jsonPath("$.positionId", is(savedPosition.getId().intValue())))
                .andExpect(jsonPath("$.allocationPercentage", is(50)))
                .andExpect(jsonPath("$.remainingCapacityPercentage", is(30)))
                .andExpect(jsonPath("$.startDate", is(LocalDate.now().toString())));

        EmployeeProfile updatedProfile = employeeProfileRepository.findByUserId(employeeUser.getId()).orElseThrow();
        assertEquals(30, updatedProfile.getCapacityPercentage());
    }

    @Test
    @DisplayName("Should return 401 Unauthorized when no JWT token is provided")
    void shouldRejectUnauthenticatedRequest() throws Exception {
        CreateAllocationRequestDto request = new CreateAllocationRequestDto(
                employeeUser.getId(), savedPosition.getId(), 50, null, null
        );

        mockMvc.perform(post("/api/allocations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Should return 403 Forbidden when EMPLOYEE tries to create allocation")
    void shouldRejectEmployeeRole() throws Exception {
        String empToken = jwtUtils.generateToken(employeeUser.getEmail(), employeeUser.getRole().name());
        CreateAllocationRequestDto request = new CreateAllocationRequestDto(
                employeeUser.getId(), savedPosition.getId(), 50, null, null
        );

        mockMvc.perform(post("/api/allocations")
                        .header(JwtAuthenticationFilter.AUTHORIZATION_HEADER, "Bearer " + empToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Should return 409 Conflict when allocating same employee to same position twice")
    void shouldRejectDuplicateAllocation() throws Exception {
        allocationRepository.save(new Allocation(savedPosition, employeeUser, 30, LocalDate.now(), null));

        String pmToken = jwtUtils.generateToken(pmUser.getEmail(), pmUser.getRole().name());
        CreateAllocationRequestDto request = new CreateAllocationRequestDto(
                employeeUser.getId(), savedPosition.getId(), 20, null, null
        );

        mockMvc.perform(post("/api/allocations")
                        .header(JwtAuthenticationFilter.AUTHORIZATION_HEADER, "Bearer " + pmToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status", is(409)));
    }

    @Test
    @DisplayName("Should return 409 Conflict when requested percentage exceeds available capacity")
    void shouldRejectOverAllocation() throws Exception {
        String pmToken = jwtUtils.generateToken(pmUser.getEmail(), pmUser.getRole().name());
        CreateAllocationRequestDto request = new CreateAllocationRequestDto(
                employeeUser.getId(), savedPosition.getId(), 90, null, null
        );

        mockMvc.perform(post("/api/allocations")
                        .header(JwtAuthenticationFilter.AUTHORIZATION_HEADER, "Bearer " + pmToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status", is(409)));
    }

    @Test
    @DisplayName("Should return 400 Bad Request when payload validation fails")
    void shouldRejectInvalidPercentage() throws Exception {
        String pmToken = jwtUtils.generateToken(pmUser.getEmail(), pmUser.getRole().name());
        CreateAllocationRequestDto request = new CreateAllocationRequestDto(
                employeeUser.getId(), savedPosition.getId(), 150, null, null
        );

        mockMvc.perform(post("/api/allocations")
                        .header(JwtAuthenticationFilter.AUTHORIZATION_HEADER, "Bearer " + pmToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.fieldErrors.allocationPercentage", notNullValue()));
    }

    @Test
    @DisplayName("GET /api/allocations/me should return authenticated employee's allocations with PM name and percentage")
    void shouldReturnMyAllocationsForAuthenticatedEmployee() throws Exception {
        User otherEmployee = userRepository.save(new User(
                "other@staffforge.com", "$2a$10$abcdefghijklmnopqrstuvwxyz123456", "Elena", "Dumitrescu", Role.EMPLOYEE
        ));

        allocationRepository.save(new Allocation(savedPosition, employeeUser, 60, LocalDate.of(2026, 1, 10), null));
        allocationRepository.save(new Allocation(savedPosition, otherEmployee, 40, LocalDate.of(2026, 1, 15), null));

        String empToken = jwtUtils.generateToken(employeeUser.getEmail(), employeeUser.getRole().name());

        mockMvc.perform(get("/api/allocations/me")
                        .header(JwtAuthenticationFilter.AUTHORIZATION_HEADER, "Bearer " + empToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].projectName", is("StaffForge Platform")))
                .andExpect(jsonPath("$[0].projectManagerName", is("Maria Popescu")))
                .andExpect(jsonPath("$[0].projectManagerEmail", is("pm@staffforge.com")))
                .andExpect(jsonPath("$[0].positionTitle", is("Backend Developer")))
                .andExpect(jsonPath("$[0].seniorityLevel", is("MID")))
                .andExpect(jsonPath("$[0].allocationPercentage", is(60)))
                .andExpect(jsonPath("$[0].startDate", is("2026-01-10")));
    }

    @Test
    @DisplayName("GET /api/allocations/me should return empty list when employee has no allocations")
    void shouldReturnEmptyListWhenEmployeeHasNoAllocations() throws Exception {
        String empToken = jwtUtils.generateToken(employeeUser.getEmail(), employeeUser.getRole().name());

        mockMvc.perform(get("/api/allocations/me")
                        .header(JwtAuthenticationFilter.AUTHORIZATION_HEADER, "Bearer " + empToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    @DisplayName("GET /api/allocations/me should return 401 Unauthorized when unauthenticated")
    void shouldRejectUnauthenticatedGetMyAllocations() throws Exception {
        mockMvc.perform(get("/api/allocations/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("GET /api/allocations should return all allocations for PM")
    void shouldReturnAllAllocationsForPm() throws Exception {
        allocationRepository.save(new Allocation(savedPosition, employeeUser, 40, LocalDate.now(), null));
        String pmToken = jwtUtils.generateToken(pmUser.getEmail(), pmUser.getRole().name());

        mockMvc.perform(get("/api/allocations")
                        .header(JwtAuthenticationFilter.AUTHORIZATION_HEADER, "Bearer " + pmToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].employeeName", is("Radu Ionescu")))
                .andExpect(jsonPath("$[0].projectName", is("StaffForge Platform")))
                .andExpect(jsonPath("$[0].allocationPercentage", is(40)));
    }

    @Test
    @DisplayName("GET /api/allocations should forbid EMPLOYEE role")
    void shouldRejectEmployeeFromListingAllAllocations() throws Exception {
        String empToken = jwtUtils.generateToken(employeeUser.getEmail(), employeeUser.getRole().name());

        mockMvc.perform(get("/api/allocations")
                        .header(JwtAuthenticationFilter.AUTHORIZATION_HEADER, "Bearer " + empToken))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("DELETE /api/allocations/{id} should remove allocation and restore employee capacity")
    void shouldDeleteAllocationAndRestoreCapacity() throws Exception {
        employeeProfile.setCapacityPercentage(30);
        employeeProfileRepository.save(employeeProfile);
        Allocation allocation = allocationRepository.save(
                new Allocation(savedPosition, employeeUser, 50, LocalDate.now(), null)
        );
        String pmToken = jwtUtils.generateToken(pmUser.getEmail(), pmUser.getRole().name());

        mockMvc.perform(delete("/api/allocations/{id}", allocation.getId())
                        .header(JwtAuthenticationFilter.AUTHORIZATION_HEADER, "Bearer " + pmToken))
                .andExpect(status().isNoContent());

        assertFalse(allocationRepository.existsById(allocation.getId()));
        EmployeeProfile updated = employeeProfileRepository.findByUserId(employeeUser.getId()).orElseThrow();
        assertEquals(80, updated.getCapacityPercentage());
    }

    @Test
    @DisplayName("DELETE /api/allocations/{id} should return 404 when allocation does not exist")
    void shouldReturn404WhenDeletingMissingAllocation() throws Exception {
        String pmToken = jwtUtils.generateToken(pmUser.getEmail(), pmUser.getRole().name());

        mockMvc.perform(delete("/api/allocations/{id}", 99999L)
                        .header(JwtAuthenticationFilter.AUTHORIZATION_HEADER, "Bearer " + pmToken))
                .andExpect(status().isNotFound());
    }
}