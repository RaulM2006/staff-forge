package com.staffforge.analytics.dto;

public record BenchCountDto(
        long benchCount,
        long totalEngineers,
        double benchPercentage
) {}
