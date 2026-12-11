package com.staffforge.analytics.dto;

public record DemandedSkillDto(
        Long skillId,
        String skillName,
        String category,
        long demandCount
) {}
