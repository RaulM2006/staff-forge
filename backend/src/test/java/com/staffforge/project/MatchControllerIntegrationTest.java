package com.staffforge.project;

import com.staffforge.BackendApplication;
import com.staffforge.allocation.Allocation;
import com.staffforge.allocation.AllocationRepository;
import com.staffforge.backend.security.jwt.JwtAuthenticationFilter;
import com.staffforge.backend.security.jwt.JwtUtils;
import com.staffforge.employee.EmployeeProfile;
import com.staffforge.employee.EmployeeProfileRepository;
import com.staffforge.employee.ProficiencyLevel;
import com.staffforge.skill.Skill;
import com.staffforge.skill.SkillRepository;
import com.staffforge.user.Role;
import com.staffforge.user.User;
import com.staffforge.user.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes = BackendApplication.class)
@AutoConfigureMockMvc
@Transactional
class MatchControllerIntegrationTest {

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

    @Autowired
    private EntityManager entityManager;

    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

    private String adminToken;
    private String pmToken;
    private String rmToken;
    private String employeeToken;

    private Skill javaSkill;
    private Skill springSkill;
    private Skill dockerSkill;
    private Project activeProject;
    private Project completedProject;
    private ProjectPosition targetPosition;

    @BeforeEach
    void setUp() {
        allocationRepository.deleteAll();
        projectPositionRepository.deleteAll();
        projectRepository.deleteAll();
        employeeProfileRepository.deleteAll();
        skillRepository.deleteAll();
        userRepository.deleteAll();

        User admin = userRepository.save(new User("admin@match.dev", passwordEncoder.encode("Secret123!"), "Alex", "Admin", Role.ADMIN));
        User pm = userRepository.save(new User("pm@match.dev", passwordEncoder.encode("Secret123!"), "Maria", "PM", Role.PROJECT_MANAGER));
        User rm = userRepository.save(new User("rm@match.dev", passwordEncoder.encode("Secret123!"), "Andrei", "RM", Role.RESOURCE_MANAGER));
        User empAuth = userRepository.save(new User("emp-auth@match.dev", passwordEncoder.encode("Secret123!"), "No", "Profile", Role.EMPLOYEE));

        adminToken = jwtUtils.generateToken(admin.getEmail(), admin.getRole().name());
        pmToken = jwtUtils.generateToken(pm.getEmail(), pm.getRole().name());
        rmToken = jwtUtils.generateToken(rm.getEmail(), rm.getRole().name());
        employeeToken = jwtUtils.generateToken(empAuth.getEmail(), empAuth.getRole().name());

        javaSkill = skillRepository.save(new Skill("Java", "Backend", "Java 21"));
        springSkill = skillRepository.save(new Skill("Spring Boot", "Backend", "Spring"));
        dockerSkill = skillRepository.save(new Skill("Docker", "DevOps", "Containers"));

        activeProject = projectRepository.save(new Project(
                "Core Platform", "Active project", LocalDate.now().minusMonths(2), LocalDate.now().plusMonths(4), ProjectStatus.ACTIVE
        ));
        completedProject = projectRepository.save(new Project(
                "Legacy Migration", "Completed project", LocalDate.now().minusMonths(6), LocalDate.now().minusDays(15), ProjectStatus.COMPLETED
        ));

        targetPosition = new ProjectPosition(activeProject, "Senior Backend Engineer", "Java + Spring Boot", SeniorityLevel.SENIOR);
        targetPosition.setRequiredSkills(new LinkedHashSet<>(Set.of(javaSkill, springSkill)));
        targetPosition = projectPositionRepository.save(targetPosition);
    }

    @Test
    @DisplayName("Should rank engineers using 50% skill match, 30% seniority proximity, and 20% window-normalized bench time")
    void shouldRankEngineersWithWeightedAlgorithmAndWindowFunctions() throws Exception {
        ProjectPosition pastPos = projectPositionRepository.save(
                new ProjectPosition(completedProject, "Legacy Dev", null, SeniorityLevel.SENIOR)
        );
        ProjectPosition otherActivePos = projectPositionRepository.save(
                new ProjectPosition(activeProject, "Platform Dev", null, SeniorityLevel.MID)
        );

        // Candidate 1 (Alice): SENIOR (dist 0 -> 100), Java + Spring Boot (2/2 -> 100), bench 40 days (40/40 -> 100) => 100.00
        User alice = userRepository.save(new User("alice@match.dev", "pwd", "Alice", "Perfect", Role.EMPLOYEE));
        EmployeeProfile aliceProfile = new EmployeeProfile(alice, "Senior Backend Dev", "Engineering", SeniorityLevel.SENIOR, 100, null);
        aliceProfile.addSkill(javaSkill, ProficiencyLevel.EXPERT, 6);
        aliceProfile.addSkill(springSkill, ProficiencyLevel.EXPERT, 5);
        employeeProfileRepository.save(aliceProfile);
        allocationRepository.save(new Allocation(pastPos, alice, 100, LocalDate.now().minusDays(90), LocalDate.now().minusDays(40)));

        // Candidate 2 (Bob): MID (dist 1 -> 66.67), Java (1/2 -> 50), bench 20 days (20/40 -> 50) => 25 + 20 + 10 = 55.00
        User bob = userRepository.save(new User("bob@match.dev", "pwd", "Bob", "Partial", Role.EMPLOYEE));
        EmployeeProfile bobProfile = new EmployeeProfile(bob, "Mid Backend Dev", "Engineering", SeniorityLevel.MID, 100, null);
        bobProfile.addSkill(javaSkill, ProficiencyLevel.ADVANCED, 3);
        bobProfile.addSkill(dockerSkill, ProficiencyLevel.INTERMEDIATE, 2);
        employeeProfileRepository.save(bobProfile);
        allocationRepository.save(new Allocation(pastPos, bob, 100, LocalDate.now().minusDays(80), LocalDate.now().minusDays(20)));

        // Candidate 3 (Carol): MID (dist 1 -> 66.67), Java (1/2 -> 50), active allocation (bench 0 -> 0) => 25 + 20 + 0 = 45.00
        User carol = userRepository.save(new User("carol@match.dev", "pwd", "Carol", "Active", Role.EMPLOYEE));
        EmployeeProfile carolProfile = new EmployeeProfile(carol, "Mid Backend Dev", "Engineering", SeniorityLevel.MID, 60, null);
        carolProfile.addSkill(javaSkill, ProficiencyLevel.ADVANCED, 3);
        employeeProfileRepository.save(carolProfile);
        allocationRepository.save(new Allocation(otherActivePos, carol, 40, LocalDate.now().minusDays(10), LocalDate.now().plusDays(30)));

        // Candidate 4 (Dave): JUNIOR (dist 2 -> 33.33), no matching skills (0/2 -> 0), never allocated, created 10 days ago (10/40 -> 25) => 0 + 10 + 5 = 15.00
        User dave = userRepository.save(new User("dave@match.dev", "pwd", "Dave", "Junior", Role.EMPLOYEE));
        EmployeeProfile daveProfile = new EmployeeProfile(dave, "Junior Dev", "Engineering", SeniorityLevel.JUNIOR, 100, null);
        daveProfile.addSkill(dockerSkill, ProficiencyLevel.BEGINNER, 1);
        daveProfile = employeeProfileRepository.save(daveProfile);

        entityManager.flush();
        setProfileCreatedAt(daveProfile.getId(), LocalDateTime.now().minusDays(10));

        mockMvc.perform(get("/api/projects/positions/{id}/matches", targetPosition.getId())
                        .header(JwtAuthenticationFilter.AUTHORIZATION_HEADER, "Bearer " + pmToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)))
                // Rank 1: Alice
                .andExpect(jsonPath("$[0].rank", is(1)))
                .andExpect(jsonPath("$[0].email", is("alice@match.dev")))
                .andExpect(jsonPath("$[0].matchedSkillsCount", is(2)))
                .andExpect(jsonPath("$[0].requiredSkillsCount", is(2)))
                .andExpect(jsonPath("$[0].matchedSkills", contains("Java", "Spring Boot")))
                .andExpect(jsonPath("$[0].benchDays", is(40)))
                .andExpect(jsonPath("$[0].skillMatchScore", is(100.0)))
                .andExpect(jsonPath("$[0].experienceProximityScore", is(100.0)))
                .andExpect(jsonPath("$[0].benchTimeScore", is(100.0)))
                .andExpect(jsonPath("$[0].finalScore", is(100.0)))
                // Rank 2: Bob
                .andExpect(jsonPath("$[1].rank", is(2)))
                .andExpect(jsonPath("$[1].email", is("bob@match.dev")))
                .andExpect(jsonPath("$[1].matchedSkills", contains("Java")))
                .andExpect(jsonPath("$[1].benchDays", is(20)))
                .andExpect(jsonPath("$[1].skillMatchScore", is(50.0)))
                .andExpect(jsonPath("$[1].experienceProximityScore", is(66.67)))
                .andExpect(jsonPath("$[1].benchTimeScore", is(50.0)))
                .andExpect(jsonPath("$[1].finalScore", is(55.0)))
                // Rank 3: Carol
                .andExpect(jsonPath("$[2].rank", is(3)))
                .andExpect(jsonPath("$[2].email", is("carol@match.dev")))
                .andExpect(jsonPath("$[2].benchDays", is(0)))
                .andExpect(jsonPath("$[2].skillMatchScore", is(50.0)))
                .andExpect(jsonPath("$[2].experienceProximityScore", is(66.67)))
                .andExpect(jsonPath("$[2].benchTimeScore", is(0.0)))
                .andExpect(jsonPath("$[2].finalScore", is(45.0)))
                // Rank 4: Dave
                .andExpect(jsonPath("$[3].rank", is(4)))
                .andExpect(jsonPath("$[3].email", is("dave@match.dev")))
                .andExpect(jsonPath("$[3].matchedSkills", empty()))
                .andExpect(jsonPath("$[3].benchDays", is(10)))
                .andExpect(jsonPath("$[3].skillMatchScore", is(0.0)))
                .andExpect(jsonPath("$[3].experienceProximityScore", is(33.33)))
                .andExpect(jsonPath("$[3].benchTimeScore", is(25.0)))
                .andExpect(jsonPath("$[3].finalScore", is(15.0)));
    }

    @Test
    @DisplayName("Should assign tied RANK() values (1, 1, 3) when candidates share identical finalScore")
    void shouldHandleTiedRanksUsingSqlRankWindowFunction() throws Exception {
        User eng1 = userRepository.save(new User("tie1@match.dev", "pwd", "Tie", "One", Role.EMPLOYEE));
        EmployeeProfile p1 = new EmployeeProfile(eng1, "Senior Dev", "Engineering", SeniorityLevel.SENIOR, 100, null);
        p1.addSkill(javaSkill, ProficiencyLevel.EXPERT, 5);
        p1.addSkill(springSkill, ProficiencyLevel.EXPERT, 5);
        p1 = employeeProfileRepository.save(p1);

        User eng2 = userRepository.save(new User("tie2@match.dev", "pwd", "Tie", "Two", Role.EMPLOYEE));
        EmployeeProfile p2 = new EmployeeProfile(eng2, "Senior Dev", "Engineering", SeniorityLevel.SENIOR, 100, null);
        p2.addSkill(javaSkill, ProficiencyLevel.EXPERT, 5);
        p2.addSkill(springSkill, ProficiencyLevel.EXPERT, 5);
        p2 = employeeProfileRepository.save(p2);

        User eng3 = userRepository.save(new User("third@match.dev", "pwd", "Third", "Dev", Role.EMPLOYEE));
        EmployeeProfile p3 = new EmployeeProfile(eng3, "Junior Dev", "Engineering", SeniorityLevel.JUNIOR, 100, null);
        p3 = employeeProfileRepository.save(p3);

        entityManager.flush();
        LocalDateTime tenDaysAgo = LocalDateTime.now().minusDays(10);
        setProfileCreatedAt(p1.getId(), tenDaysAgo);
        setProfileCreatedAt(p2.getId(), tenDaysAgo);
        setProfileCreatedAt(p3.getId(), LocalDateTime.now());

        mockMvc.perform(get("/api/projects/positions/{id}/matches", targetPosition.getId())
                        .header(JwtAuthenticationFilter.AUTHORIZATION_HEADER, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].rank", is(1)))
                .andExpect(jsonPath("$[0].finalScore", is(100.0)))
                .andExpect(jsonPath("$[1].rank", is(1)))
                .andExpect(jsonPath("$[1].finalScore", is(100.0)))
                .andExpect(jsonPath("$[2].rank", is(3)))
                .andExpect(jsonPath("$[2].email", is("third@match.dev")));
    }

    @Test
    @DisplayName("Should default skillMatchScore to 100.0 when position has no required skills")
    void shouldDefaultSkillScoreToHundredWhenPositionHasNoRequiredSkills() throws Exception {
        ProjectPosition openPosition = projectPositionRepository.save(
                new ProjectPosition(activeProject, "Generalist Engineer", null, SeniorityLevel.MID)
        );

        User eng = userRepository.save(new User("gen@match.dev", "pwd", "Gen", "Dev", Role.EMPLOYEE));
        EmployeeProfile profile = employeeProfileRepository.save(
                new EmployeeProfile(eng, "Mid Dev", "Engineering", SeniorityLevel.MID, 100, null)
        );
        entityManager.flush();
        setProfileCreatedAt(profile.getId(), LocalDateTime.now());

        mockMvc.perform(get("/api/projects/positions/{id}/matches", openPosition.getId())
                        .header(JwtAuthenticationFilter.AUTHORIZATION_HEADER, "Bearer " + rmToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].requiredSkillsCount", is(0)))
                .andExpect(jsonPath("$[0].skillMatchScore", is(100.0)))
                .andExpect(jsonPath("$[0].experienceProximityScore", is(100.0)))
                .andExpect(jsonPath("$[0].benchTimeScore", is(0.0)))
                .andExpect(jsonPath("$[0].finalScore", is(80.0)));
    }

    @Test
    @DisplayName("Should exclude disabled users, 0% capacity engineers, and engineers already allocated to the position")
    void shouldFilterIneligibleCandidates() throws Exception {
        // Eligible
        User eligible = userRepository.save(new User("eligible@match.dev", "pwd", "Eli", "Gible", Role.EMPLOYEE));
        employeeProfileRepository.save(new EmployeeProfile(eligible, "Senior Dev", "Engineering", SeniorityLevel.SENIOR, 50, null));

        // Disabled user
        User disabled = new User("disabled@match.dev", "pwd", "Dis", "Abled", Role.EMPLOYEE);
        disabled.setEnabled(false);
        disabled = userRepository.save(disabled);
        employeeProfileRepository.save(new EmployeeProfile(disabled, "Senior Dev", "Engineering", SeniorityLevel.SENIOR, 100, null));

        // 0% capacity
        User zeroCap = userRepository.save(new User("zerocap@match.dev", "pwd", "Zero", "Cap", Role.EMPLOYEE));
        employeeProfileRepository.save(new EmployeeProfile(zeroCap, "Senior Dev", "Engineering", SeniorityLevel.SENIOR, 0, null));

        // Already allocated to targetPosition
        User alreadyAllocated = userRepository.save(new User("allocated@match.dev", "pwd", "Already", "Assigned", Role.EMPLOYEE));
        employeeProfileRepository.save(new EmployeeProfile(alreadyAllocated, "Senior Dev", "Engineering", SeniorityLevel.SENIOR, 50, null));
        allocationRepository.save(new Allocation(targetPosition, alreadyAllocated, 50, LocalDate.now().minusDays(2), null));

        mockMvc.perform(get("/api/projects/positions/{id}/matches", targetPosition.getId())
                        .header(JwtAuthenticationFilter.AUTHORIZATION_HEADER, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].email", is("eligible@match.dev")));
    }

    @Test
    @DisplayName("Should persist skillIds via POST /api/projects/{id}/positions and use them in matching")
    void shouldCreatePositionWithSkillIdsAndMatchAgainstThem() throws Exception {
        User eng = userRepository.save(new User("full@match.dev", "pwd", "Full", "Match", Role.EMPLOYEE));
        EmployeeProfile profile = new EmployeeProfile(eng, "Lead Dev", "Engineering", SeniorityLevel.LEAD, 100, null);
        profile.addSkill(dockerSkill, ProficiencyLevel.EXPERT, 5);
        employeeProfileRepository.save(profile);

        String requestBody = """
                {
                  "title": "DevOps Lead",
                  "description": "Manage containers",
                  "seniorityLevel": "LEAD",
                  "skillIds": [%d]
                }
                """.formatted(dockerSkill.getId());

        MvcResult createResult = mockMvc.perform(post("/api/projects/{id}/positions", activeProject.getId())
                        .header(JwtAuthenticationFilter.AUTHORIZATION_HEADER, "Bearer " + pmToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.requiredSkills", hasSize(1)))
                .andExpect(jsonPath("$.requiredSkills[0].name", is("Docker")))
                .andReturn();

        JsonNode createdJson = objectMapper.readTree(createResult.getResponse().getContentAsString());
        long createdPositionId = createdJson.get("id").asLong();

        mockMvc.perform(get("/api/projects/positions/{id}/matches", createdPositionId)
                        .header(JwtAuthenticationFilter.AUTHORIZATION_HEADER, "Bearer " + rmToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].email", is("full@match.dev")))
                .andExpect(jsonPath("$[0].matchedSkills", contains("Docker")))
                .andExpect(jsonPath("$[0].skillMatchScore", is(100.0)))
                .andExpect(jsonPath("$[0].experienceProximityScore", is(100.0)));
    }

    @Test
    @DisplayName("Should return 404 Not Found when position ID does not exist")
    void shouldReturnNotFoundForMissingPosition() throws Exception {
        mockMvc.perform(get("/api/projects/positions/999999/matches")
                        .header(JwtAuthenticationFilter.AUTHORIZATION_HEADER, "Bearer " + adminToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)));
    }

    @Test
    @DisplayName("Should allow ADMIN, PROJECT_MANAGER, RESOURCE_MANAGER and forbid EMPLOYEE or unauthenticated")
    void shouldEnforceRoleBasedAccessControl() throws Exception {
        mockMvc.perform(get("/api/projects/positions/{id}/matches", targetPosition.getId()))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/projects/positions/{id}/matches", targetPosition.getId())
                        .header(JwtAuthenticationFilter.AUTHORIZATION_HEADER, "Bearer " + employeeToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/projects/positions/{id}/matches", targetPosition.getId())
                        .header(JwtAuthenticationFilter.AUTHORIZATION_HEADER, "Bearer " + adminToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/projects/positions/{id}/matches", targetPosition.getId())
                        .header(JwtAuthenticationFilter.AUTHORIZATION_HEADER, "Bearer " + pmToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/projects/positions/{id}/matches", targetPosition.getId())
                        .header(JwtAuthenticationFilter.AUTHORIZATION_HEADER, "Bearer " + rmToken))
                .andExpect(status().isOk());
    }

    private void setProfileCreatedAt(Long profileId, LocalDateTime createdAt) {
        entityManager.createNativeQuery("UPDATE employee_profiles SET created_at = :createdAt WHERE id = :id")
                .setParameter("createdAt", createdAt)
                .setParameter("id", profileId)
                .executeUpdate();
        entityManager.flush();
    }
}
