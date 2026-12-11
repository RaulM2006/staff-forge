package com.staffforge.project;

import com.staffforge.allocation.exception.PositionNotFoundException;
import com.staffforge.project.dto.EngineerMatchResponseDto;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MatchServiceTest {

    @Mock
    private ProjectPositionRepository positionRepository;

    @InjectMocks
    private MatchService matchService;

    @Test
    void shouldThrowPositionNotFoundWhenPositionDoesNotExist() {
        when(positionRepository.existsById(404L)).thenReturn(false);

        assertThrows(PositionNotFoundException.class, () -> matchService.getMatchesForPosition(404L));
        verify(positionRepository, never()).findRankedEngineerMatches(anyLong(), any(LocalDate.class));
    }

    @Test
    void shouldReturnEmptyListWhenNoEligibleCandidatesExist() {
        LocalDate today = LocalDate.of(2026, 12, 6);
        when(positionRepository.existsById(10L)).thenReturn(true);
        when(positionRepository.findRankedEngineerMatches(10L, today)).thenReturn(List.of());

        List<EngineerMatchResponseDto> result = matchService.getMatchesForPosition(10L, today);

        assertTrue(result.isEmpty());
        verify(positionRepository).findRankedEngineerMatches(10L, today);
    }

    @Test
    void shouldMapRankedRowsAndMatchedSkillsProperly() {
        LocalDate today = LocalDate.of(2026, 12, 6);
        when(positionRepository.existsById(10L)).thenReturn(true);

        Object[] row1 = new Object[]{
                1L, 100L, 200L, "Alice", "Popescu", "alice@staffforge.com",
                "Senior Backend Developer", "Engineering", "SENIOR", 100,
                2L, 2L, "Java||Spring Boot", 40,
                new BigDecimal("100.00"), new BigDecimal("100.00"),
                new BigDecimal("100.00"), new BigDecimal("100.00")
        };
        Object[] row2 = new Object[]{
                2L, 101L, 201L, "Bob", "Ionescu", "bob@staffforge.com",
                "Junior Developer", "Engineering", "JUNIOR", 80,
                0L, 2L, null, 0,
                new BigDecimal("0.00"), new BigDecimal("33.33"),
                new BigDecimal("0.00"), new BigDecimal("10.00")
        };

        when(positionRepository.findRankedEngineerMatches(10L, today)).thenReturn(List.of(row1, row2));

        List<EngineerMatchResponseDto> result = matchService.getMatchesForPosition(10L, today);

        assertEquals(2, result.size());

        EngineerMatchResponseDto first = result.get(0);
        assertEquals(1, first.rank());
        assertEquals(100L, first.userId());
        assertEquals(200L, first.profileId());
        assertEquals("Alice", first.firstName());
        assertEquals("Popescu", first.lastName());
        assertEquals("alice@staffforge.com", first.email());
        assertEquals("Senior Backend Developer", first.jobTitle());
        assertEquals("Engineering", first.department());
        assertEquals(SeniorityLevel.SENIOR, first.seniorityLevel());
        assertEquals(100, first.availableCapacityPercentage());
        assertEquals(2, first.matchedSkillsCount());
        assertEquals(2, first.requiredSkillsCount());
        assertEquals(List.of("Java", "Spring Boot"), first.matchedSkills());
        assertEquals(40, first.benchDays());
        assertEquals(100.0, first.skillMatchScore());
        assertEquals(100.0, first.experienceProximityScore());
        assertEquals(100.0, first.benchTimeScore());
        assertEquals(100.0, first.finalScore());

        EngineerMatchResponseDto second = result.get(1);
        assertEquals(2, second.rank());
        assertEquals(List.of(), second.matchedSkills());
        assertEquals(10.0, second.finalScore());
    }

    @Test
    void shouldHandleExactSkillMatch() {
        LocalDate today = LocalDate.of(2026, 12, 6);
        when(positionRepository.existsById(10L)).thenReturn(true);
        when(positionRepository.findRankedEngineerMatches(10L, today))
                .thenReturn(List.<Object[]>of(exactMatchRow("Java||Spring Boot", 100)));

        List<EngineerMatchResponseDto> result = matchService.getMatchesForPosition(10L, today);

        assertEquals(1, result.size());
        assertEquals(100.0, result.get(0).skillMatchScore());
        assertEquals(2, result.get(0).matchedSkillsCount());
        assertEquals(List.of("Java", "Spring Boot"), result.get(0).matchedSkills());
    }

    @Test
    void shouldHandlePartialSkillMatch() {
        LocalDate today = LocalDate.of(2026, 12, 6);
        when(positionRepository.existsById(10L)).thenReturn(true);
        when(positionRepository.findRankedEngineerMatches(10L, today))
                .thenReturn(List.<Object[]>of(exactMatchRow("Java", 50)));

        List<EngineerMatchResponseDto> result = matchService.getMatchesForPosition(10L, today);

        assertEquals(1, result.size());
        assertEquals(50.0, result.get(0).skillMatchScore());
        assertEquals(List.of("Java"), result.get(0).matchedSkills());
    }

    @Test
    void shouldHandleMissingExperienceLevelAndBlankMatchedSkills() {
        LocalDate today = LocalDate.of(2026, 12, 6);
        when(positionRepository.existsById(10L)).thenReturn(true);

        Object[] row = exactMatchRow("  ", 0);
        row[8] = null;
        row[13] = 0;
        row[14] = new BigDecimal("0.00");
        when(positionRepository.findRankedEngineerMatches(10L, today)).thenReturn(List.<Object[]>of(row));

        List<EngineerMatchResponseDto> result = matchService.getMatchesForPosition(10L, today);

        assertEquals(1, result.size());
        assertNull(result.get(0).seniorityLevel());
        assertEquals(List.of(), result.get(0).matchedSkills());
    }

    @Test
    void shouldFilterOutFullyBookedEngineer() {
        LocalDate today = LocalDate.of(2026, 12, 6);
        when(positionRepository.existsById(10L)).thenReturn(true);

        Object[] row = exactMatchRow("Java", 100);
        row[9] = 0;
        when(positionRepository.findRankedEngineerMatches(10L, today)).thenReturn(List.<Object[]>of(row));

        List<EngineerMatchResponseDto> result = matchService.getMatchesForPosition(10L, today);

        assertTrue(result.isEmpty());
    }

    private Object[] exactMatchRow(String matchedSkills, double skillScore) {
        return new Object[]{
                1L, 100L, 200L, "Alice", "Popescu", "alice@staffforge.com",
                "Senior Backend Developer", "Engineering", "SENIOR", 100,
                2L, 2L, matchedSkills, 40,
                new BigDecimal(skillScore == 100 ? "100.00" : skillScore == 50 ? "50.00" : "0.00"),
                new BigDecimal("100.00"), new BigDecimal("100.00"), new BigDecimal("100.00")
        };
    }
}
