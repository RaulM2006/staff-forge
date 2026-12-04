package com.staffforge.analytics.dto;

import java.util.List;

public record AnalyticsSummaryDto(
        UtilizationRateDto utilization,
        BenchCountDto bench,
        List<DemandedSkillDto> topDemandedSkills
) {}
