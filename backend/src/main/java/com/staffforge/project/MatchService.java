package com.staffforge.project;

import com.staffforge.allocation.exception.PositionNotFoundException;
import com.staffforge.project.dto.EngineerMatchResponseDto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

@Service
@Transactional(readOnly = true)
public class MatchService {

    private static final Pattern SKILL_DELIMITER = Pattern.compile(Pattern.quote("||"));

    private final ProjectPositionRepository positionRepository;

    public MatchService(ProjectPositionRepository positionRepository) {
        this.positionRepository = positionRepository;
    }

    public List<EngineerMatchResponseDto> getMatchesForPosition(Long positionId) {
        return getMatchesForPosition(positionId, LocalDate.now());
    }

    List<EngineerMatchResponseDto> getMatchesForPosition(Long positionId, LocalDate today) {
        if (!positionRepository.existsById(positionId)) {
            throw new PositionNotFoundException("Project position not found with id: " + positionId);
        }

        List<Object[]> rows = positionRepository.findRankedEngineerMatches(positionId, today);
        return rows.stream()
                .filter(this::hasAvailableCapacity)
                .map(this::mapRow)
                .toList();
    }

    private EngineerMatchResponseDto mapRow(Object[] row) {
        return new EngineerMatchResponseDto(
                ((Number) row[0]).intValue(),
                ((Number) row[1]).longValue(),
                ((Number) row[2]).longValue(),
                (String) row[3],
                (String) row[4],
                (String) row[5],
                (String) row[6],
                (String) row[7],
                parseSeniorityLevel((String) row[8]),
                ((Number) row[9]).intValue(),
                ((Number) row[10]).intValue(),
                ((Number) row[11]).intValue(),
                parseMatchedSkills((String) row[12]),
                ((Number) row[13]).intValue(),
                ((Number) row[14]).doubleValue(),
                ((Number) row[15]).doubleValue(),
                ((Number) row[16]).doubleValue(),
                ((Number) row[17]).doubleValue()
        );
    }

    private List<String> parseMatchedSkills(String rawMatchedNames) {
        if (rawMatchedNames == null || rawMatchedNames.isBlank()) {
            return List.of();
        }
        return Arrays.stream(SKILL_DELIMITER.split(rawMatchedNames))
                .filter(name -> !name.isBlank())
                .toList();
    }

    private boolean hasAvailableCapacity(Object[] row) {
        if (row == null || row.length <= 9 || !(row[9] instanceof Number capacity)) {
            return false;
        }
        return capacity.intValue() > 0;
    }

    private SeniorityLevel parseSeniorityLevel(String rawLevel) {
        if (rawLevel == null || rawLevel.isBlank()) {
            return null;
        }
        try {
            return SeniorityLevel.valueOf(rawLevel.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
