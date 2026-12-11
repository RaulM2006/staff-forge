package com.staffforge.analytics;

import com.staffforge.BackendApplication;
import com.staffforge.allocation.Allocation;
import com.staffforge.allocation.AllocationRepository;
import com.staffforge.backend.security.jwt.JwtAuthenticationFilter;
import com.staffforge.backend.security.jwt.JwtUtils;
import com.staffforge.employee.EmployeeProfile;
import com.staffforge.employee.EmployeeProfileRepository;
import com.staffforge.employee.ProficiencyLevel;
import com.staffforge.project.*;
import com.staffforge.skill.Skill;
import com.staffforge.skill.SkillRepository;
import com.staffforge.user.Role;
import com.staffforge.user.User;
import com.staffforge.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes = BackendApplication.class)
@AutoConfigureMockMvc
@Transactional
class AnalyticsControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EmployeeProfileRepository employeeProfileRepository;

    @Autowired
    private SkillRepository skillRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private ProjectPositionRepository projectPositionRepository;

    @Autowired
    private AllocationRepository allocationRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtUtils jwtUtils;

    private String adminToken;
    private String pmToken;
    private String employeeToken;
    private String rmToken;

    @BeforeEach
    void setUp() {
        allocationRepository.deleteAll();
        projectPositionRepository.deleteAll();
        projectRepository.deleteAll();
        employeeProfileRepository.deleteAll();
        skillRepository.deleteAll();
        userRepository.deleteAll();

        User admin = userRepository.save(new User("admin@staffforge.dev", passwordEncoder.encode("Secret123!"), "Alex", "Admin", Role.ADMIN));
        User pm = userRepository.save(new User("pm@staffforge.dev", passwordEncoder.encode("Secret123!"), "Maria", "PM", Role.PROJECT_MANAGER));
        User rm = userRepository.save(new User("rm@staffforge.dev", passwordEncoder.encode("Secret123!"), "Andrei", "RM", Role.RESOURCE_MANAGER));

        // 3 engineers with profiles
        User eng1 = userRepository.save(new User("eng1@staffforge.dev", passwordEncoder.encode("Secret123!"), "Ion", "One", Role.EMPLOYEE));
        User eng2 = userRepository.save(new User("eng2@staffforge.dev", passwordEncoder.encode("Secret123!"), "Elena", "Two", Role.EMPLOYEE));
        User eng3 = userRepository.save(new User("eng3@staffforge.dev", passwordEncoder.encode("Secret123!"), "Dan", "Bench", Role.EMPLOYEE));

        Skill java = skillRepository.save(new Skill("Java", "Backend", "Java 21"));
        Skill spring = skillRepository.save(new Skill("Spring Boot", "Backend", "Spring"));
        Skill docker = skillRepository.save(new Skill("Docker", "DevOps", "Containers"));
        Skill postgres = skillRepository.save(new Skill("PostgreSQL", "Database", "SQL"));
        Skill angular = skillRepository.save(new Skill("Angular", "Frontend", "Angular 18"));
        Skill react = skillRepository.save(new Skill("React", "Frontend", "React"));
        Skill k8s = skillRepository.save(new Skill("Kubernetes", "DevOps", "K8s"));

        // eng1: 80% allocated on ACTIVE project (remaining 20%), has 6 skills
        EmployeeProfile prof1 = new EmployeeProfile(eng1, "Senior Dev", "Engineering", SeniorityLevel.SENIOR, 20, null);
        prof1.addSkill(java, ProficiencyLevel.EXPERT, 6);
        prof1.addSkill(spring, ProficiencyLevel.EXPERT, 5);
        prof1.addSkill(docker, ProficiencyLevel.ADVANCED, 4);
        prof1.addSkill(postgres, ProficiencyLevel.ADVANCED, 4);
        prof1.addSkill(angular, ProficiencyLevel.INTERMEDIATE, 3);
        prof1.addSkill(react, ProficiencyLevel.INTERMEDIATE, 2);
        employeeProfileRepository.save(prof1);

        // eng2: 40% allocated on ACTIVE project (remaining 60%), has 3 overlapping skills
        EmployeeProfile prof2 = new EmployeeProfile(eng2, "Mid Dev", "Engineering", SeniorityLevel.MID, 60, null);
        prof2.addSkill(java, ProficiencyLevel.ADVANCED, 3);
        prof2.addSkill(spring, ProficiencyLevel.ADVANCED, 3);
        prof2.addSkill(docker, ProficiencyLevel.INTERMEDIATE, 2);
        employeeProfileRepository.save(prof2);

        // eng3: 0% allocated (bench, remaining 100%), has Kubernetes (should not count as active demand)
        EmployeeProfile prof3 = new EmployeeProfile(eng3, "Junior Dev", "Engineering", SeniorityLevel.JUNIOR, 100, null);
        prof3.addSkill(k8s, ProficiencyLevel.BEGINNER, 1);
        employeeProfileRepository.save(prof3);

        Project activeProject = projectRepository.save(new Project(
                "Active Core", "Main project", LocalDate.now().minusMonths(1), LocalDate.now().plusMonths(3), ProjectStatus.ACTIVE
        ));
        ProjectPosition pos1 = projectPositionRepository.save(new ProjectPosition(activeProject, "Backend Lead", null, SeniorityLevel.SENIOR));
        ProjectPosition pos2 = projectPositionRepository.save(new ProjectPosition(activeProject, "Backend Dev", null, SeniorityLevel.MID));

        allocationRepository.save(new Allocation(pos1, eng1, 80, LocalDate.now().minusDays(10), LocalDate.now().plusDays(60)));
        allocationRepository.save(new Allocation(pos2, eng2, 40, LocalDate.now().minusDays(5), null));

        // Planned project allocation should NOT count toward active utilization or top demanded skills
        Project plannedProject = projectRepository.save(new Project(
                "Future App", "Planned", LocalDate.now().plusMonths(1), LocalDate.now().plusMonths(6), ProjectStatus.PLANNED
        ));
        ProjectPosition plannedPos = projectPositionRepository.save(new ProjectPosition(plannedProject, "K8s Specialist", null, SeniorityLevel.MID));
        allocationRepository.save(new Allocation(plannedPos, eng3, 0, LocalDate.now().minusDays(1), LocalDate.now().plusDays(30)));

        adminToken = jwtUtils.generateToken(admin.getEmail(), admin.getRole().name());
        pmToken = jwtUtils.generateToken(pm.getEmail(), pm.getRole().name());
        employeeToken = jwtUtils.generateToken(eng1.getEmail(), eng1.getRole().name());
        rmToken = jwtUtils.generateToken(rm.getEmail(), rm.getRole().name());
    }

    @Test
    @DisplayName("GET /api/analytics/utilization should return accurate company utilization rate for ADMIN")
    void shouldReturnUtilizationRateForAdmin() throws Exception {
        mockMvc.perform(get("/api/analytics/utilization")
                        .header(JwtAuthenticationFilter.AUTHORIZATION_HEADER, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.utilizationRate", is(40.0)))
                .andExpect(jsonPath("$.totalAllocatedPercentage", is(120)))
                .andExpect(jsonPath("$.totalCapacityPercentage", is(300)))
                .andExpect(jsonPath("$.totalEngineers", is(3)))
                .andExpect(jsonPath("$.allocatedEngineers", is(2)));
    }

    @Test
    @DisplayName("GET /api/analytics/bench should return bench engineer count for PM")
    void shouldReturnBenchCountForPm() throws Exception {
        mockMvc.perform(get("/api/analytics/bench")
                        .header(JwtAuthenticationFilter.AUTHORIZATION_HEADER, "Bearer " + pmToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.benchCount", is(1)))
                .andExpect(jsonPath("$.totalEngineers", is(3)))
                .andExpect(jsonPath("$.benchPercentage", is(33.33)));
    }

    @Test
    @DisplayName("GET /api/analytics/top-skills should return at most top 5 demanded skills on ACTIVE projects")
    void shouldReturnTop5DemandedSkills() throws Exception {
        mockMvc.perform(get("/api/analytics/top-skills")
                        .header(JwtAuthenticationFilter.AUTHORIZATION_HEADER, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(5)))
                .andExpect(jsonPath("$[0].skillName", is("Docker")))
                .andExpect(jsonPath("$[0].demandCount", is(2)))
                .andExpect(jsonPath("$[1].skillName", is("Java")))
                .andExpect(jsonPath("$[1].demandCount", is(2)))
                .andExpect(jsonPath("$[2].skillName", is("Spring Boot")))
                .andExpect(jsonPath("$[2].demandCount", is(2)))
                .andExpect(jsonPath("$[*].skillName", not(hasItem("Kubernetes"))));
    }

    @Test
    @DisplayName("GET /api/analytics/summary should return all analytics metrics combined")
    void shouldReturnCombinedSummary() throws Exception {
        mockMvc.perform(get("/api/analytics/summary")
                        .header(JwtAuthenticationFilter.AUTHORIZATION_HEADER, "Bearer " + pmToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.utilization.utilizationRate", is(40.0)))
                .andExpect(jsonPath("$.bench.benchCount", is(1)))
                .andExpect(jsonPath("$.topDemandedSkills", hasSize(5)));
    }

    @Test
    @DisplayName("Should forbid EMPLOYEE and RESOURCE_MANAGER and reject unauthenticated requests")
    void shouldEnforceAdminAndPmRoleSecurity() throws Exception {
        mockMvc.perform(get("/api/analytics/summary"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/analytics/summary")
                        .header(JwtAuthenticationFilter.AUTHORIZATION_HEADER, "Bearer " + employeeToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/analytics/utilization")
                        .header(JwtAuthenticationFilter.AUTHORIZATION_HEADER, "Bearer " + rmToken))
                .andExpect(status().isForbidden());
    }
}
