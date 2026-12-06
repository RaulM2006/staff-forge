package com.staffforge.analytics.dto;

public record UtilizationRateDto(
        double utilizationRate,
        int totalAllocatedPercentage,
        int totalCapacityPercentage,
        long totalEngineers,
        long allocatedEngineers
) {}
