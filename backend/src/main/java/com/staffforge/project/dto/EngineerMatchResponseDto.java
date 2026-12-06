package com.staffforge.project.dto;

import com.staffforge.project.SeniorityLevel;

import java.util.List;

public record EngineerMatchResponseDto(
        int rank,
        Long userId,
        Long profileId,
        String firstName,
        String lastName,
        String email,
        String jobTitle,
        String department,
        SeniorityLevel seniorityLevel,
        int availableCapacityPercentage,
        int matchedSkillsCount,
        int requiredSkillsCount,
        List<String> matchedSkills,
        int benchDays,
        double skillMatchScore,
        double experienceProximityScore,
        double benchTimeScore,
        double finalScore
) {}
